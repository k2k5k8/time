package com.cch.momentmark.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.cch.momentmark.ui.theme.LocalMmExtendedColors
import com.cch.momentmark.ui.theme.MomentMarkTokens
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.min

/**
 * J 表单的三格全天日期选择器；日期事实与方向校验由上层 ViewModel 管理。
 *
 * 与 design.html `.px` 面板 + 年/月/日三个 white box 完全一致；点击任一格弹出
 * 单列像素下拉列表，固定显示五行，打开时把当前值滚到中间。
 */
@Composable
fun PixelDateSelector(
    label: String,
    dateText: String,
    year: Int?,
    month: Int?,
    day: Int?,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    yearRange: IntRange? = null,
    helperLabel: String? = null,
    helperColor: Color = MaterialTheme.colorScheme.secondary,
) {
    val fallback = remember(dateText) { runCatching { LocalDate.parse(dateText) }.getOrNull() }
    val selectedYear = year ?: fallback?.year ?: 2000
    val selectedMonth = month ?: fallback?.monthValue ?: 1
    val monthLength = YearMonth.of(selectedYear, selectedMonth).lengthOfMonth()
    val selectedDay = (day ?: fallback?.dayOfMonth ?: 1).coerceIn(1, monthLength)
    val selectedDate = remember(selectedYear, selectedMonth, selectedDay) {
        LocalDate.of(selectedYear, selectedMonth, selectedDay)
    }
    val years = yearRange ?: (selectedYear - 100..selectedYear + 100)
    PixelPanel(modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(MomentMarkTokens.SpaceInner),
            // design.html `margin-top:8px`：label 行与三格之间固定 8dp。
            verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCompact),
        ) {
            // 顶行：左 fieldlabel、右 helperLabel；参考 HTML `display:flex; justify-content:space-between`
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PixelFieldLabel(label, modifier = Modifier.weight(1f))
                helperLabel?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.8.sp,
                            lineHeight = 11.sp,
                        ),
                        color = helperColor,
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCompact)) {
                DatePart(
                    label = "年",
                    value = selectedYear.toString(),
                    options = years.toList(),
                    selected = selectedYear,
                    optionLabel = { it.toString() },
                    onSelected = { onDateSelected(selectedDate.withYearClamped(it)) },
                    modifier = Modifier.weight(1.2f),
                )
                DatePart(
                    label = "月",
                    value = "%02d".format(selectedMonth),
                    options = (1..12).toList(),
                    selected = selectedMonth,
                    optionLabel = { "%02d".format(it) },
                    onSelected = { onDateSelected(selectedDate.withMonthClamped(it)) },
                    modifier = Modifier.weight(1f),
                )
                DatePart(
                    label = "日",
                    value = "%02d".format(selectedDay),
                    options = (1..monthLength).toList(),
                    selected = selectedDay,
                    optionLabel = { "%02d".format(it) },
                    onSelected = { onDateSelected(selectedDate.withDayOfMonth(it)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun LocalDate.withYearClamped(year: Int): LocalDate {
    val maxDay = YearMonth.of(year, monthValue).lengthOfMonth()
    return LocalDate.of(year, monthValue, dayOfMonth.coerceAtMost(maxDay))
}

private fun LocalDate.withMonthClamped(month: Int): LocalDate {
    val maxDay = YearMonth.of(year, month).lengthOfMonth()
    return LocalDate.of(year, month, dayOfMonth.coerceAtMost(maxDay))
}

@Composable
private fun DatePart(
    label: String,
    value: String,
    options: List<Int>,
    selected: Int,
    optionLabel: (Int) -> String,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorWidth by remember { mutableIntStateOf(0) }
    val pressInteraction = remember { MutableInteractionSource() }
    val density = LocalDensity.current
    Box(modifier) {
        PixelPanel(
            modifier = Modifier.fillMaxWidth()
                .onGloballyPositioned { anchorWidth = it.size.width }
                .semantics {
                    contentDescription = "${label}选择器，当前$value"
                    role = Role.Button
                }
                .pixelClickable(interactionSource = pressInteraction) { expanded = true },
            backgroundColor = MaterialTheme.colorScheme.surface,
            shadowColor = MaterialTheme.colorScheme.outline,
            pressInteractionSource = pressInteraction,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = MomentMarkTokens.FormDateCellPaddingHorizontal,
                        vertical = MomentMarkTokens.FormDateCellPaddingVertical,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = MomentMarkTokens.FormDateCellValueSize,
                        lineHeight = MomentMarkTokens.FormDateCellValueLineHeight,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.8.sp,
                        lineHeight = 11.sp,
                    ),
                    color = LocalMmExtendedColors.current.labelTertiary,
                    modifier = Modifier.padding(start = MomentMarkTokens.SpaceUnit / 2),
                )
            }
        }
        if (expanded) {
            DateOptionList(
                label = label,
                options = options,
                selected = selected,
                optionLabel = optionLabel,
                onSelected = { onSelected(it); expanded = false },
                onDismiss = { expanded = false },
                width = with(density) { anchorWidth.toDp() },
            )
        }
    }
}

@Composable
private fun DateOptionList(
    label: String,
    options: List<Int>,
    selected: Int,
    optionLabel: (Int) -> String,
    onSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
    width: Dp,
) {
    val density = LocalDensity.current
    val largeText = density.fontScale >= 1.5f
    val rows = if (largeText) 4 else 5
    val rowHeight = if (largeText) 60.dp else MomentMarkTokens.DateWheelRowHeight
    val visibleRows = min(rows, options.size)
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - rows / 2).coerceAtLeast(0))
    val margin = with(density) { 8.dp.roundToPx() }
    val gap = with(density) { 4.dp.roundToPx() }
    val positionProvider = remember(margin, gap) { DateOptionPositionProvider(margin, gap) }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        // Keep the hard shadow inside the popup window.
        Box(Modifier.padding(end = MomentMarkTokens.PxShadowOffset, bottom = MomentMarkTokens.PxShadowOffset)) {
            PixelPanel(
                modifier = Modifier.width(width.coerceAtLeast(88.dp)).height(rowHeight * visibleRows),
                backgroundColor = MaterialTheme.colorScheme.surface,
            ) {
                LazyColumn(Modifier.fillMaxWidth().height(rowHeight * visibleRows), state = listState) {
                    items(options.size) { index ->
                        val option = options[index]
                        val isSelected = option == selected
                        Box(
                            Modifier.fillMaxWidth().height(rowHeight)
                                .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                .border(
                                    width = if (isSelected) MomentMarkTokens.PxThinBorderWidth else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.tertiary else Color.Transparent,
                                )
                                .pixelClickable { onSelected(option) }
                                .semantics {
                                    contentDescription = "${optionLabel(option)}$label"
                                    role = Role.Button
                                    this.selected = isSelected
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = optionLabel(option),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                    letterSpacing = MomentMarkTokens.MonoLetterSpacingNone,
                                    fontSize = if (isSelected) MomentMarkTokens.DateWheelValueSize else MomentMarkTokens.DateWheelNeighborSize,
                                    lineHeight = if (isSelected) 28.sp else 24.5.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private class DateOptionPositionProvider(
    private val margin: Int,
    private val gap: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        val x = anchorBounds.left.coerceIn(margin, maxX)
        val below = anchorBounds.bottom + gap
        val above = anchorBounds.top - gap - popupContentSize.height
        val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin)
        val y = if (below <= maxY) below else above
        return IntOffset(x, y.coerceIn(margin, maxY))
    }
}
