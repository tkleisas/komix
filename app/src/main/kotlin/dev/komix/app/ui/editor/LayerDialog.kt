package dev.komix.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.LayerKind

@Composable
fun LayerDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    val layers = editor.activePanel?.scene?.layers.orEmpty().sortedByDescending { it.z }
    var showKinds by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.layer_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box {
                    TextButton(
                        onClick = { showKinds = true },
                        modifier = Modifier.testTag(EditorTestTags.LAYER_ADD)
                    ) {
                        Text(stringResource(R.string.layer_add))
                    }
                    DropdownMenu(
                        expanded = showKinds,
                        onDismissRequest = { showKinds = false }
                    ) {
                        LayerKind.entries.forEach { kind ->
                            val label = stringResource(kind.labelRes())
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    editor.panels.addLayer(kind, label)
                                    showKinds = false
                                },
                                modifier = Modifier.testTag(EditorTestTags.layerKind(kind.name))
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("", modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.layer_visible), style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = stringResource(R.string.layer_locked),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                layers.forEach { layer ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = layer.name,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 4.dp)
                        )
                        IconButton(
                            onClick = { editor.panels.moveLayer(layer.id, 1) },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag(EditorTestTags.layerUp(layer.id.value))
                        ) {
                            Icon(
                                Icons.Outlined.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.layer_move_up)
                            )
                        }
                        IconButton(
                            onClick = { editor.panels.moveLayer(layer.id, -1) },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag(EditorTestTags.layerDown(layer.id.value))
                        ) {
                            Icon(
                                Icons.Outlined.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.layer_move_down)
                            )
                        }
                        val visibleDescription = stringResource(R.string.layer_visible_for, layer.name)
                        val lockedDescription = stringResource(R.string.layer_locked_for, layer.name)
                        Switch(
                            checked = layer.visible,
                            onCheckedChange = { editor.panels.setLayerVisible(layer.id, it) },
                            modifier = Modifier
                                .semantics { contentDescription = visibleDescription }
                                .testTag(EditorTestTags.layerVisible(layer.id.value))
                        )
                        Switch(
                            checked = layer.locked,
                            onCheckedChange = { editor.panels.setLayerLocked(layer.id, it) },
                            modifier = Modifier
                                .semantics { contentDescription = lockedDescription }
                                .testTag(EditorTestTags.layerLocked(layer.id.value))
                        )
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

private fun LayerKind.labelRes(): Int = when (this) {
    LayerKind.GUIDES -> R.string.layer_kind_guides
    LayerKind.SKETCH -> R.string.layer_kind_sketch
    LayerKind.COLOUR -> R.string.layer_kind_colour
    LayerKind.TONE -> R.string.layer_kind_tone
    LayerKind.INK -> R.string.layer_kind_ink
    LayerKind.LETTERING -> R.string.layer_kind_lettering
}
