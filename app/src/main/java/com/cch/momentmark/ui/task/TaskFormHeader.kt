package com.cch.momentmark.ui.task

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cch.momentmark.ui.components.*
import com.cch.momentmark.ui.theme.MomentMarkTokens
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt

/** Task-local header; shared Moment/settings headers keep their original layout. */
@Composable
internal fun TaskFormHeader(state: TaskFormUiState, onBack: (() -> Unit)?, backTouchTarget: Dp) {
    val date = runCatching { LocalDate.parse(state.dueDateText.replace('.', '-')) }.getOrNull()
    val today = runCatching { LocalDate.parse(state.quickTodayDateText.replace('.', '-')) }.getOrNull()
    val title = if (state.editingTaskId == null) "接受新任务" else "编辑任务"
    val display = date?.let {
        val short = "%02d.%02d".format(java.util.Locale.ROOT, it.monthValue, it.dayOfMonth)
        if (it.year == today?.year) short else "${it.toString().dropLast(6)}.$short"
    }
    val density = LocalDensity.current
    // One dot always occupies an integer number of physical pixels, including at large font scales.
    val cell = with(density) { (2.dp.toPx() * fontScale).roundToInt().coerceAtLeast(1) }
    val measurer = rememberTextMeasurer()
    val titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 18.sp)
    val labelStyle = MaterialTheme.typography.bodySmall
    PixelPanel(Modifier.fillMaxWidth().testTag("task-form-header")) {
        Row(Modifier.fillMaxWidth().heightIn(min = MomentMarkTokens.TaskHeaderMinHeight)
            .padding(horizontal = MomentMarkTokens.TaskHeaderPaddingHorizontal, vertical = MomentMarkTokens.SpaceUnit),
            horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit), verticalAlignment = Alignment.CenterVertically) {
            onBack?.let { back ->
                PixelButton("返回日子簿", back, Modifier.size(backTouchTarget).clearAndSetSemantics {
                    contentDescription = "返回日子簿"; role = Role.Button; onClick("返回日子簿") { back(); true }
                }, PixelButtonVariant.Ghost, icon = PixelButtonIcon.Back, layout = PixelButtonLayout.Icon)
            }
            BoxWithConstraints(Modifier.weight(1f)) {
                val dotsWidth = ((display?.length ?: 0) * 6 - 1).coerceAtLeast(0) * cell
                val badgeWidth = max(dotsWidth, measurer.measure("计划日期", labelStyle).size.width)
                val inline = display != null && measurer.measure(title, titleStyle).size.width + badgeWidth +
                    with(density) { MomentMarkTokens.SpaceInner.toPx() } <= constraints.maxWidth
                @Composable fun title() = Text(title, Modifier.testTag("task-header-title").semantics { heading() }, style = titleStyle, color = MaterialTheme.colorScheme.onSurface)
                @Composable fun badge(modifier: Modifier = Modifier) {
                    if (date != null && display != null) TaskDateBadge(date, display, cell, state.repeatRuleId != null, modifier)
                }
                if (inline) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    title(); badge(Modifier.width(with(density) { badgeWidth.toDp() }))
                } else Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit)) {
                    title(); badge()
                }
            }
        }
    }
}

@Composable
private fun TaskDateBadge(date: LocalDate, text: String, cell: Int, readOnly: Boolean, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val ink = MaterialTheme.colorScheme.onSurface
    val weekday = listOf("一", "二", "三", "四", "五", "六", "日")[date.dayOfWeek.ordinal]
    Column(modifier.testTag("task-plan-date").clearAndSetSemantics {
        contentDescription = "计划日期，${date.year}年${date.monthValue}月${date.dayOfMonth}日，星期$weekday"
        if (readOnly) stateDescription = "日期只读"
    }, verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit)) {
        Text("计划日期", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BoxWithConstraints {
            val chars = ((constraints.maxWidth / cell + 1) / 6).coerceAtLeast(1)
            // Keep year and month/day together when a full date needs another line.
            val parts = text.split('.', limit = 2)
            val lines = if (text.length > chars && parts.size == 2 && parts[1].length <= chars)
                parts[0].chunked(chars) + parts[1]
            else text.chunked(chars)
            val width = (lines.maxOf { it.length } * 6 - 1) * cell
            val height = (lines.size * 9 - 2) * cell
            Canvas(Modifier.size(with(density) { width.toDp() }, with(density) { height.toDp() })) {
                lines.forEachIndexed { line, value -> value.forEachIndexed { index, char ->
                    dateGlyphs.getValue(char).forEachIndexed { y, row -> row.forEachIndexed { x, bit ->
                        if (bit == '1') drawRect(ink, Offset(((index * 6 + x) * cell).toFloat(), ((line * 9 + y) * cell).toFloat()), Size(cell.toFloat(), cell.toFloat()))
                    } }
                } }
            }
        }
    }
}

/** Original five-by-seven square-dot alphabet, bundled locally; no font dependency. */
private val dateGlyphs = mapOf(
    '0' to listOf("01110","10001","10011","10101","11001","10001","01110"),
    '1' to listOf("00100","01100","00100","00100","00100","00100","01110"),
    '2' to listOf("01110","10001","00001","00010","00100","01000","11111"),
    '3' to listOf("11110","00001","00001","01110","00001","00001","11110"),
    '4' to listOf("00010","00110","01010","10010","11111","00010","00010"),
    '5' to listOf("11111","10000","10000","11110","00001","00001","11110"),
    '6' to listOf("01110","10000","10000","11110","10001","10001","01110"),
    '7' to listOf("11111","00001","00010","00100","01000","01000","01000"),
    '8' to listOf("01110","10001","10001","01110","10001","10001","01110"),
    '9' to listOf("01110","10001","10001","01111","00001","00001","01110"),
    '.' to listOf("00000","00000","00000","00000","00000","00110","00110"),
    '+' to listOf("00000","00100","00100","11111","00100","00100","00000"),
    '-' to listOf("00000","00000","00000","11111","00000","00000","00000"),
)
