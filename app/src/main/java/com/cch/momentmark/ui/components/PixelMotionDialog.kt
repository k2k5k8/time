package com.cch.momentmark.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import com.cch.momentmark.ui.theme.LocalMotionPolicy
import com.cch.momentmark.ui.theme.MotionPolicy
import com.cch.momentmark.ui.theme.MomentMarkTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal enum class PixelDialogMotion { Dialog, Sheet }

/** Presentation ownership only: a departed caller leaves an inert window until its visual exit ends. */
private class PixelDialogEntry {
    var visible by mutableStateOf(false)
    var properties by mutableStateOf(DialogProperties())
    var motion by mutableStateOf(PixelDialogMotion.Dialog)
    var locals by mutableStateOf<CompositionLocalContext?>(null)
    var body by mutableStateOf<(@Composable (Modifier) -> Unit)?>(null)
    var attached = true
    var generation = 0
    var completedExit = false
    var dismissLabel: String? = null
    var onDismiss: () -> Unit = {}
    var onClosed: () -> Unit = {}
}

private class PixelDialogHostState(private val scope: CoroutineScope) {
    val entries = mutableStateListOf<PixelDialogEntry>()
    fun show(entry: PixelDialogEntry) {
        if (entry !in entries) { entry.generation++; entry.completedExit = false; entries.add(entry) }
        entry.visible = true
    }
    fun hide(entry: PixelDialogEntry) { entry.visible = false }
    fun remove(entry: PixelDialogEntry) {
        if (!entry.visible && entries.remove(entry)) entry.completedExit = true
    }
    fun windowDisposed(entry: PixelDialogEntry) {
        if (!entry.completedExit) return
        entry.completedExit = false
        val generation = entry.generation
        scope.launch {
            // Dialog's native dismiss runs during disposal. Restore caller focus after that frame.
            withFrameNanos { }
            if (entry.attached && !entry.visible && entry.generation == generation) entry.onClosed()
        }
    }
}

internal val LocalPixelDialogInteractive = staticCompositionLocalOf { true }

private val LocalPixelDialogHost = staticCompositionLocalOf<PixelDialogHostState?> { null }

/** Keep this inside the App theme and PixelCanvas; dialogs retain each caller's local context. */
@Composable
internal fun ProvidePixelDialogHost(content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val host = remember(scope) { PixelDialogHostState(scope) }
    CompositionLocalProvider(LocalPixelDialogHost provides host, content = content)
    PixelDialogWindows(host)
}

/**
 * Callbacks are delivered by the caller immediately. This component only owns the disappearing UI.
 * Outside a shared host, visible=false still animates; removing the entire caller cannot retain UI.
 */
@Composable
internal fun PixelMotionDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    visible: Boolean = true,
    motion: PixelDialogMotion = PixelDialogMotion.Dialog,
    dismissLabel: String? = null,
    onClosed: () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    val shared = LocalPixelDialogHost.current
    val scope = rememberCoroutineScope()
    val local = remember(scope) { PixelDialogHostState(scope) }
    val host = shared ?: local
    val entry = remember(host) { PixelDialogEntry() }
    val locals = currentCompositionLocalContext
    SideEffect {
        entry.attached = true
        entry.properties = properties
        entry.motion = motion
        entry.locals = locals
        entry.body = content
        entry.dismissLabel = dismissLabel
        entry.onDismiss = onDismissRequest
        entry.onClosed = onClosed
        if (visible) host.show(entry) else host.hide(entry)
    }
    DisposableEffect(host, entry) { onDispose { entry.attached = false; host.hide(entry) } }
    if (shared == null) PixelDialogWindows(local)
}

@Composable
private fun PixelDialogWindows(host: PixelDialogHostState) {
    // Preserve insertion order for manager -> editor -> confirmation stacks.
    host.entries.forEachIndexed { index, entry ->
        key(entry) { PixelDialogWindow(entry, host, index == host.entries.lastIndex) }
    }
}

