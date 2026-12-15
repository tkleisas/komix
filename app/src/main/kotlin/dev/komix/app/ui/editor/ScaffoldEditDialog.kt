package dev.komix.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldTransform
import kotlin.math.roundToInt

private const val MIN_SCAFFOLD_SCALE = 0.25f
private const val MAX_SCAFFOLD_SCALE = 4f
private const val SCAFFOLD_ROTATION_LIMIT = 180f
private const val MODEL_ORBIT_LIMIT = 180f
private const val MODEL_PITCH_LIMIT = 60f
private const val MIN_PREVIEW_RELATIVE_SCALE = 0.05f

@Composable
fun ScaffoldEditDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    val block = editor.selectedScaffoldItem() ?: return
    var scale by remember(block.id) { mutableFloatStateOf(block.transform.scale) }
    var rotation by remember(block.id) { mutableFloatStateOf(block.transform.rotationDegrees) }
    var flipX by remember(block.id) { mutableStateOf(block.transform.flipX) }
    var flipY by remember(block.id) { mutableStateOf(block.transform.flipY) }
    var locked by remember(block.id) { mutableStateOf(block.locked) }
    val initialOrbit = when (val spec = block.spec) {
        is ScaffoldSpec.LoomisHead3D -> spec.yawDegrees
        is ScaffoldSpec.Hand3D -> spec.yawDegrees
        is ScaffoldSpec.Foot3D -> spec.yawDegrees
        else -> 0f
    }
    val initialPitch = when (val spec = block.spec) {
        is ScaffoldSpec.LoomisHead3D -> spec.pitchDegrees
        is ScaffoldSpec.Hand3D -> spec.pitchDegrees
        is ScaffoldSpec.Foot3D -> spec.pitchDegrees
        else -> 0f
    }
    var modelOrbit by remember(block.id) { mutableFloatStateOf(initialOrbit) }
    var modelPitch by remember(block.id) { mutableFloatStateOf(initialPitch) }
    val is3DModel = block.spec is ScaffoldSpec.LoomisHead3D ||
        block.spec is ScaffoldSpec.Hand3D ||
        block.spec is ScaffoldSpec.Foot3D
    val lockDescription = stringResource(R.string.scaffold_lock)
    val previewSpec = when (val spec = block.spec) {
        is ScaffoldSpec.LoomisHead3D -> spec.copy(
            yawDegrees = modelOrbit,
            pitchDegrees = modelPitch
        )

        is ScaffoldSpec.Hand3D -> spec.copy(
            yawDegrees = modelOrbit,
            pitchDegrees = modelPitch
        )

        is ScaffoldSpec.Foot3D -> spec.copy(
            yawDegrees = modelOrbit,
            pitchDegrees = modelPitch
        )

        else -> spec
    }
    val previewScale = (scale / block.transform.scale).coerceAtLeast(MIN_PREVIEW_RELATIVE_SCALE)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scaffold_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ScaffoldPreview(
                    spec = previewSpec,
                    scale = previewScale,
                    rotationDegrees = rotation,
                    flipX = flipX,
                    flipY = flipY,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(stringResource(R.string.scaffold_scale, scale))
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = MIN_SCAFFOLD_SCALE..MAX_SCAFFOLD_SCALE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(EditorTestTags.SCAFFOLD_SCALE)
                    )
                    if (is3DModel) {
                        Text(stringResource(R.string.mannequin_orbit, modelOrbit.roundToInt()))
                        Slider(
                            value = modelOrbit,
                            onValueChange = { modelOrbit = it },
                            valueRange = -MODEL_ORBIT_LIMIT..MODEL_ORBIT_LIMIT,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(EditorTestTags.SCAFFOLD_ORBIT)
                        )
                        Text(stringResource(R.string.mannequin_pitch, modelPitch.roundToInt()))
                        Slider(
                            value = modelPitch,
                            onValueChange = { modelPitch = it },
                            valueRange = -MODEL_PITCH_LIMIT..MODEL_PITCH_LIMIT,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(EditorTestTags.SCAFFOLD_PITCH)
                        )
                    }
                    Text(stringResource(R.string.scaffold_rotation, rotation.roundToInt()))
                    Slider(
                        value = rotation,
                        onValueChange = { rotation = it },
                        valueRange = -SCAFFOLD_ROTATION_LIMIT..SCAFFOLD_ROTATION_LIMIT,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(EditorTestTags.SCAFFOLD_ROTATION)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = flipX,
                            onClick = { flipX = !flipX },
                            label = { Text(stringResource(R.string.scaffold_flip_x)) },
                            modifier = Modifier.testTag(EditorTestTags.SCAFFOLD_FLIP_X)
                        )
                        FilterChip(
                            selected = flipY,
                            onClick = { flipY = !flipY },
                            label = { Text(stringResource(R.string.scaffold_flip_y)) },
                            modifier = Modifier.testTag(EditorTestTags.SCAFFOLD_FLIP_Y)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.scaffold_lock),
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = locked,
                            onCheckedChange = { locked = it },
                            modifier = Modifier
                                .semantics { contentDescription = lockDescription }
                                .testTag(EditorTestTags.SCAFFOLD_LOCK)
                        )
                    }
                    Text(
                        text = stringResource(R.string.mannequin_hint),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val updatedSpec = when (val spec = block.spec) {
                        is ScaffoldSpec.LoomisHead3D -> spec.copy(
                            yawDegrees = modelOrbit,
                            pitchDegrees = modelPitch
                        )

                        is ScaffoldSpec.Hand3D -> spec.copy(
                            yawDegrees = modelOrbit,
                            pitchDegrees = modelPitch
                        )

                        is ScaffoldSpec.Foot3D -> spec.copy(
                            yawDegrees = modelOrbit,
                            pitchDegrees = modelPitch
                        )

                        else -> spec
                    }
                    editor.updateSelectedScaffold(
                        transform = ScaffoldTransform(
                            xPt = block.transform.xPt,
                            yPt = block.transform.yPt,
                            scale = scale,
                            rotationDegrees = rotation,
                            flipX = flipX,
                            flipY = flipY
                        ),
                        locked = locked,
                        spec = updatedSpec
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag(EditorTestTags.SCAFFOLD_APPLY)
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        editor.deleteSelectedScaffold()
                        onDismiss()
                    },
                    modifier = Modifier.testTag(EditorTestTags.SCAFFOLD_DELETE)
                ) {
                    Text(stringResource(R.string.scaffold_delete))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}
