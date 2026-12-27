package com.cch.momentmark.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cch.momentmark.ui.app.MainTab
import com.cch.momentmark.ui.theme.LocalMomentMarkNight
import com.cch.momentmark.ui.theme.MmNoFontPadding
import com.cch.momentmark.ui.theme.MomentMarkTokens

/** 选中项硬影透明度：proposal_J_final .nav .item.on 的 rgba(43,38,32,.4)。 */
private const val SelectedShadowAlpha = 0.4f

/** 加号宽度约为普通项的 1.4 倍（.nav .plus flex:1.4）。 */
private const val PlusWeight = 1.4f

/**
 * J 最终设计的固定三入口底部导航（AGENTS.md §2.1 / DESIGN_SYSTEM §4）：
 * `◉ 大事件` ｜ `＋ 新时刻`（金） ｜ `▤ 日子簿`。
 * 普通项 = 页面底色 + 3dp 墨线 + 次级文字；选中项 昼=墨底金字 / 夜=金底洞窟墨字；
 * 加号 = 金底 + 2dp 实心墨影；按压 = 位移 2dp + 影缩至 0（不用透明度）。
 */
@Composable
fun PixelBottomNav(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    onNewMoment: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outline = MaterialTheme.colorScheme.outline
    val density = LocalDensity.current
    val deviceDensity = LocalView.current.resources.displayMetrics.density
    val minTouch = with(density) { (MomentMarkTokens.ButtonTouchTargetMin.value * deviceDensity).toDp() }
    val labelHeight = with(density) { MaterialTheme.typography.labelMedium.lineHeight.toDp() }
    // Allocate the hit area out of the existing outer padding to keep the bar compact.
    val normalHeight = labelHeight + MomentMarkTokens.NavItemPaddingTop + MomentMarkTokens.NavItemPaddingBottom
    val inset = ((minTouch - normalHeight) / 2).coerceAtLeast(0.dp)
    val showSymbols = density.fontScale < 1.5f
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .drawBehind {
                // 顶部 3dp 墨线（.nav border-top）
                drawRect(
                    color = outline,
                    topLeft = Offset.Zero,
                    size = Size(size.width, MomentMarkTokens.PxBorderWidth.toPx()),
                )
            },
    ) {
        Row(
            Modifier
                .navigationBarsPadding()
                .padding(
                    top = (MomentMarkTokens.NavPaddingTop - inset).coerceAtLeast(MomentMarkTokens.SpaceUnit),
                    bottom = (MomentMarkTokens.NavPaddingBottom - inset).coerceAtLeast(MomentMarkTokens.SpaceUnit),
                    start = MomentMarkTokens.NavPaddingHorizontal,
                    end = MomentMarkTokens.NavPaddingHorizontal,
                ),
            horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit * 2),
        ) {
            PixelNavTabItem(
                label = if (showSymbols) "◉ 大事件" else "大事件",
                contentDescription = "大事件",
                selected = selectedTab == MainTab.HOME,
                onClick = { onTabSelected(MainTab.HOME) },
                modifier = Modifier.weight(1f).heightIn(min = minTouch),
            )
            PixelNavPlusItem(
                label = "＋ 新时刻",
                contentDescription = "新时刻",
                onClick = onNewMoment,
                modifier = Modifier.weight(PlusWeight).heightIn(min = minTouch),
            )
            PixelNavTabItem(
                label = if (showSymbols) "▤ 日子簿" else "日子簿",
                contentDescription = "日子簿",
                selected = selectedTab == MainTab.DAYBOOK,
                onClick = { onTabSelected(MainTab.DAYBOOK) },
                modifier = Modifier.weight(1f).heightIn(min = minTouch),
            )
        }
    }
}

@Composable
private fun PixelNavTabItem(
    label: String,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val night = LocalMomentMarkNight.current
    PixelNavItem(
        label = label,
        contentDescription = contentDescription,
        selected = selected,
        containerColor = if (selected) {
            if (night) scheme.tertiary else scheme.inverseSurface
        } else {
            scheme.background
        },
        contentColor = if (selected) {
            if (night) scheme.outline else scheme.tertiary
        } else {
            scheme.onSurfaceVariant
        },
        shadowColor = if (selected) {
            scheme.outline.copy(alpha = SelectedShadowAlpha)
        } else {
            Color.Transparent
        },
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun PixelNavPlusItem(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    PixelNavItem(
        label = label,
        contentDescription = contentDescription,
        selected = null,
        containerColor = scheme.tertiary,
        contentColor = scheme.outline,
        shadowColor = scheme.outline,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun PixelNavItem(
    label: String,
    contentDescription: String,
    selected: Boolean?,
    containerColor: Color,
    contentColor: Color,
    shadowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val interactionPressed by interactionSource.collectIsPressedAsState()
    val feedback = rememberPixelPressFeedback(enabled = true)
    val pressed = interactionPressed || feedback.pressed
    Box(
        modifier = modifier
            .pixelPressFeedback(feedback, enabled = true)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = if (selected == null) Role.Button else Role.Tab,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                selected?.let { this.selected = it }
            },
        contentAlignment = Alignment.Center,
    ) {
        PixelPanel(
            backgroundColor = if (pressed) contentColor else containerColor,
            shadowOffset = MomentMarkTokens.PxShadowOffsetSmall,
            shadowColor = shadowColor,
            sunken = pressed,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(platformStyle = MmNoFontPadding),
                color = if (pressed) containerColor else contentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = MomentMarkTokens.NavItemPaddingTop,
                        bottom = MomentMarkTokens.NavItemPaddingBottom,
                    ),
            )
        }
    }
}
