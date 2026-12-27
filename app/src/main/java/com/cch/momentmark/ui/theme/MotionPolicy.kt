package com.cch.momentmark.ui.theme

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** Display policy only. Compose applies the system duration scale once during playback. */
internal enum class MotionPolicy { Full, Reduced, Off }

/** Invalid or unavailable settings retain the normal baseline; they never block an action. */
internal fun motionPolicyForAnimatorScale(scale: Float?): MotionPolicy = when {
    scale == null || !scale.isFinite() || scale < 0f -> MotionPolicy.Full
    scale == 0f -> MotionPolicy.Off
    scale < 1f -> MotionPolicy.Reduced
    else -> MotionPolicy.Full
}

internal val LocalMotionPolicy = staticCompositionLocalOf { MotionPolicy.Full }

private fun readMotionPolicy(resolver: ContentResolver): MotionPolicy = try {
    val raw = Settings.Global.getString(resolver, Settings.Global.ANIMATOR_DURATION_SCALE)
    val scale = raw?.toFloatOrNull()
    if (raw != null && (scale == null || !scale.isFinite() || scale < 0f)) {
        Log.w("MomentMarkMotion", "Invalid animator duration scale; using the normal baseline")
    }
    motionPolicyForAnimatorScale(scale)
} catch (error: RuntimeException) {
    Log.w("MomentMarkMotion", "Cannot read animator duration scale; using the normal baseline", error)
    MotionPolicy.Full
}

/** One observer at the App root; consumers receive a read-only value, never storage access. */
@Composable
internal fun ProvideSystemMotionPolicy(content: @Composable () -> Unit) {
    val resolver = LocalContext.current.contentResolver
    var policy by remember(resolver) { mutableStateOf(readMotionPolicy(resolver)) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { policy = readMotionPolicy(resolver) }
        }
        var registered = false
        try {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer,
            )
            registered = true
            // Close the gap between the initial read and observer registration.
            policy = readMotionPolicy(resolver)
        } catch (error: RuntimeException) {
            Log.w("MomentMarkMotion", "Cannot observe animator duration scale", error)
        }
        onDispose {
            if (registered) resolver.unregisterContentObserver(observer)
        }
    }
    CompositionLocalProvider(LocalMotionPolicy provides policy, content = content)
}
