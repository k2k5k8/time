package com.cch.momentmark.ui.task

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.cch.momentmark.ui.components.DayOffsetSelection
import com.cch.momentmark.ui.components.PixelTextInput
import com.cch.momentmark.ui.components.TaskDateInputSelection
import com.cch.momentmark.ui.daybook.TaskActionDialog
import com.cch.momentmark.ui.theme.MomentMarkTokens
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Controlled date drafts. The owner freezes the reference, validates and commits absolute dates. */
@Composable
internal fun TaskDateInputDialog(
    offset: DayOffsetSelection?, absolute: TaskDateInputSelection?,
    onInput: (String) -> Unit, onDays: (Long) -> Unit,
    onDateField: (String, String) -> Unit, onDatePreset: (Long) -> Unit,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
    dateKind: String = "任务日期",
) {
    if (offset == null && absolute == null) return
    val density = LocalDensity.current
    val deviceDensity = LocalView.current.resources.displayMetrics.density
    val inputHeight = with(density) { (48f * deviceDensity).toDp() }
    val measurer = rememberTextMeasurer()
    val inputStyle = MaterialTheme.typography.labelSmall.copy(fontSize = MomentMarkTokens.FormInputTextSize)
    fun textWidth(text: String) = with(density) { measurer.measure(text.ifEmpty { "0" }.take(64), inputStyle, softWrap = false).size.width.toDp() }
    val date = offset?.confirmedDate ?: if (offset == null) absolute?.date else null
    val reference = offset?.reference ?: requireNotNull(absolute).reference
    val invalid = if (offset != null) offset.input.isNotEmpty() && date == null
        else absolute!!.let { it.year.isNotEmpty() && it.month.isNotEmpty() && it.day.isNotEmpty() && date == null }
    val gap = MomentMarkTokens.SpaceUnit * 2
    val format = DateTimeFormatter.ofPattern("uuuu.MM.dd  EEE", Locale.CHINA)
    @Composable fun number(label: String, value: String, description: String, change: (String) -> Unit, modifier: Modifier = Modifier) {
        PixelTextInput(label, value, "", description, change, modifier, singleLine = true,
            isError = invalid, framed = false, followCursor = true, compact = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), minInputHeight = inputHeight)
    }
    TaskActionDialog("自定义日期", "task-date-input", onDismiss, closeLabel = "关闭自定义日期",
        subtitle = "$dateKind · ${if (offset != null) "天数偏移" else "年月日"}",
        avoidIme = true, footer = {
            TaskFormChoiceGrid(listOf("取消", "确认日期"), columns = listOf(2, 1),
                modifier = Modifier.testTag("task-date-confirm-actions")) { index, slot ->
                TaskFormAction(if (index == 0) "取消" else "确认日期", if (index == 0) onDismiss else onConfirm,
                    slot, enabled = index == 0 || date != null, fillSlot = true)
            }
        }) {
        val presets = listOf(3L, 7L, 14L, 30L)
        TaskFormChoiceGrid(presets.map { "${it}天后" }, columns = listOf(2, 1),
            modifier = Modifier.testTag("task-date-presets")) { index, slot ->
            val days = presets[index]
            TaskFormAction("${days}天后", { if (offset != null) onDays(days) else onDatePreset(days) }, slot,
                enabled = if (offset != null) days <= offset.maximum else absolute?.preset(days) != null,
                selected = if (offset != null) offset.inputDays == days else absolute?.preset(days)?.date == date && date != null,
                fillSlot = true)
        }
        if (offset != null) BoxWithConstraints(Modifier.fillMaxWidth().testTag("task-date-offset-row")) {
            val bodyStyle = MaterialTheme.typography.bodyMedium
            val unitsWidth = with(density) { measurer.measure("在天后", bodyStyle, softWrap = false).size.width.toDp() } + gap * 2
            val available = maxWidth - unitsWidth
            if (available >= inputHeight) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Text("在", style = bodyStyle, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(gap))
                number("", offset.input, "天后数字", onInput,
                    Modifier.width(maxOf(96.dp, textWidth(offset.input) + MomentMarkTokens.FormInputPaddingHorizontal * 2).coerceAtMost(available)))
                Spacer(Modifier.width(gap))
                Text("天后", style = bodyStyle, color = MaterialTheme.colorScheme.onSurface)
            } else Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap)) {
                Text("在几天后", style = bodyStyle, color = MaterialTheme.colorScheme.onSurface)
                number("", offset.input, "天后数字", onInput)
            }
        } else if (absolute != null) BoxWithConstraints(Modifier.fillMaxWidth().testTag("task-date-calendar-fields")) {
            val availableWidth = maxWidth
            val yearWidth = maxOf(96.dp, textWidth(absolute.year.ifBlank { "0000" }) + MomentMarkTokens.FormInputPaddingHorizontal * 2)
            val shortWidth = maxOf(inputHeight, textWidth("00") + MomentMarkTokens.FormInputPaddingHorizontal * 2)
            @Composable fun field(key: String, label: String, value: String, modifier: Modifier = Modifier) =
                number(label, value, "计划日期$label", { onDateField(key, it) }, modifier)
            if (yearWidth + shortWidth * 2 + gap * 2 <= availableWidth) Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
                field("year", "年", absolute.year, Modifier.width(yearWidth))
                field("month", "月", absolute.month, Modifier.width(shortWidth))
                field("day", "日", absolute.day, Modifier.width(shortWidth))
            } else Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap)) {
                field("year", "年", absolute.year, Modifier.width(yearWidth.coerceAtMost(availableWidth)))
                if (shortWidth * 2 + gap <= availableWidth) Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
                    field("month", "月", absolute.month, Modifier.width(shortWidth))
                    field("day", "日", absolute.day, Modifier.width(shortWidth))
                } else {
                    field("month", "月", absolute.month)
                    field("day", "日", absolute.day)
                }
            }
        }
        Text("以打开时 ${reference.format(DateTimeFormatter.ofPattern("uuuu.MM.dd"))} 为基准", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("task-date-reference"))
        Text(date?.let { "目标日期 · ${it.format(format)}" } ?: if (invalid) {
            if (offset != null) "请输入有效的非负整数天数" else "请输入真实的年月日"
        } else "目标日期 · 请填写日期", Modifier.fillMaxWidth().testTag("task-date-target").semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = date?.let { "目标日期 $it" } ?: "日期尚未有效"
        }, style = MaterialTheme.typography.bodyMedium,
            color = if (invalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
    }
}
