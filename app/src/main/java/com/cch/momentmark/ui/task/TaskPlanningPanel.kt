package com.cch.momentmark.ui.task

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import com.cch.momentmark.domain.model.TaskPlanPeriod
import com.cch.momentmark.domain.model.resolveTaskPlanPeriod
import com.cch.momentmark.ui.components.*
import com.cch.momentmark.ui.theme.MomentMarkTokens
import com.cch.momentmark.ui.theme.MmSemanticColor
import com.cch.momentmark.ui.theme.LocalMmExtendedColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** 页面提供状态/回调，轮盘仅维护候选；独立截止不随计划日期变化。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskPlanningPanel(state: TaskFormUiState, vm: TaskFormViewModel, extras: @Composable () -> Unit = {}) {
    var dateTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var dateDraft by rememberSaveable { mutableStateOf(state.dueDateText) }
    var intendedDay by rememberSaveable { mutableIntStateOf(1) }
    val arrangementAnchors = remember { mutableStateMapOf<TaskArrangement, Float>() }
    val advancedAnchors = remember { mutableStateMapOf<TaskAdvancedEditor, Float>() }
    var timeTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var timeDraft by rememberSaveable { mutableStateOf("09:00") }
    var timeNow by rememberSaveable { mutableStateOf("09:00") }
    fun openTime(target: String) {
        timeNow = vm.currentMinute().toString()
        timeDraft = vm.initialTimeSelection(target == "deadline").toString()
        timeTarget = target
    }
    val arrangementErrorRequest = remember { BringIntoViewRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    LaunchedEffect(state.arrangementErrorRevision) {
        if (state.arrangementError) {
            focus.clearFocus(); keyboard?.hide()
            arrangementErrorRequest.bringIntoView()
        }
    }
    androidx.activity.compose.BackHandler(enabled = state.arrangementEditor != null && timeTarget == null && dateTarget == null &&
        state.dayOffsetDraft == null && state.dateInputDraft == null && !state.isSaving && !state.isSaved) { vm.dismissArrangementEditor() }
    val taskColors = LocalMmExtendedColors.current.task
    val scheme = MaterialTheme.colorScheme
    val settingColors = MmSemanticColor(scheme.secondary, scheme.secondaryContainer, scheme.onSecondaryContainer)
    val effectivePeriod = resolveTaskPlanPeriod(state.planPeriod, runCatching { LocalTime.parse(state.planTimeText) }.getOrNull())
    val enabled = !state.isLoading && !state.isSaving && !state.isSaved
    val customWeekdays = state.customWeekdays || state.weekdays.size < 7
    val today = LocalDate.parse(state.quickTodayDateText.replace('.', '-'))
    fun parse(value: String) = runCatching { LocalDate.parse(value.replace('.', '-')) }.getOrDefault(today)
    fun openDate(target: String, value: String) {
        dateDraft = parse(value).toString(); intendedDay = parse(value).dayOfMonth; dateTarget = target
    }
    @Composable fun note(value: String) { Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall) }
    @Composable fun action(label: String, icon: PixelButtonIcon? = null, click: () -> Unit) {
        TaskFormAction(label, click, icon = icon, enabled = enabled)
    }
    @Composable fun disclosure(label: String, open: Boolean, icon: PixelButtonIcon, click: () -> Unit) {
        TaskFormAction(label, click, Modifier.fillMaxWidth(), icon, enabled, expanded = open, field = true)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard)) {
        // Repeat occurrences keep their locked date in the page header; do not repeat it here.
        if (state.repeatRuleId == null) TaskFormSection("task-section-date") {
            val dateLabel = if (state.repeating) "重复开始日" else "任务日期"
            TaskFormSectionLabel(dateLabel, PixelButtonIcon.Calendar)
            val dates = listOf("今天" to state.quickTodayDateText, "明天" to state.quickTomorrowDateText,
                "后天" to state.quickAfterTomorrowDateText)
            TaskFormChoiceGrid(dates.map { it.first } + "自定义", columns = listOf(4, 2, 1),
                modifier = Modifier.testTag("task-date-choices")) { index, slot ->
                if (index < 3) TaskFormAction(dates[index].first, { vm.chooseRelativeDate(index.toLong()) }, slot,
                    enabled = enabled, selected = parse(state.dueDateText) == parse(dates[index].second), fillSlot = true)
                else TaskFormAction("自定义", { vm.openDayOffset() }, slot,
                    enabled = enabled, selected = dates.none { parse(it.second) == parse(state.dueDateText) }, fillSlot = true)
            }
        }
        TaskFormSection("task-section-arrangement") {
            TaskFormReveal(true, "form-arrangement") {
                TaskFormSectionLabel("执行安排", PixelButtonIcon.Clock)
                note("选择随时、时段或具体时间")
                if (state.arrangementError) Text("请选择执行安排", color = scheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.bringIntoViewRequester(arrangementErrorRequest).semantics {
                        liveRegion = LiveRegionMode.Polite; error("请选择执行安排")
                    })
                if (state.arrangementChosen) note("当前安排 · " + when (state.arrangement) {
                    TaskArrangement.ANYTIME -> "随时"
                    TaskArrangement.PERIOD -> listOf("随时", "早", "中", "晚")[state.planPeriod.ordinal]
                    TaskArrangement.TIME -> state.planTimeText
                })
                val arrangements = listOf(Triple("随时", TaskArrangement.ANYTIME, PixelButtonIcon.Calendar),
                    Triple("时段", TaskArrangement.PERIOD, PixelButtonIcon.Sunrise),
                    Triple("时间", TaskArrangement.TIME, PixelButtonIcon.Clock))
                TaskFormChoiceGrid(listOf("随时", "时段 ▸", "时间 ▸"), columns = listOf(3, 1),
                    icons = listOf(true, true, true), modifier = Modifier.testTag("task-arrangement-choices")) { index, slot ->
                        val (label, mode, icon) = arrangements[index]
                        TaskFormAction(label, { vm.chooseArrangement(mode) },
                            slot.onGloballyPositioned { arrangementAnchors[mode] = it.positionInRoot().x + it.size.width / 2f },
                            icon, enabled, selected = state.selectedArrangement == mode, fillSlot = true,
                            expanded = if (mode != TaskArrangement.ANYTIME) state.arrangementEditor == mode else null,
                            selectedColors = taskColors.period(if (mode == TaskArrangement.ANYTIME) TaskPlanPeriod.ANYTIME else effectivePeriod))
                }
                // A single reveal replaces its body immediately when switching candidates.
                TaskFormReveal(state.arrangementEditor != null, "form-arrangement-editor") {
                    val editor = state.arrangementEditor
                    if (editor != null) TaskFormConnectedBody(
                        arrangementAnchors[editor], Modifier.testTag(if (editor == TaskArrangement.TIME) "task-plan-time-body" else "task-plan-period-body")) {
                        if (editor == TaskArrangement.PERIOD) {
                            val periods = TaskPlanPeriod.entries.filter { it != TaskPlanPeriod.ANYTIME }
                            TaskFormChoiceGrid(listOf("早", "中", "晚"), icons = listOf(true, true, true), columns = listOf(3, 1)) { index, slot ->
                                val period = periods[index]
                                TaskFormAction(listOf("早", "中", "晚")[index], { vm.selectPeriod(period) }, slot,
                                    when (period) { TaskPlanPeriod.MORNING -> PixelButtonIcon.Sunrise; TaskPlanPeriod.MIDDAY -> PixelButtonIcon.Sun; else -> PixelButtonIcon.Moon },
                                    enabled, selected = state.arrangementChosen && state.arrangement == TaskArrangement.PERIOD && state.planPeriod == period,
                                    selectedColors = taskColors.period(period), fillSlot = true)
                            }
                        } else state.planTimeDraft?.let { draft ->
                            TimeWheelContent(LocalTime.parse(draft),
                                TimeWheelCopy("计划时间", "候选时间 · $draft", "", "时", "分", "当前时刻", "下一个整点", "取消", "确认时间", ""),
                                LocalTime.parse(state.planTimeNow), vm::updatePlanTimeDraft, vm::confirmPlanTimeDraft,
                                vm::dismissArrangementEditor, enabled = enabled, inline = true)
                        }
                    }
                }
            }
        }
        extras()
        TaskFormSection("task-section-advanced") {
            disclosure(state.advancedSummary(), state.advancedOpen, PixelButtonIcon.Settings) { vm.toggleAdvanced() }
            TaskFormReveal(state.advancedOpen, "form-advanced") {
                val active = state.activeEditor
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val count = if (state.editingTaskId == null) 3 else 2
                    val gap = MomentMarkTokens.SpaceUnit
                    val width = (maxWidth - gap * (count - 1)) / count
                    val slot = Modifier.width(width).fillMaxHeight()
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).testTag("advanced-actions"),
                        horizontalArrangement = Arrangement.spacedBy(gap, androidx.compose.ui.Alignment.CenterHorizontally)) {
                    TaskFormAction("重要", { vm.setImportant(!state.important) }, slot, PixelButtonIcon.Star,
                        enabled = enabled, checked = state.important, shortLabel = true,
                        selectedColors = taskColors.important, fillSlot = true)
                    TaskFormAction("截止", { vm.toggleAdvancedEditor(TaskAdvancedEditor.DEADLINE) }, slot.onGloballyPositioned { advancedAnchors[TaskAdvancedEditor.DEADLINE] = it.positionInRoot().x + it.size.width / 2f }, PixelButtonIcon.Clock,
                        enabled = enabled, selected = state.deadlineEnabled, editing = active == TaskAdvancedEditor.DEADLINE,
                        selectedColors = settingColors, shortLabel = true, fillSlot = true)
                    if (state.editingTaskId == null) TaskFormAction("重复", { vm.toggleAdvancedEditor(TaskAdvancedEditor.REPEAT) },
                        slot.onGloballyPositioned { advancedAnchors[TaskAdvancedEditor.REPEAT] = it.positionInRoot().x + it.size.width / 2f }, PixelButtonIcon.Repeat, enabled = enabled, selected = state.repeating,
                        editing = active == TaskAdvancedEditor.REPEAT, selectedColors = settingColors, shortLabel = true, fillSlot = true)
                }
                }
                // One shared body: switching changes its contents immediately, so outgoing fields
                // cannot overlap or expose a second live editor during a reveal transition.
                TaskFormReveal(active != null, "form-advanced-editor") {
                    if (active != null) TaskFormConnectedBody(
                        anchorCenterInRoot = advancedAnchors[active],
                        modifier = Modifier.testTag("advanced-editor-${active.name.lowercase()}")) {
                        when (active) {
                            TaskAdvancedEditor.DEADLINE -> {
                                note("截止设置")
                                if (state.repeating) note("最晚完成 · 每个执行日当天") else {
                                    TaskFormAction("截止日期 ${state.deadlineDateText}", { openDate("deadline", state.deadlineDateText) },
                                        Modifier.fillMaxWidth(), PixelButtonIcon.Calendar, enabled, field = true)
                                    val deadlines = listOf("截止今天" to state.quickTodayDateText, "截止明天" to state.quickTomorrowDateText)
                                    TaskFormChoiceGrid(deadlines.map { it.first }, icons = listOf(true, true), columns = listOf(2, 1)) { index, slot ->
                                        val (label, value) = deadlines[index]
                                        TaskFormAction(label, { vm.updateDeadlineDate(value) }, slot, icon = PixelButtonIcon.Calendar, enabled = enabled, fillSlot = true)
                                    }
                                }
                                TaskFormAction("截止时间 ${state.dueTimeText.ifBlank { "待选时间" }}", { openTime("deadline") },
                                    Modifier.fillMaxWidth(), PixelButtonIcon.Clock, enabled, field = true)
                                if (state.deadlineEnabled && state.deadlineRepeating != state.repeating) {
                                    note(if (state.repeating) "原截止属于单次任务，请确认每日截止。" else "原截止属于重复任务，请确认单次截止日期。")
                                    action(if (state.repeating) "改为每日截止 ${state.dueTimeText}" else "改为单次截止 ${state.deadlineDateText}", PixelButtonIcon.Clock) { vm.confirmDeadlineScope() }
                                }
                            }
                            TaskAdvancedEditor.REPEAT -> {
                                note("重复任务")
                                TaskFormChoiceGrid(listOf("不重复", "每天", "每周自选"), columns = listOf(3, 1)) { index, slot ->
                                    when (index) {
                                        0 -> TaskFormAction("不重复", { vm.setRepeating(false) }, slot, enabled = enabled, selected = !state.repeating, fillSlot = true)
                                        1 -> TaskFormAction("每天", { vm.chooseRepeatMode(custom = false) }, slot, enabled = enabled, selected = state.repeating && !customWeekdays && state.weekdays.size == 7, fillSlot = true)
                                        else -> TaskFormAction("每周自选", { vm.chooseRepeatMode(custom = true) }, slot, enabled = enabled, selected = state.repeating && (customWeekdays || state.weekdays.size < 7), fillSlot = true)
                                    }
                                }
                                if (state.repeating) {
                                    if (customWeekdays || state.weekdays.size < 7) TaskFormChoiceGrid(
                                        listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日"), columns = listOf(4, 2, 1),
                                        modifier = Modifier.testTag("task-weekday-choices")) { index, slot ->
                                        val day = DayOfWeek.entries[index]
                                        val chosen = day in state.weekdays
                                        TaskFormAction("周${listOf("一", "二", "三", "四", "五", "六", "日")[day.ordinal]}",
                                            { vm.setWeekdays(if (chosen) state.weekdays - day else state.weekdays + day) },
                                            slot, enabled = enabled, selected = chosen, fillSlot = true)
                                    }
                                    TaskFormAction("结束日 ${state.repeatEndText.ifBlank { "未设置" }}", { openDate("end", state.repeatEndText.ifBlank { state.dueDateText }) },
                                        Modifier.fillMaxWidth(), PixelButtonIcon.Calendar, enabled, field = true)
                                    if (state.repeatEndText.isNotBlank()) action("清除结束日", PixelButtonIcon.Close) { vm.updateRepeatEnd("") }
                                    note("结束日包含当天")
                                }
                            }
                        }
                        state.errorMessage?.takeUnless { state.arrangementError }?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                if (!state.repeating && state.repeatRuleId == null) {
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    note("未完成处理")
                    TaskFormChoiceGrid(listOf("手动", "自动顺延"), icons = listOf(false, true), columns = listOf(2, 1)) { index, slot ->
                        if (index == 0) TaskFormAction("手动", { vm.setAutoDefer(false) }, slot, enabled = enabled, selected = !state.autoDefer, fillSlot = true)
                        else TaskFormAction("自动顺延", { vm.setAutoDefer(!state.autoDefer) }, slot, PixelButtonIcon.Repeat, enabled, selected = state.autoDefer, fillSlot = true)
                    }
                }
            }
            val planTime = runCatching { LocalTime.parse(state.planTimeText) }.getOrNull()
            val deadline = runCatching { LocalTime.parse(state.dueTimeText) }.getOrNull()
            if (state.deadlineEnabled && planTime != null && deadline != null &&
                (state.repeating || parse(state.dueDateText).atTime(planTime) > parse(state.deadlineDateText).atTime(deadline)) &&
                (!state.repeating || planTime > deadline)) note("计划时间晚于截止")
        }
    }
    val timeSelection = LocalTime.parse(timeDraft)
    PixelTimeWheel(timeTarget == "deadline", timeSelection,
        TimeWheelCopy("选择截止时间", "截止时间 · $timeDraft", "", "时", "分", "当前时刻", "下一个整点", "取消", "确认截止时间", "移除截止"),
        LocalTime.parse(timeNow), { timeDraft = it.toString() },
        { vm.updateTime(timeDraft); timeTarget = null },
        { vm.setDeadline(false); timeTarget = null }, { timeTarget = null })
    TaskDateInputDialog(state.dayOffsetDraft, state.dateInputDraft, vm::updateDayOffsetInput, vm::selectDayOffset,
        vm::updateDateInput, vm::selectDatePreset,
        { if (state.dayOffsetDraft != null) vm.confirmDayOffset() else vm.confirmDateInput() },
        { if (state.dayOffsetDraft != null) vm.dismissDayOffset() else vm.dismissDateInput() },
        dateKind = if (state.repeating) "重复开始日" else "任务日期")
    val selection = DateWheelSelection(parse(dateDraft), intendedDay)
    PixelDateWheel(dateTarget != null, selection, dateWheelYearRange(today, selection.date),
        DateWheelCopy("选择${when (dateTarget) { "deadline" -> "截止日期"; "end" -> "重复结束日"; else -> if (state.repeating) "重复开始日" else "计划日期" }}",
            selection.date.toString(), "选择日期", null, "年", "月", "日", "今天", "取消", "确认日期"),
        { dateDraft = selection.withYear(it).date.toString() }, { dateDraft = selection.withMonth(it).date.toString() },
        { dateDraft = selection.withDay(it).date.toString(); intendedDay = it },
        { dateDraft = today.toString(); intendedDay = today.dayOfMonth },
        { when (dateTarget) { "deadline" -> vm.updateDeadlineDate(selection.date.toString()); "end" -> vm.updateRepeatEnd(selection.date.toString()); else -> vm.updateDate(selection.date.toString()) }; dateTarget = null },
        { dateTarget = null })
}
