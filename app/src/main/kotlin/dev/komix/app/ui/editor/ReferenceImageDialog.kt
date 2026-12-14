package dev.komix.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder

private const val PERCENT_SCALE = 100

@Composable
fun ReferenceImageDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    val image = editor.selectedReferenceItem() ?: return
    var opacity by remember(image.id) { mutableFloatStateOf(image.opacity) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reference_image_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.reference_image_opacity, (opacity * PERCENT_SCALE).toInt()))
                Slider(
                    value = opacity,
                    onValueChange = { opacity = it },
                    valueRange = 0.05f..1f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(EditorTestTags.REFERENCE_OPACITY)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    editor.setSelectedReferenceOpacity(opacity)
                    onDismiss()
                },
                modifier = Modifier.testTag(EditorTestTags.REFERENCE_APPLY)
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        editor.deleteSelectedReference()
                        onDismiss()
                    },
                    modifier = Modifier.testTag(EditorTestTags.REFERENCE_DELETE)
                ) {
                    Text(stringResource(R.string.delete))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}
