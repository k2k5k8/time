package com.cch.momentmark.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cch.momentmark.ui.theme.MomentMarkTokens

data class GroupChipItem(val id: String, val label: String, val iconKey: String? = null)

/** Show every route on the form. Long names and large fonts wrap inside their own chip. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupChipRail(
    items: List<GroupChipItem>,
    selectedGroupId: String,
    onGroupSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    includeNone: Boolean = true,
    selectedBorderColor: Color = MaterialTheme.colorScheme.secondary,
    unselectedBorderColor: Color = MaterialTheme.colorScheme.outline,
    selectedBackgroundColor: Color = MaterialTheme.colorScheme.secondary,
    unselectedBackgroundColor: Color = MaterialTheme.colorScheme.surface,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit),
        horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.FormPartyRailGap),
    ) {
        if (includeNone) {
            GroupChipItemView(
                item = GroupChipItem("", "无阵营"),
                selected = selectedGroupId.isBlank(),
                onSelected = { onGroupSelected("") },
                selectedBorderColor = selectedBorderColor,
                unselectedBorderColor = unselectedBorderColor,
                selectedBackgroundColor = selectedBackgroundColor,
                unselectedBackgroundColor = unselectedBackgroundColor,
            )
        }
        items.forEach { item ->
            key(item.id) {
            GroupChipItemView(
                item = item,
                selected = selectedGroupId == item.id,
                onSelected = { onGroupSelected(if (!includeNone && item.id == selectedGroupId) "" else item.id) },
                selectedBorderColor = selectedBorderColor,
                unselectedBorderColor = unselectedBorderColor,
                selectedBackgroundColor = selectedBackgroundColor,
                unselectedBackgroundColor = unselectedBackgroundColor,
            )
            }
        }
    }
}

@Composable
private fun GroupChipItemView(
    item: GroupChipItem,
    selected: Boolean,
    onSelected: () -> Unit,
    selectedBorderColor: Color,
    unselectedBorderColor: Color,
    selectedBackgroundColor: Color,
    unselectedBackgroundColor: Color,
) {
    val pressInteraction = remember { MutableInteractionSource() }
    val border = if (selected) selectedBorderColor else unselectedBorderColor
    val bg = if (selected) selectedBackgroundColor else unselectedBackgroundColor
    val text = if (selected) {
        when {
            selectedBackgroundColor == MaterialTheme.colorScheme.tertiary -> MaterialTheme.colorScheme.onTertiary
            selectedBackgroundColor == MaterialTheme.colorScheme.secondary -> MaterialTheme.colorScheme.onSecondary
            selectedBackgroundColor == MaterialTheme.colorScheme.error -> MaterialTheme.colorScheme.onError
            selectedBackgroundColor == MaterialTheme.colorScheme.primary -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurface
        }
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val touchHeight = with(LocalDensity.current) {
        (MomentMarkTokens.ButtonTouchTargetMin.value * LocalView.current.resources.displayMetrics.density).toDp()
    }
    Box(
        modifier = Modifier
            .heightIn(min = touchHeight)
            .semantics(mergeDescendants = true) {
                contentDescription = "分组 ${item.label}"
                this.selected = selected
            }
            .clickable(interactionSource = pressInteraction, indication = null, role = Role.RadioButton, onClick = onSelected),
        contentAlignment = Alignment.Center,
    ) {
        PixelPanel(
            backgroundColor = bg,
            borderColor = border,
            borderWidth = MomentMarkTokens.PxThinBorderWidth,
            shadowOffset = MomentMarkTokens.PxShadowOffsetSmall,
            fillWidth = false,
            sunken = selected,
            pressInteractionSource = pressInteraction,
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = MomentMarkTokens.SpaceCompact,
                    vertical = MomentMarkTokens.FormChipPaddingVertical,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit),
            ) {
                item.iconKey?.let {
                    Text(pixelGroupEmoji(it), style = TextStyle(fontSize = 14.sp, lineHeight = 18.sp))
                }
                Text(
                    item.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        lineHeight = MomentMarkTokens.FormChipLineHeight,
                    ),
                    color = text,
                )
            }
        }
    }
}
