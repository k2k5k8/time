package com.cch.momentmark.ui.components

import android.view.WindowManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.cch.momentmark.ui.theme.MomentMarkTokens

/** Controlled group draft. Only the owner commits a name and its chosen emoji to storage. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupEditorDialog(
    name: String,
    iconKey: String,
    isSaving: Boolean,
    errorMessage: String?,
    onNameChanged: (String) -> Unit,
    onIconChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    PixelMotionDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(decorFitsSystemWindows = false),
    ) { visual ->
        val window = (LocalView.current.parent as DialogWindowProvider).window
        SideEffect { window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE) }
        PixelPanel(
            Modifier.then(visual)
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.ime))
                .fillMaxWidth().testTag("group-editor"),
        ) {
            Column(Modifier.fillMaxWidth().padding(MomentMarkTokens.SpaceInner)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "新建分组线路", Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    PixelButton(
                        label = "关闭新建分组", onClick = onDismiss,
                        enabled = !isSaving, variant = PixelButtonVariant.Ghost,
                        icon = PixelButtonIcon.Close, layout = PixelButtonLayout.Icon,
                    )
                }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard),
                ) {
                    PixelTextInput(
                        label = "组别名称", value = name, placeholder = "", contentDescription = "组别名称",
                        onValueChange = onNameChanged, singleLine = true, enabled = !isSaving,
                        framed = false, followCursor = true,
                    )
                    PixelTextInput(
                        label = "Emoji 表情", value = if (iconKey in listOf("travel", "work", "heart", "study", "family", "health", "memory", "inspire", "default")) pixelGroupEmoji(iconKey) else iconKey, placeholder = "",
                        contentDescription = "分组 Emoji 表情", onValueChange = onIconChanged,
                        singleLine = true, enabled = !isSaving, framed = false, followCursor = true,
                    )
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit),
                        verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit),
                    ) {
                        listOf("🎓", "💞", "✈️", "💼", "🏠", "🍎", "🎁", "💡", "🎯", "🏆", "📚", "🎨", "🎮", "🌱", "🐾", "✨").forEach { emoji ->
                            PixelButton(
                                label = emoji, onClick = { onIconChanged(emoji) },
                                contentDescription = "选择表情 $emoji", selected = iconKey.isNotBlank() && pixelGroupEmoji(iconKey) == emoji,
                                enabled = !isSaving, variant = PixelButtonVariant.Ghost,
                                layout = PixelButtonLayout.Compact,
                            )
                        }
                    }
                    errorMessage?.let {
                        Text(
                            it, Modifier.testTag("group-editor-error").semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = MomentMarkTokens.SpaceCard),
                    horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard),
                ) {
                    PixelButton("取消", onDismiss, Modifier.weight(1f), variant = PixelButtonVariant.Ghost, enabled = !isSaving)
                    PixelButton("创建分组", onConfirm, Modifier.weight(1f), loading = isSaving)
                }
            }
        }
    }
}
