package com.cch.momentmark.ui.daybook

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.constrainHeight
import com.cch.momentmark.ui.theme.MomentMarkTokens
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun adjacentDay(date: LocalDate, delta: Int): LocalDate? =
    runCatching { date.plusDays(delta.toLong()) }.getOrNull()

/** Transient input only: neither an in-flight gesture nor its offset is saved. */
internal class DaySwipeState(private val scope: CoroutineScope) {
    var progress by mutableFloatStateOf(0f); private set
    var dragging by mutableStateOf(false); private set
    var settling by mutableStateOf(false); private set
    var landingDate by mutableStateOf<LocalDate?>(null); private set
    val moving get() = dragging || settling || progress != 0f
    private var job: Job? = null
    private var generation = 0
    fun cancel() {
        generation++; job?.cancel(); job = null
        progress = 0f; dragging = false; settling = false
    }
    private var identity: Pair<LocalDate, Boolean>? = null
    fun synchronize(date: LocalDate, pickerVisible: Boolean) {
        if (identity == date to pickerVisible) return
        identity = date to pickerVisible
        cancel()
        if (landingDate != date) landingDate = null
    }
    fun begin(): Boolean {
        if (moving) return false
        dragging = true
        return true
    }
    fun drag(pixels: Float, stride: Float, date: LocalDate) {
        if (!dragging) return
        val next = (progress + pixels / stride).coerceIn(-1f, 1f)
        progress = if (adjacentDay(date, if (next < 0) 1 else -1) == null) 0f else next
    }
    fun finish(date: LocalDate, velocity: Float, stride: Float, commit: (LocalDate) -> Unit) {
        if (!dragging) return
        dragging = false
        val flip = abs(progress) >= MomentMarkTokens.DaybookMonthFlipFraction ||
            (abs(progress) > .04f && abs(velocity) / stride > MomentMarkTokens.DaybookMonthFlingWidthsPerSecond && velocity * progress > 0)
        val target = if (flip) adjacentDay(date, if (progress < 0) 1 else -1) else null
        settle(target, commit)
    }
    fun rebound() { if (moving) { dragging = false; settle(null) {} } }
    private fun settle(target: LocalDate?, commit: (LocalDate) -> Unit) {
        val ticket = ++generation
        job?.cancel(); settling = true
        job = scope.launch {
            try {
                val end = if (target == null) 0f else if (progress < 0) -1f else 1f
                animate(progress, end, animationSpec = tween(MomentMarkTokens.DaybookMonthSettleMs)) { value, _ -> progress = value }
                if (ticket == generation && target != null) {
                    landingDate = target
                    commit(target)
                }
                if (target == null) progress = 0f
            } finally { if (ticket == generation) settling = false }
        }
    }
}

/** The panel owns horizontal slop; a vertical winner is left to the page's scroll. */
internal fun Modifier.daySwipeInput(
    state: DaySwipeState,
    date: LocalDate,
    blocked: Boolean,
    commit: (LocalDate) -> Unit,
): Modifier = pointerInput(state, date, blocked) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        // Internal margin plus the page's padding leaves Android's edge-back region free.
        val edge = 16 * density
        if (blocked || state.moving || down.position.x < edge || down.position.x > size.width - edge) return@awaitEachGesture
        val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
        val stride = size.width + with(this@pointerInput) { MomentMarkTokens.DaybookMonthPageGap.toPx() }
        var locked = false
        var released = false
        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (event.changes.size != 1 || change.isConsumed) break
                val distance = change.position - down.position
                if (!locked) {
                    if (abs(distance.y) > viewConfiguration.touchSlop && abs(distance.y) >= abs(distance.x)) break
                    if (abs(distance.x) > viewConfiguration.touchSlop && abs(distance.x) > abs(distance.y)) {
                        locked = state.begin()
                        if (!locked) break
                        // Keep all post-slop travel, including the event that acquired input.
                        state.drag(distance.x - kotlin.math.sign(distance.x) * viewConfiguration.touchSlop, stride, date)
                    }
                } else state.drag(change.position.x - change.previousPosition.x, stride, date)
                tracker.addPosition(change.uptimeMillis, change.position)
                if (locked) change.consume() // Cancels the child checkbox/click/long-click.
                if (!change.pressed) {
                    if (locked) state.finish(date, tracker.calculateVelocity().x, stride, commit)
                    released = true
                    break
                }
            }
        } finally { if (locked && !released && state.dragging) state.rebound() }
    }
}

/** True measured heights, full body stride and an expanded shadow clip. */
@Composable
internal fun DaySwipeLayout(progress: Float, modifier: Modifier = Modifier, content: @Composable (Int) -> Unit) {
    Layout(modifier = modifier.drawWithContent {
        if (progress == 0f) drawContent() else {
            val shadow = MomentMarkTokens.PxShadowOffset.toPx()
            clipRect(0f, 0f, size.width + shadow, size.height + shadow) { this@drawWithContent.drawContent() }
        }
    }, content = { for (delta in -1..1) content(delta) }) { children, constraints ->
        val width = constraints.maxWidth
        val stride = width + MomentMarkTokens.DaybookMonthPageGap.roundToPx()
        val pages = children.map { it.measure(constraints.copy(minHeight = 0)) }
        val neighbor = if (progress < 0) 2 else 0
        val fraction = abs(progress).coerceIn(0f, 1f)
        val height = (pages[1].height * (1 - fraction) + pages[neighbor].height * fraction).roundToInt()
        layout(width, constraints.constrainHeight(height)) {
            pages.forEachIndexed { index, page ->
                if (index == 1 || (fraction > 0 && index == neighbor)) page.place(((index - 1 + progress) * stride).roundToInt(), 0)
            }
        }
    }
}
