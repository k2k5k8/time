package com.cch.momentmark.ui.daybook

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.constrainHeight
import com.cch.momentmark.ui.theme.MomentMarkTokens
import kotlin.math.abs
import kotlin.math.roundToInt

/** Calendar and tasks share a moving boundary; a short month releases space progressively. */
@Composable
internal fun MonthSwipeLayout(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    calendar: @Composable (Int) -> Unit,
    tasks: @Composable (Int) -> Unit,
) {
    Column(modifier) {
        DaybookSwipeStrip(progress, content = calendar)
        DaybookSwipeStrip(progress, content = tasks)
    }
}

@Composable
internal fun DaybookSwipeStrip(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    includeShadow: Boolean = false,
    content: @Composable (Int) -> Unit,
) {
    // Offsets change for each pointer sample and settle frame. Only layout and drawing
    // need those values; calendar cells and task rows keep their current composition.
    Layout(modifier = modifier.drawWithContent {
        if (progress() == 0f) drawContent()
        else {
            val shadow = if (includeShadow) MomentMarkTokens.PxShadowOffset.toPx() else 0f
            clipRect(0f, 0f, size.width + shadow, size.height + shadow) { this@drawWithContent.drawContent() }
        }
    }, content = {
        for (delta in -1..1) content(delta)
    }) { measurables, constraints ->
        val offset = progress()
        val width = constraints.maxWidth
        val stride = width + MomentMarkTokens.DaybookMonthPageGap.roundToPx()
        val pageConstraints = constraints.copy(minHeight = 0)
        val current = measurables[1].measure(pageConstraints)
        val direction = if (offset < 0) 1 else -1
        val adjacent = if (offset == 0f) null else measurables[1 + direction].measure(pageConstraints)
        val fraction = abs(offset).coerceIn(0f, 1f)
        val height = current.height + ((adjacent?.height ?: current.height) - current.height) * fraction
        layout(width, constraints.constrainHeight(height.roundToInt())) {
            val x = (offset * stride).roundToInt()
            current.place(x, 0)
            adjacent?.place(x + direction * stride, 0)
        }
    }
}
