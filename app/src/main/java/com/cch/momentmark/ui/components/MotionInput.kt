package com.cch.momentmark.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics

/** Exiting visual content keeps its geometry, but has no input or accessibility actions. */
internal fun Modifier.motionInput(enabled: Boolean): Modifier =
    if (enabled) this else this
        .focusProperties { canFocus = false }
        .clearAndSetSemantics { }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
