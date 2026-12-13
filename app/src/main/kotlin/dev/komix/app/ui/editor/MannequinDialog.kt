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
import dev.komix.core.model.MannequinBodyType
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose
import dev.komix.core.model.ScaffoldSpec
import kotlin.math.abs

private const val YAW_RANGE_DEGREES = 180f
private const val PITCH_RANGE_DEGREES = 60f
private const val MIN_HEIGHT_HEAD_UNITS = 6f
private const val MAX_HEIGHT_HEAD_UNITS = 9f
private const val DEFAULT_YAW_DEGREES = 25f
private const val DEFAULT_PITCH_DEGREES = -5f
private const val DEFAULT_HEIGHT_HEAD_UNITS = 8f
private const val JOINT_RANGE_DEGREES = 60f
private const val JOINT_EPSILON = 0.5f

@Composable
fun MannequinDialog(onAdd: (ScaffoldSpec.Mannequin3D) -> Unit, onDismiss: () -> Unit) {
    var pose by remember { mutableStateOf(MannequinPose.STANDING) }
    var bodyType by remember { mutableStateOf(MannequinBodyType.NEUTRAL) }
    var yaw by remember { mutableFloatStateOf(DEFAULT_YAW_DEGREES) }
    var pitch by remember { mutableFloatStateOf(DEFAULT_PITCH_DEGREES) }
    var height by remember { mutableFloatStateOf(DEFAULT_HEIGHT_HEAD_UNITS) }
    var torsoLean by remember { mutableFloatStateOf(0f) }
    var armSwingLeft by remember { mutableFloatStateOf(0f) }
    var armSwingRight by remember { mutableFloatStateOf(0f) }
    var kneeBendLeft by remember { mutableFloatStateOf(0f) }
    var kneeBendRight by remember { mutableFloatStateOf(0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mannequin_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.mannequin_pose))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MannequinPose.entries.forEach { option ->
                        FilterChip(
                            selected = pose == option,
                            onClick = { pose = option },
                            label = { Text(stringResource(option.labelRes())) }
                        )
                    }
                }
                Text(stringResource(R.string.mannequin_body))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MannequinBodyType.entries.forEach { option ->
                        FilterChip(
                            selected = bodyType == option,
                            onClick = { bodyType = option },
                            label = { Text(stringResource(option.labelRes())) }
                        )
                    }
                }
                Text(stringResource(R.string.mannequin_orbit, yaw.toInt()))
                Slider(
                    value = yaw,
                    onValueChange = { yaw = it },
                    valueRange = -YAW_RANGE_DEGREES..YAW_RANGE_DEGREES,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.mannequin_pitch, pitch.toInt()))
                Slider(
                    value = pitch,
                    onValueChange = { pitch = it },
                    valueRange = -PITCH_RANGE_DEGREES..PITCH_RANGE_DEGREES,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.mannequin_height, height))
                Slider(
                    value = height,
                    onValueChange = { height = it },
                    valueRange = MIN_HEIGHT_HEAD_UNITS..MAX_HEIGHT_HEAD_UNITS,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.mannequin_joints))
                JointSlider(
                    label = stringResource(R.string.joint_torso, torsoLean.toInt()),
                    value = torsoLean,
                    onChange = { torsoLean = it }
                )
                JointSlider(
                    label = stringResource(R.string.joint_arm_l, armSwingLeft.toInt()),
                    value = armSwingLeft,
                    onChange = { armSwingLeft = it }
                )
                JointSlider(
                    label = stringResource(R.string.joint_arm_r, armSwingRight.toInt()),
                    value = armSwingRight,
                    onChange = { armSwingRight = it }
                )
                JointSlider(
                    label = stringResource(R.string.joint_knee_l, kneeBendLeft.toInt()),
                    value = kneeBendLeft,
                    onChange = { kneeBendLeft = it }
                )
                JointSlider(
                    label = stringResource(R.string.joint_knee_r, kneeBendRight.toInt()),
                    value = kneeBendRight,
                    onChange = { kneeBendRight = it }
                )
                Text(
                    text = stringResource(R.string.mannequin_joint_hint),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.mannequin_hint),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        ScaffoldSpec.Mannequin3D(
                            pose = pose,
                            bodyType = bodyType,
                            yawDegrees = yaw,
                            pitchDegrees = pitch,
                            heightHeadUnits = height,
                            jointAdjustments = mapOf(
                                MannequinJoint.TORSO_LEAN to torsoLean,
                                MannequinJoint.ARM_SWING_L to armSwingLeft,
                                MannequinJoint.ARM_SWING_R to armSwingRight,
                                MannequinJoint.KNEE_BEND_L to kneeBendLeft,
                                MannequinJoint.KNEE_BEND_R to kneeBendRight
                            ).filterValues { abs(it) > JOINT_EPSILON }
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag(EditorTestTags.MANNEQUIN_ADD)
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun JointSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Text(label)
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = -JOINT_RANGE_DEGREES..JOINT_RANGE_DEGREES,
        modifier = Modifier.fillMaxWidth()
    )
}

private fun MannequinBodyType.labelRes(): Int = when (this) {
    MannequinBodyType.NEUTRAL -> R.string.body_neutral
    MannequinBodyType.MASCULINE -> R.string.body_masculine
    MannequinBodyType.FEMININE -> R.string.body_feminine
    MannequinBodyType.CHILD -> R.string.body_child
}

private val POSE_LABELS = mapOf(
    MannequinPose.STANDING to R.string.pose_standing,
    MannequinPose.CONTRAPPOSTO to R.string.pose_contrapposto,
    MannequinPose.WALK to R.string.pose_walk,
    MannequinPose.RUN to R.string.pose_run,
    MannequinPose.SIT to R.string.pose_sit,
    MannequinPose.CROUCH to R.string.pose_crouch,
    MannequinPose.REACH to R.string.pose_reach,
    MannequinPose.PUNCH to R.string.pose_punch,
    MannequinPose.KNEELING to R.string.pose_kneeling
)

private fun MannequinPose.labelRes(): Int = requireNotNull(POSE_LABELS[this]) { "No label for $this" }
