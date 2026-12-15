package dev.komix.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.core.model.LimbSide
import kotlin.math.abs

internal const val ORBIT_YAW_LIMIT = 180f
internal const val ORBIT_PITCH_LIMIT = 60f
private const val FRONT_YAW = 0f
private const val FRONT_PITCH = 0f
private const val THREE_QUARTER_YAW = 35f
private const val THREE_QUARTER_PITCH = -5f
private const val PROFILE_YAW = 90f
private const val PROFILE_PITCH = 0f
private const val PRESET_TOLERANCE = 1f

@Composable
internal fun ViewPresetChips(yaw: Float, pitch: Float, onYaw: (Float) -> Unit, onPitch: (Float) -> Unit) {
    Text(
        text = stringResource(R.string.view_presets),
        style = MaterialTheme.typography.labelLarge
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        ViewPresetChip(
            labelRes = R.string.view_front,
            selected = matches(yaw, pitch, FRONT_YAW, FRONT_PITCH),
            tag = EditorTestTags.VIEW_PRESET_FRONT,
            onClick = {
                onYaw(FRONT_YAW)
                onPitch(FRONT_PITCH)
            }
        )
        ViewPresetChip(
            labelRes = R.string.view_three_quarter,
            selected = matches(yaw, pitch, THREE_QUARTER_YAW, THREE_QUARTER_PITCH),
            tag = EditorTestTags.VIEW_PRESET_THREE_QUARTER,
            onClick = {
                onYaw(THREE_QUARTER_YAW)
                onPitch(THREE_QUARTER_PITCH)
            }
        )
        ViewPresetChip(
            labelRes = R.string.view_profile,
            selected = matches(yaw, pitch, PROFILE_YAW, PROFILE_PITCH),
            tag = EditorTestTags.VIEW_PRESET_PROFILE,
            onClick = {
                onYaw(PROFILE_YAW)
                onPitch(PROFILE_PITCH)
            }
        )
    }
}

@Composable
private fun ViewPresetChip(labelRes: Int, selected: Boolean, tag: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(labelRes)) },
        modifier = Modifier.testTag(tag)
    )
}

@Composable
internal fun LimbSideChips(side: LimbSide, onSideChange: (LimbSide) -> Unit, tagPrefix: String) {
    Text(
        text = stringResource(R.string.limb_side),
        style = MaterialTheme.typography.labelLarge
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        FilterChip(
            selected = side == LimbSide.LEFT,
            onClick = { onSideChange(LimbSide.LEFT) },
            label = { Text(stringResource(R.string.side_left)) },
            modifier = Modifier.testTag(EditorTestTags.limbSide(tagPrefix, LimbSide.LEFT.name))
        )
        FilterChip(
            selected = side == LimbSide.RIGHT,
            onClick = { onSideChange(LimbSide.RIGHT) },
            label = { Text(stringResource(R.string.side_right)) },
            modifier = Modifier.testTag(EditorTestTags.limbSide(tagPrefix, LimbSide.RIGHT.name))
        )
    }
}

@Composable
internal fun OrbitControls(yaw: Float, pitch: Float, onYaw: (Float) -> Unit, onPitch: (Float) -> Unit) {
    ViewPresetChips(yaw = yaw, pitch = pitch, onYaw = onYaw, onPitch = onPitch)
    Text(stringResource(R.string.mannequin_orbit, yaw.toInt()))
    Slider(
        value = yaw,
        onValueChange = onYaw,
        valueRange = -ORBIT_YAW_LIMIT..ORBIT_YAW_LIMIT,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(EditorTestTags.MODEL_ORBIT)
    )
    Text(stringResource(R.string.mannequin_pitch, pitch.toInt()))
    Slider(
        value = pitch,
        onValueChange = onPitch,
        valueRange = -ORBIT_PITCH_LIMIT..ORBIT_PITCH_LIMIT,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(EditorTestTags.MODEL_PITCH)
    )
}

private fun matches(yaw: Float, pitch: Float, targetYaw: Float, targetPitch: Float): Boolean =
    abs(yaw - targetYaw) < PRESET_TOLERANCE && abs(pitch - targetPitch) < PRESET_TOLERANCE
