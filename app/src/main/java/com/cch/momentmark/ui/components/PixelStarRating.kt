package com.cch.momentmark.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cch.momentmark.ui.theme.MomentMarkTokens

/** Each glyph shares its own radio target; a second tap clears the rating. */
@Composable
fun PixelStarRating(
    value: Int?,
    onValueChange: ((Int?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    max: Int = 3,
    /**
     * design.html `.rarity-stars`：名词形态的递进星串（13/17/21px 基线对齐、gap 2px）。
     * 为 false 时使用等宽星串（任务难度等场景）。
     */
    progressive: Boolean = false,
    minRowHeight: Dp? = null,
    contentDescription: (Int) -> String = { "$it 星" },
) {
    require(max > 0) { "max must be positive" }
    val selectedValue = value?.coerceIn(0, max)
    val density = LocalDensity.current
    val physicalDensity = LocalView.current.resources.displayMetrics.density
    val target = if (onValueChange == null) 0.dp else with(density) {
        (MomentMarkTokens.ButtonTouchTargetMin.value * physicalDensity).toDp()
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        (1..max).forEach { option ->
            val chosen = selectedValue == option
            val label = contentDescription(option)
            val size = if (progressive) MomentMarkTokens.FormRarityStarSizes.getOrElse(option - 1) {
                MomentMarkTokens.FormRarityStarSizes.last()
            } else 17.sp
            val cell = Modifier
                .sizeIn(minWidth = target, minHeight = maxOf(target, minRowHeight ?: 0.dp))
                .semantics(mergeDescendants = true) {
                    this.contentDescription = label
                    this.selected = chosen
                    if (chosen) stateDescription = "已选择"
                }
            Box(
                modifier = if (onValueChange == null) cell else cell.clickable(
                    interactionSource = null, indication = null, role = Role.RadioButton,
                ) { onValueChange(if (chosen) null else option) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "★",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = size, lineHeight = size, fontWeight = FontWeight.Bold,
                    ),
                    color = if (option <= (selectedValue ?: 0)) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
