@file:Suppress("MagicNumber")

package dev.komix.app.ui.editor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.PageLayoutPreset

private const val DEFAULT_MARGIN_PT = 36f
private const val DEFAULT_GUTTER_PT = 18f

@Composable
fun LayoutDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    var preset by remember { mutableStateOf(PageLayoutPreset.GRID_2X2) }
    var margin by remember { mutableFloatStateOf(DEFAULT_MARGIN_PT) }
    var gutter by remember { mutableFloatStateOf(DEFAULT_GUTTER_PT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.layout_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PageLayoutPreset.entries.forEach { option ->
                        FilterChip(
                            selected = preset == option,
                            onClick = { preset = option },
                            label = { Text(stringResource(option.labelRes())) },
                            modifier = Modifier.testTag(EditorTestTags.layoutPreset(option.name))
                        )
                    }
                }
                Text(stringResource(R.string.layout_margin, margin.toInt()))
                Slider(
                    value = margin,
                    onValueChange = { margin = it },
                    valueRange = 16f..72f,
                    modifier = Modifier.fillMaxWidth().testTag(EditorTestTags.LAYOUT_MARGIN)
                )
                Text(stringResource(R.string.layout_gutter, gutter.toInt()))
                Slider(
                    value = gutter,
                    onValueChange = { gutter = it },
                    valueRange = 4f..40f,
                    modifier = Modifier.fillMaxWidth().testTag(EditorTestTags.LAYOUT_GUTTER)
                )
                Text(
                    text = stringResource(R.string.layout_warning),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    editor.panels.applyLayout(preset, margin, gutter)
                    onDismiss()
                },
                modifier = Modifier.testTag(EditorTestTags.LAYOUT_APPLY)
            ) {
                Text(stringResource(R.string.layout_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun PageLayoutPreset.labelRes(): Int = when (this) {
    PageLayoutPreset.GRID_2X2 -> R.string.layout_2x2
    PageLayoutPreset.GRID_3X2 -> R.string.layout_3x2
    PageLayoutPreset.SPLASH -> R.string.layout_splash
    PageLayoutPreset.TOP_SPLASH -> R.string.layout_top_splash
}
