package com.cch.momentmark.ui.task

import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import com.cch.momentmark.ui.theme.LocalMotionPolicy
import com.cch.momentmark.ui.theme.MotionPolicy
import com.cch.momentmark.ui.theme.MomentMarkTokens

/** Page-owned viewport; reveal only the new heading, never request input focus. */
internal class TaskFormRevealViewport(val scroll: ScrollState) {
    var bounds by mutableStateOf(Rect.Zero)
    var imeVisible by mutableStateOf(false)
    suspend fun reveal(top: Float, headingHeight: Float, animate: Boolean) {
        if (imeVisible || scroll.isScrollInProgress || bounds.height <= 0 ||
            top < bounds.top || top + headingHeight <= bounds.bottom) return
        val delta = (top + headingHeight - bounds.bottom).toInt().coerceAtLeast(0)
        val target = (scroll.value + delta).coerceAtMost(scroll.maxValue)
        if (animate) scroll.animateScrollTo(target, tween(MomentMarkTokens.MotionStepMs, easing = MomentMarkTokens.MotionStandardEasing)) else scroll.scrollTo(target)
    }
}
internal val LocalTaskFormRevealViewport = staticCompositionLocalOf<TaskFormRevealViewport?> { null }

/** Reveals settle at full height. Only a newly opened, obscured heading needs a scroll. */
@Composable
internal fun TaskFormReveal(
    visible: Boolean,
    tag: String,
    headingBottom: (() -> Float)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = LocalMotionPolicy.current == MotionPolicy.Full
    var previousVisible by remember { mutableStateOf(visible) }
    var revealPending by remember { mutableStateOf(false) }
    val viewport = LocalTaskFormRevealViewport.current
    val latestHeadingBottom by rememberUpdatedState(headingBottom)
    val headingHeight = with(LocalDensity.current) { 32.sp.toPx() }
    var top by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(visible, motion) {
        if (visible != previousVisible) {
            revealPending = visible
            previousVisible = visible
        }
        if (revealPending && visible) {
            // Wait for placement once; re-reading coordinates while scrolling would recompose
            // the entire note and its editor on every frame.
            withFrameNanos { }
            val height = latestHeadingBottom?.invoke()?.takeIf { it > top }?.let { it - top } ?: headingHeight
            // User scrolling can cancel positioning; consume the attempt before it starts.
            revealPending = false
            viewport?.reveal(top, height, motion)
        }
    }
    if (visible) {
        Column(
            Modifier.testTag(tag).fillMaxWidth().onGloballyPositioned { top = it.positionInRoot().y }
                .padding(end = MomentMarkTokens.PxShadowOffset, bottom = MomentMarkTokens.PxShadowOffset),
            verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard),
            content = content,
        )
    }
}
