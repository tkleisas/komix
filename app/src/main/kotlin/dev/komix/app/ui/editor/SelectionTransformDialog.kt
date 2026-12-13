package dev.komix.app.ui.editor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import kotlin.math.roundToInt

private const val ROTATION_LIMIT_DEGREES = 180f
private const val QUICK_ROTATION_STEP_DEGREES = 90f

@Composable
fun SelectionTransformDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    var angle by remember { mutableFloatStateOf(0f) }
    val panel = editor.activePanel
    val targets = editor.page.panels
        .sortedBy { it.readingOrder }
        .mapIndexed { index, target -> (index + 1) to target }
        .filter { (_, target) -> target.id != panel?.id }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.selection_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.selection_count, editor.selectedStrokeIds.size))
                Text(stringResource(R.string.selection_rotation, angle.roundToInt()))
                Slider(
                    value = angle,
                    onValueChange = { angle = it },
                    valueRange = -ROTATION_LIMIT_DEGREES..ROTATION_LIMIT_DEGREES,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(EditorTestTags.SELECTION_ROTATE)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = {
                            angle = (angle - QUICK_ROTATION_STEP_DEGREES)
                                .coerceAtLeast(-ROTATION_LIMIT_DEGREES)
                        },
                        modifier = Modifier.testTag(EditorTestTags.SELECTION_ROTATE_LEFT)
                    ) {
                        Text(stringResource(R.string.selection_rotate_left))
                    }
                    TextButton(
                        onClick = {
                            angle = (angle + QUICK_ROTATION_STEP_DEGREES)
                                .coerceAtMost(ROTATION_LIMIT_DEGREES)
                        },
                        modifier = Modifier.testTag(EditorTestTags.SELECTION_ROTATE_RIGHT)
                    ) {
                        Text(stringResource(R.string.selection_rotate_right))
                    }
                }
                if (targets.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.selection_move_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = stringResource(R.string.selection_move_hint),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        targets.forEach { (number, target) ->
                            TextButton(
                                onClick = {
                                    editor.moveSelectionToPanel(target.id)
                                    onDismiss()
                                },
                                modifier = Modifier.testTag(
                                    EditorTestTags.selectionMoveTo(target.id.value)
                                )
                            ) {
                                Text(stringResource(R.string.panel_label, number))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    editor.rotateSelection(angle)
                    onDismiss()
                },
                modifier = Modifier.testTag(EditorTestTags.SELECTION_ROTATE_APPLY)
            ) {
                Text(stringResource(R.string.selection_rotate_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