@Composable
private fun PixelDialogWindow(entry: PixelDialogEntry, host: PixelDialogHostState, topmost: Boolean) {
    DisposableEffect(entry) { onDispose { host.windowDisposed(entry) } }
    val policy = LocalMotionPolicy.current
    val full = policy == MotionPolicy.Full
    val progress = remember { Animatable(if (full) 1f else 0f) }
    val scrim = remember { Animatable(if (full) 0f else 1f) }
    val visible = entry.visible
    val motion = entry.motion
    val interactive = visible && topmost
    LaunchedEffect(visible, policy) {
        if (full) coroutineScope {
            launch {
                progress.animateTo(if (visible) 0f else 1f, tween(
                    if (motion == PixelDialogMotion.Sheet) MomentMarkTokens.DateWheelMotionMs
                    else if (visible) MomentMarkTokens.MotionPageEnterMs else MomentMarkTokens.MotionExitMs,
                    easing = if (visible) MomentMarkTokens.MotionEnterEasing else MomentMarkTokens.MotionExitEasing,
                ))
            }
            launch {
                scrim.animateTo(if (visible) 1f else 0f, tween(
                    if (motion == PixelDialogMotion.Sheet || visible) MomentMarkTokens.MotionPageEnterMs else MomentMarkTokens.MotionExitMs,
                    easing = MomentMarkTokens.MotionStandardEasing,
                ))
            }
        } else {
            progress.snapTo(if (visible) 0f else 1f)
            scrim.snapTo(if (visible) 1f else 0f)
        }
        if (!visible) host.remove(entry)
    }
    Dialog(onDismissRequest = { if (interactive) entry.onDismiss() }, properties = entry.properties) {
        val window = (LocalView.current.parent as DialogWindowProvider).window
        val fullscreen = !entry.properties.usePlatformDefaultWidth
        SideEffect { window.setWindowAnimations(0); if (fullscreen) window.setDimAmount(0f) }
        LaunchedEffect(window, fullscreen) {
            if (!fullscreen) snapshotFlow { scrim.value }.collect { window.setDimAmount(it * MomentMarkTokens.AlphaScrim) }
        }
        val focus = LocalFocusManager.current
        // A covered manager keeps its Compose focus; the child native window owns keyboard input.
        // Only a genuinely departing window releases focus and invalidates its focus targets.
        LaunchedEffect(visible) { if (!visible) focus.clearFocus(force = true) }
        val shield = if (interactive) Modifier else Modifier
            .then(if (!visible) Modifier.focusProperties { canFocus = false } else Modifier)
            .clearAndSetSemantics { }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        val scrimColor = MaterialTheme.colorScheme.scrim
        Box(Modifier.then(if (fullscreen) Modifier.fillMaxSize() else Modifier).then(shield)) {
            if (fullscreen) Box(Modifier.fillMaxSize().drawBehind {
                drawRect(scrimColor.copy(alpha = scrim.value * MomentMarkTokens.AlphaScrim))
            }.then(if (interactive && entry.properties.dismissOnClickOutside) Modifier
                .semantics { entry.dismissLabel?.let { contentDescription = it } }
                .clickable(interactionSource = null, indication = null) { entry.onDismiss() } else Modifier))
            val visual = Modifier.graphicsLayer {
                val amount = progress.value
                translationY = if (motion == PixelDialogMotion.Sheet) size.height * amount
                    else MomentMarkTokens.MotionDialogDistance.toPx() * amount
                alpha = if (motion == PixelDialogMotion.Sheet) 1f else 1f - amount
            }.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
            val locals = entry.locals
            val body = entry.body
            if (locals != null && body != null) RetainedDialogLocals(locals, interactive) { body(visual) }
        }
    }
}

/** Retain caller theme/density, but input, focus, saveable keys and native services belong to this window. */
@OptIn(ExperimentalComposeUiApi::class)
@Suppress("DEPRECATION")
@Composable
private fun RetainedDialogLocals(caller: CompositionLocalContext, interactive: Boolean, content: @Composable () -> Unit) {
    val policy = LocalMotionPolicy.current
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val input = LocalTextInputService.current
    val toolbar = LocalTextToolbar.current
    val window = LocalWindowInfo.current
    val inputMode = LocalInputModeManager.current
    val registry = LocalSaveableStateRegistry.current
    val accessibility = LocalAccessibilityManager.current
    val autofill = LocalAutofill.current
    val autofillTree = LocalAutofillTree.current
    val autofillManager = LocalAutofillManager.current
    val clipboard = LocalClipboard.current
    val clipboardManager = LocalClipboardManager.current
    val graphics = LocalGraphicsContext.current
    val haptic = LocalHapticFeedback.current
    CompositionLocalProvider(caller) {
        CompositionLocalProvider(
            LocalPixelDialogInteractive provides interactive, LocalMotionPolicy provides policy,
            LocalView provides view, LocalFocusManager provides focus,
            LocalSoftwareKeyboardController provides keyboard, LocalTextInputService provides input,
            LocalTextToolbar provides toolbar, LocalWindowInfo provides window,
            LocalInputModeManager provides inputMode, LocalSaveableStateRegistry provides registry,
            LocalAccessibilityManager provides accessibility, LocalAutofill provides autofill,
            LocalAutofillTree provides autofillTree, LocalAutofillManager provides autofillManager,
            LocalClipboard provides clipboard, LocalClipboardManager provides clipboardManager,
            LocalGraphicsContext provides graphics, LocalHapticFeedback provides haptic,
            content = content,
        )
    }
}
