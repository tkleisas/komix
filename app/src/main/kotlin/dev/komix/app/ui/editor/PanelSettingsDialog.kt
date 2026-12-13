package dev.komix.app.ui.editor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.BorderStyle

@Composable
fun PanelSettingsDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    val ordered = editor.page.panels.sortedBy { it.readingOrder }
    val active = editor.activePanel
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.panel_settings_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = active?.let {
                        stringResource(
                            R.string.panel_label,
                            ordered.indexOfFirst { panel -> panel.id == it.id } + 1
                        )
                    }.orEmpty(),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(stringResource(R.string.border_style))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BorderStyle.entries.forEach { style ->
                        FilterChip(
                            selected = active?.border?.style == style,
                            onClick = { editor.panels.setPanelBorder(style) },
                            label = { Text(stringResource(style.labelRes())) },
                            modifier = Modifier.testTag(EditorTestTags.borderStyle(style.name))
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.panel_order_title),
                    style = MaterialTheme.typography.titleSmall
                )
                ordered.forEachIndexed { index, panel ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.panel_label, index + 1),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { editor.panels.movePanelReadingOrder(panel.id, -1) },
                            enabled = index > 0,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag(EditorTestTags.panelOrderUp(panel.id.value))
                        ) {
                            Icon(
                                Icons.Outlined.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.panel_move_up)
                            )
                        }
                        IconButton(
                            onClick = { editor.panels.movePanelReadingOrder(panel.id, 1) },
                            enabled = index < ordered.lastIndex,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag(EditorTestTags.panelOrderDown(panel.id.value))
                        ) {
                            Icon(
                                Icons.Outlined.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.panel_move_down)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

private fun BorderStyle.labelRes(): Int = when (this) {
    BorderStyle.NONE -> R.string.border_none
    BorderStyle.LINE -> R.string.border_line
    BorderStyle.DOUBLE -> R.string.border_double
}
