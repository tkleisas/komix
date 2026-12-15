package dev.komix.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.editor.EditorTool

@Composable
fun FillDialogHost(editor: EditorStateHolder, showFill: Boolean, onDismissFill: () -> Unit) {
    if (showFill) {
        FillDialog(
            initialColor = editor.fillColorArgb,
            initialExpandPt = editor.fillExpandPt,
            initialFeatherPt = editor.fillFeatherPt,
            recentColors = editor.recentColors,
            onColorSelected = { color ->
                editor.setFillColor(color, editor.fillExpandPt, editor.fillFeatherPt)
            },
            onFillColor = { color, expand, feather ->
                editor.setFillColor(color, expand, feather)
                editor.panels.fillPanel(color, expand, feather)
            },
            onApplyTone = { tone, expand, feather ->
                editor.setFillColor(tone.foregroundArgb, expand, feather)
                editor.panels.tonePanel(tone, expand, feather)
            },
            onBucket = { color, expand, feather ->
                editor.setFillColor(color, expand, feather)
                editor.selectTool(EditorTool.BUCKET)
            },
            onLassoFill = { color, expand, feather ->
                editor.setFillColor(color, expand, feather)
                editor.selectTool(EditorTool.LASSO_FILL)
            },
            onDismiss = onDismissFill
        )
    }
    val target = editor.fillSelection.editTarget
    if (target != null) {
        FillEditDialog(
            initialColor = target.colorArgb,
            recentColors = editor.recentColors,
            onConfirm = { color -> editor.fillSelection.applyColor(color) },
            onDismiss = { editor.fillSelection.clear() }
        )
    }
}

@Composable
private fun FillEditDialog(
    initialColor: Int,
    recentColors: List<Int>,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedColor by remember(initialColor) { mutableIntStateOf(initialColor) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fill_edit_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorColorSwatches(
                    selected = selectedColor,
                    descriptionRes = R.string.fill_swatch,
                    tagPrefix = EditorTestTags.FILL_EDIT_SWATCH,
                    recentColors = recentColors,
                    onSelected = { selectedColor = it }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selectedColor) },
                modifier = Modifier.testTag(EditorTestTags.FILL_EDIT_APPLY)
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
