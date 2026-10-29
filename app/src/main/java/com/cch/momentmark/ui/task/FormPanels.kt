package com.cch.momentmark.ui.task

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.*
import com.cch.momentmark.ui.components.*
import com.cch.momentmark.ui.theme.MomentMarkTokens
import com.cch.momentmark.ui.theme.LocalMmExtendedColors

/** Optional energy: only a user click toggles; assignment/refill callbacks keep their meaning. */
@Composable
internal fun DifficultyPanel(difficulty: Int?, onDifficultySelected: (Int?) -> Unit, enabled: Boolean = true, framed: Boolean = true) {
    val density = LocalDensity.current
    val body: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().then(if (framed) Modifier.padding(MomentMarkTokens.FormPanelPaddingHorizontal) else Modifier),
            verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit)) {
            TaskFormSectionLabel("精力投入", PixelButtonIcon.Star)
            @Composable fun option(value: Int, modifier: Modifier) {
                val label = listOf("轻量", "适中", "费力")[value - 1]
                val isSelected = difficulty == value
                val action = { onDifficultySelected(if (isSelected) null else value) }
                PixelButton("${"★".repeat(value)}\n$label", action,
                    modifier.testTag("task-energy-$value").clearAndSetSemantics {
                        contentDescription = "$value 星，$label，精力投入"
                        role = Role.Button
                        selected = isSelected
                        stateDescription = if (isSelected) "已选择，再次点击取消" else "未选择"
                        if (enabled) onClick(if (isSelected) "取消$label" else "选择$label") { action(); true }
                        else disabled()
                    }, variant = PixelButtonVariant.Ghost,
                    selected = isSelected, selectedColors = LocalMmExtendedColors.current.task.effort(value),
                    enabled = enabled)
            }
            TaskFormChoiceGrid(listOf("★\n轻量", "★★\n适中", "★★★\n费力"),
                columns = if (density.fontScale > 1.3f) listOf(1) else listOf(3, 1)) { index, slot ->
                option(index + 1, slot)
            }
        }
    }
    if (framed) PixelPanel(Modifier.fillMaxWidth()) { body() } else body()
}

@Composable
internal fun TaskFormSectionLabel(label: String, icon: PixelButtonIcon? = null) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit * 2)) {
        icon?.let { PixelButtonGlyph(it, MaterialTheme.colorScheme.onSurface) }
        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface)
    }
}

/** One main boundary per section; embedded fields own only their input/control border. */
@Composable
internal fun TaskFormSection(tag: String, content: @Composable ColumnScope.() -> Unit) {
    PixelPanel(Modifier.fillMaxWidth().testTag(tag)) {
        Column(Modifier.fillMaxWidth().padding(
            horizontal = MomentMarkTokens.FormPanelPaddingHorizontal,
            vertical = MomentMarkTokens.FormPanelPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard), content = content)
    }
}

/** Fine local connector points at the active entry without adding another raised panel. */
@Composable
internal fun TaskFormConnectedBody(anchorCenterInRoot: Float?, modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit) {
    val outline = MaterialTheme.colorScheme.outline
    var bodyLeft by remember { mutableStateOf<Float?>(null) }
    Column(modifier.fillMaxWidth().onGloballyPositioned { bodyLeft = it.positionInRoot().x }.drawBehind {
        val stroke = MomentMarkTokens.PxThinBorderWidth.toPx()
        val gap = MomentMarkTokens.SpaceCompact.toPx()
        // Measure the real stationary button target in the same root coordinate space.
        // No inferred slot count, shadow allowance, or assumptions about row wrapping.
        val center = anchorCenterInRoot?.let { anchor -> bodyLeft?.let { anchor - it } }
        if (center != null && center in gap..(size.width - gap)) {
            drawLine(outline, Offset(0f, 0f), Offset(center - gap, 0f), stroke)
            drawLine(outline, Offset(center + gap, 0f), Offset(size.width, 0f), stroke)
            drawLine(outline, Offset(center - gap, 0f), Offset(center, gap), stroke)
            drawLine(outline, Offset(center, gap), Offset(center + gap, 0f), stroke)
        } else drawLine(outline, Offset.Zero, Offset(size.width, 0f), stroke)
        drawLine(outline, Offset(0f, 0f), Offset(0f, size.height), stroke)
        drawLine(outline, Offset(size.width, 0f), Offset(size.width, size.height), stroke)
        drawLine(outline, Offset(0f, size.height), Offset(size.width, size.height), stroke)
    }.padding(MomentMarkTokens.SpaceInner),
        verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard), content = content)
}
