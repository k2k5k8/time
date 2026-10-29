package com.cch.momentmark.ui.theme

import com.cch.momentmark.domain.model.TaskPlanPeriod
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * 当前界面是否为夜间（洞窟）配色。
 * 全局深色主题与夜间空间（日子簿副本地图）下为 true，供昼/夜双态组件取色。
 */
val LocalMomentMarkNight = staticCompositionLocalOf { false }

/** Accent for solid markers, plus an opaque container and its readable foreground. */
data class MmSemanticColor(val accent: Color, val container: Color, val onContainer: Color)

data class MmTaskColors(
    val anytime: MmSemanticColor,
    val morning: MmSemanticColor,
    val midday: MmSemanticColor,
    val evening: MmSemanticColor,
    val lightEffort: MmSemanticColor,
    val mediumEffort: MmSemanticColor,
    val heavyEffort: MmSemanticColor,
    val important: MmSemanticColor,
    val calendarMidday: Color = midday.accent,
) {
    fun period(period: TaskPlanPeriod): MmSemanticColor = when (period) {
        TaskPlanPeriod.ANYTIME -> anytime
        TaskPlanPeriod.MORNING -> morning
        TaskPlanPeriod.MIDDAY -> midday
        TaskPlanPeriod.EVENING -> evening
    }
    // A marker keeps the same opaque theme color on ordinary, today and pressed cells.
    fun calendarMarker(period: TaskPlanPeriod): Color =
        if (period == TaskPlanPeriod.MIDDAY) calendarMidday else this.period(period).accent

    fun effort(value: Int): MmSemanticColor = when (value) {
        1 -> lightEffort
        2 -> mediumEffort
        3 -> heavyEffort
        else -> error("Difficulty must be 1..3")
    }
}

internal val LightTaskColors = MmTaskColors(
    MmSemanticColor(MmHpGreenLight, MmHpContainerLight, MmOnHpContainerLight),
    MmSemanticColor(MmXpBlueLight, MmXpContainerLight, MmOnXpContainerLight),
    MmSemanticColor(MmAmberLight, MmAmberContainerLight, MmOnAmberContainerLight),
    MmSemanticColor(MmManaPurpleLight, MmPurpleContainerLight, MmOnPurpleContainerLight),
    MmSemanticColor(MmEffortLightLight, MmAmberContainerLight, MmOnAmberContainerLight),
    MmSemanticColor(MmEffortMediumLight, MmEffortMediumContainerLight, MmOnEffortMediumContainerLight),
    MmSemanticColor(MmEffortHeavyLight, MmEffortHeavyContainerLight, MmOnEffortHeavyContainerLight),
    MmSemanticColor(MmGoldLight, MmGoldContainerLight, MmOnGoldContainerLight),
    calendarMidday = MmCalendarMiddayLight,
)
internal val DarkTaskColors = MmTaskColors(
    MmSemanticColor(MmHpGreenDark, MmHpContainerDark, MmOnHpContainerDark),
    MmSemanticColor(MmXpBlueDark, MmXpContainerDark, MmOnXpContainerDark),
    MmSemanticColor(MmAmberDark, MmAmberContainerDark, MmOnAmberContainerDark),
    MmSemanticColor(MmManaPurpleDark, MmPurpleContainerDark, MmOnPurpleContainerDark),
    MmSemanticColor(MmEffortLightDark, MmAmberContainerDark, MmOnAmberContainerDark),
    MmSemanticColor(MmEffortMediumDark, MmEffortMediumContainerDark, MmOnEffortMediumContainerDark),
    MmSemanticColor(MmEffortHeavyDark, MmEffortHeavyContainerDark, MmOnEffortHeavyContainerDark),
    MmSemanticColor(MmGoldDark, MmGoldContainerDark, MmOnGoldContainerDark),
    calendarMidday = MmCalendarMiddayDark,
)

/**
 * colorScheme 之外、无 M3 槽位的成对扩展色（DESIGN_SYSTEM §3.1）。
 * labelTertiary = HUD 弱注释色；goldInk = 成就深金；manaPurple = 主线紫；amber = 限时橙。
 */
