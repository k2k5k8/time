package com.cch.momentmark.ui.task

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.cch.momentmark.ui.theme.MomentMarkTokens

/** Equal visible bodies, centered last row. Complete labels determine the column count. */
@Composable
internal fun TaskFormChoiceGrid(
    labels: List<String>,
    modifier: Modifier = Modifier,
    columns: List<Int> = listOf(labels.size, 1),
    icons: List<Boolean> = List(labels.size) { false },
    onColumnsChanged: (Int) -> Unit = {},
    content: @Composable (Int, Modifier) -> Unit,
) {
    val density = LocalDensity.current
    val physicalDensity = LocalView.current.resources.displayMetrics.density
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val gap = MomentMarkTokens.SpaceUnit
    val minimum = with(density) {
        val text = labels.indices.maxOf { index ->
            val width = measurer.measure(labels[index], style, softWrap = false).size.width.toDp()
            // PixelButtonLabel stacks its icon at large fonts; account for that same policy.
            width + if (icons[index] && fontScale < 1.5f) MomentMarkTokens.FormButtonIconSize + gap else 0.dp
        }
        maxOf((48f * physicalDensity).toDp(), text + MomentMarkTokens.SpaceInner * 2)
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val count = columns.distinct().sortedDescending().firstOrNull {
            it > 0 && (maxWidth - gap * (it - 1)) / it >= minimum
        } ?: 1
        SideEffect { onColumnsChanged(count) }
        val width = (maxWidth - gap * (count - 1)) / count
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
            labels.indices.chunked(count).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(gap, androidx.compose.ui.Alignment.CenterHorizontally)) {
                    row.forEach { index -> content(index, Modifier.width(width).fillMaxHeight()) }
                }
            }
        }
    }
}
