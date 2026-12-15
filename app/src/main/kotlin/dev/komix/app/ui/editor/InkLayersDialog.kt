package dev.komix.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.LayerKind
import kotlin.math.roundToInt

private const val MIN_INK_SIZE_PT = 0.5f
private const val MAX_INK_SIZE_PT = 24f
private const val MAX_INK_PREVIEW_DP = 24f
private const val PERCENT_SCALE = 100

@Composable
fun InkLayersDialog(editor: EditorStateHolder, onTransformSelection: () -> Unit, onDismiss: () -> Unit) {
    val layers = editor.activePanel?.scene?.layers.orEmpty().sortedByDescending { it.z }
    var showKinds by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ink_layers)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InkControls(editor)
                if (editor.selectedStrokeIds.isNotEmpty()) {
                    HorizontalDivider()
                    SelectedInkActions(
                        editor = editor,
                        onTransformSelection = onTransformSelection
                    )
                }
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.layer_title),
                    style = MaterialTheme.typography.titleSmall
                )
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
                layers.forEachIndexed { index, layer ->
                    LayerRow(
                        editor = editor,
                        layer = layer,
                        canMoveUp = index > 0,
                        canMoveDown = index < layers.lastIndex
                    )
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

@Composable
private fun InkControls(editor: EditorStateHolder) {
    Text(
        text = stringResource(R.string.ink_title),
        style = MaterialTheme.typography.titleSmall
    )
    EditorColorSwatches(
        selected = editor.inkColorArgb,
        descriptionRes = R.string.ink_swatch,
        tagPrefix = EditorTestTags.INK_SWATCH,
        recentColors = editor.recentColors,
        onSelected = editor::setInkColor
    )
    Text(stringResource(R.string.ink_brush_size, editor.inkSizePt))
    Slider(
        value = editor.inkSizePt,
        onValueChange = editor::setInkSize,
        valueRange = MIN_INK_SIZE_PT..MAX_INK_SIZE_PT,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(EditorTestTags.INK_BRUSH_SIZE)
    )
    val previewDescription = stringResource(R.string.ink_preview)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(MAX_INK_PREVIEW_DP.dp)
            .semantics { contentDescription = previewDescription },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(editor.inkSizePt.coerceIn(1f, MAX_INK_PREVIEW_DP).dp)
                .clip(CircleShape)
                .background(Color(editor.inkColorArgb))
        )
    }
}

@Composable
private fun SelectedInkActions(editor: EditorStateHolder, onTransformSelection: () -> Unit) {
    Text(
        text = stringResource(R.string.selection_count, editor.selectedStrokeIds.size),
        style = MaterialTheme.typography.titleSmall
    )
    FlowRow {
        TextButton(
            onClick = editor.lasso::deleteSelection,
            modifier = Modifier.testTag(EditorTestTags.INK_DELETE_SELECTION)
        ) {
            Text(stringResource(R.string.delete_selection))
        }
        TextButton(
            onClick = onTransformSelection,
            modifier = Modifier.testTag(EditorTestTags.INK_TRANSFORM_SELECTION)
        ) {
            Text(stringResource(R.string.selection_transform))
        }
        TextButton(
            onClick = editor::clearSelection,
            modifier = Modifier.testTag(EditorTestTags.INK_CLEAR_SELECTION)
        ) {
            Text(stringResource(R.string.clear_selection))
        }
    }
}

@Composable
private fun LayerRow(
    editor: EditorStateHolder,
    layer: dev.komix.core.model.SceneLayer,
    canMoveUp: Boolean,
    canMoveDown: Boolean
) {
    var opacity by remember(layer.id, layer.opacity) { mutableFloatStateOf(layer.opacity) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp)
            ) {
                Text(text = layer.name)
                Text(
                    text = stringResource(layer.kind.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { editor.panels.moveLayer(layer.id, 1) },
                enabled = canMoveUp,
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
                enabled = canMoveDown,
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
        Text(
            text = stringResource(R.string.layer_opacity, (opacity * PERCENT_SCALE).roundToInt()),
            style = MaterialTheme.typography.labelSmall
        )
        Slider(
            value = opacity,
            onValueChange = { opacity = it },
            onValueChangeFinished = { editor.panels.setLayerOpacity(layer.id, opacity) },
            valueRange = 0f..1f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(EditorTestTags.layerOpacity(layer.id.value))
        )
    }
}

private fun LayerKind.labelRes(): Int = when (this) {
    LayerKind.GUIDES -> R.string.layer_kind_guides
    LayerKind.SKETCH -> R.string.layer_kind_sketch
    LayerKind.COLOUR -> R.string.layer_kind_colour
    LayerKind.TONE -> R.string.layer_kind_tone
    LayerKind.INK -> R.string.layer_kind_ink
    LayerKind.LETTERING -> R.string.layer_kind_lettering
}