data class MmExtendedColors(
    val labelTertiary: Color,
    val goldInk: Color,
    val manaPurple: Color,
    val amber: Color,
    val inputSurface: Color,
    val task: MmTaskColors = LightTaskColors,
)

val LocalMmExtendedColors = staticCompositionLocalOf {
    MmExtendedColors(
        labelTertiary = MmLabelTertiaryLight,
        goldInk = MmGoldInkLight,
        manaPurple = MmManaPurpleLight,
        amber = MmAmberLight,
        inputSurface = MmInputSurfaceLight,
    )
}

private val LightExtendedColors = MmExtendedColors(
    labelTertiary = MmLabelTertiaryLight,
    goldInk = MmGoldInkLight,
    manaPurple = MmManaPurpleLight,
    amber = MmAmberLight,
    inputSurface = MmInputSurfaceLight,
)
private val DarkExtendedColors = MmExtendedColors(
    labelTertiary = MmLabelTertiaryDark,
    goldInk = MmGoldInkDark,
    manaPurple = MmManaPurpleDark,
    amber = MmAmberDark,
    inputSurface = MmInputSurfaceDark,
    task = DarkTaskColors,
)

/** 昼 · 任务板（浅色 ColorScheme） */
private val LightColors = lightColorScheme(
    primary = MmHpGreenLight,
    onPrimary = Color.White,
    primaryContainer = MmHpContainerLight,
    onPrimaryContainer = MmOnHpContainerLight,
    secondary = MmXpBlueLight,
    onSecondary = Color.White,
    secondaryContainer = MmXpContainerLight,
    onSecondaryContainer = MmOnXpContainerLight,
    tertiary = MmGoldLight,
    onTertiary = MmLabelLight,
    background = MmBackgroundLight,
    onBackground = MmLabelLight,
    surface = MmSurfaceLight,
    onSurface = MmLabelLight,
    surfaceVariant = MmSurfaceVariantLight,
    onSurfaceVariant = MmLabelSecondaryLight,
    surfaceTint = MmHpGreenLight,
    inverseSurface = MmLabelLight,
    inverseOnSurface = MmSurfaceLight,
    inversePrimary = MmHpGreenDark,
    outline = MmOutlineLight,
    outlineVariant = MmOutlineVariantLight,
    error = MmDangerLight,
    onError = Color.White,
    errorContainer = MmDangerContainerLight,
    onErrorContainer = MmOnDangerContainerLight,
    scrim = Color.Black,
)

/** 夜 · 洞窟（深色 ColorScheme） */
private val DarkColors = darkColorScheme(
    primary = MmHpGreenDark,
    onPrimary = Color(0xFF0E2A18),
    primaryContainer = MmHpContainerDark,
    onPrimaryContainer = MmOnHpContainerDark,
    secondary = MmXpBlueDark,
    onSecondary = Color(0xFF0B2238),
    secondaryContainer = MmXpContainerDark,
    onSecondaryContainer = MmOnXpContainerDark,
    tertiary = MmGoldDark,
    onTertiary = Color(0xFF2B1F00),
    background = MmBackgroundDark,
    onBackground = MmLabelDark,
    surface = MmSurfaceDark,
    onSurface = MmLabelDark,
    surfaceVariant = MmSurfaceVariantDark,
    onSurfaceVariant = MmLabelSecondaryDark,
    surfaceTint = MmHpGreenDark,
    inverseSurface = MmLabelDark,
    inverseOnSurface = Color(0xFF201B30),
    inversePrimary = MmHpGreenLight,
    outline = MmOutlineDark,
    outlineVariant = MmOutlineVariantDark,
    error = MmDangerDark,
    onError = Color(0xFF2B0B0C),
    errorContainer = MmDangerContainerDark,
    onErrorContainer = MmOnDangerContainerDark,
    scrim = Color.Black,
)

@Composable
fun MomentMarkTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    // 默认关闭：壁纸动态色会整体覆盖设计语言，与「唯一风格源」冲突。
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme -> {
            dynamicDarkColorScheme(context)
        }

        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    CompositionLocalProvider(
        LocalMomentMarkNight provides darkTheme,
        LocalMmExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = MmTypography,
            shapes = MmShapes,
            content = content,
        )
    }
}
