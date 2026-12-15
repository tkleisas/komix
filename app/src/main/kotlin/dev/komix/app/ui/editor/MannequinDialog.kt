package dev.komix.app.ui.editor

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.OutlinedTextField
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
import dev.komix.core.model.CustomPose
import dev.komix.core.model.MannequinBodyType
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose
import dev.komix.core.model.PlanarHeadView
import dev.komix.core.model.ScaffoldSpec
import kotlin.math.abs

private const val YAW_RANGE_DEGREES = 180f
private const val PITCH_RANGE_DEGREES = 60f
private const val MIN_HEIGHT_HEAD_UNITS = 4f
private const val MAX_HEIGHT_HEAD_UNITS = 10f
private const val DEFAULT_YAW_DEGREES = 25f
private const val DEFAULT_PITCH_DEGREES = -5f
private const val DEFAULT_HEIGHT_HEAD_UNITS = 8f
private const val JOINT_RANGE_DEGREES = 60f
private const val JOINT_EPSILON = 0.5f

private val UI_JOINTS = setOf(
    MannequinJoint.TORSO_LEAN,
    MannequinJoint.ARM_SWING_L,
    MannequinJoint.ARM_SWING_R,
    MannequinJoint.KNEE_BEND_L,
    MannequinJoint.KNEE_BEND_R
)

private enum class FigureMode {
    MANNEQUIN,
    LOOMIS,
    PLANAR,
    BODY,
    HAND,
    FOOT
}

data class MannequinDialogActions(
    val onAdd: (ScaffoldSpec) -> Unit,
    val onSavePose: (String, ScaffoldSpec.Mannequin3D) -> Unit,
    val onRenamePose: (String, String) -> Unit,
    val onDeletePose: (String) -> Unit
)

@Suppress("LongMethod")
@Composable
fun MannequinDialog(customPoses: List<CustomPose>, actions: MannequinDialogActions, onDismiss: () -> Unit) {
    var mode by remember { mutableStateOf(FigureMode.MANNEQUIN) }
    var planarView by remember { mutableStateOf(PlanarHeadView.FRONT) }
    var showPlanes by remember { mutableStateOf(true) }
    var bodyHeadUnits by remember {
        mutableStateOf(ScaffoldSpec.BodyProportions.DEFAULT_HEAD_UNITS)
    }
    val bodyUnitMin = ScaffoldSpec.BodyProportions.MIN_HEAD_UNITS.toFloat()
    val bodyUnitMax = ScaffoldSpec.BodyProportions.MAX_HEAD_UNITS.toFloat()
    val bodyUnitSteps = bodyUnitMax.toInt() - bodyUnitMin.toInt() - 1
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
    var extraAdjustments by remember { mutableStateOf<Map<MannequinJoint, Float>>(emptyMap()) }
    var showAnatomy by remember { mutableStateOf(false) }
    var showPerspective by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var selectedCustomId by remember { mutableStateOf<String?>(null) }

    fun currentAdjustments(): Map<MannequinJoint, Float> = buildMap {
        put(MannequinJoint.TORSO_LEAN, torsoLean)
        put(MannequinJoint.ARM_SWING_L, armSwingLeft)
        put(MannequinJoint.ARM_SWING_R, armSwingRight)
        put(MannequinJoint.KNEE_BEND_L, kneeBendLeft)
        put(MannequinJoint.KNEE_BEND_R, kneeBendRight)
        putAll(extraAdjustments)
    }.filterValues { abs(it) > JOINT_EPSILON }

    fun currentSpec(): ScaffoldSpec.Mannequin3D = ScaffoldSpec.Mannequin3D(
        pose = pose,
        bodyType = bodyType,
        yawDegrees = yaw,
        pitchDegrees = pitch,
        heightHeadUnits = height,
        jointAdjustments = currentAdjustments(),
        showAnatomy = showAnatomy,
        showPerspectiveGrid = showPerspective
    )

    fun previewSpec(): ScaffoldSpec = when (mode) {
        FigureMode.MANNEQUIN -> currentSpec()
        FigureMode.LOOMIS -> ScaffoldSpec.LoomisHead3D(yaw, pitch)
        FigureMode.PLANAR -> ScaffoldSpec.PlanarHead(planarView, showPlanes)
        FigureMode.BODY -> ScaffoldSpec.BodyProportions(bodyHeadUnits)
        FigureMode.HAND -> ScaffoldSpec.Hand3D(yaw, pitch)
        FigureMode.FOOT -> ScaffoldSpec.Foot3D(yaw, pitch)
    }

    fun applyCustom(custom: CustomPose) {
        selectedCustomId = custom.id
        customName = custom.name
        pose = custom.pose
        bodyType = custom.bodyType
        height = custom.heightHeadUnits
        torsoLean = custom.jointAdjustments[MannequinJoint.TORSO_LEAN] ?: 0f
        armSwingLeft = custom.jointAdjustments[MannequinJoint.ARM_SWING_L] ?: 0f
        armSwingRight = custom.jointAdjustments[MannequinJoint.ARM_SWING_R] ?: 0f
        kneeBendLeft = custom.jointAdjustments[MannequinJoint.KNEE_BEND_L] ?: 0f
        kneeBendRight = custom.jointAdjustments[MannequinJoint.KNEE_BEND_R] ?: 0f
        extraAdjustments = custom.jointAdjustments.filterKeys { it !in UI_JOINTS }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mannequin_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ScaffoldPreview(
                    spec = previewSpec(),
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = mode == FigureMode.MANNEQUIN,
                            onClick = { mode = FigureMode.MANNEQUIN },
                            label = { Text(stringResource(R.string.mannequin_mode)) },
                            modifier = Modifier.testTag(EditorTestTags.MANNEQUIN_MODE)
                        )
                        FilterChip(
                            selected = mode == FigureMode.LOOMIS,
                            onClick = { mode = FigureMode.LOOMIS },
                            label = { Text(stringResource(R.string.loomis_head)) },
                            modifier = Modifier.testTag(EditorTestTags.LOOMIS_MODE)
                        )
                        FilterChip(
                            selected = mode == FigureMode.PLANAR,
                            onClick = { mode = FigureMode.PLANAR },
                            label = { Text(stringResource(R.string.planar_head)) },
                            modifier = Modifier.testTag(EditorTestTags.PLANAR_MODE)
                        )
                        FilterChip(
                            selected = mode == FigureMode.BODY,
                            onClick = { mode = FigureMode.BODY },
                            label = { Text(stringResource(R.string.body_proportions)) },
                            modifier = Modifier.testTag(EditorTestTags.BODY_MODE)
                        )
                        FilterChip(
                            selected = mode == FigureMode.HAND,
                            onClick = { mode = FigureMode.HAND },
                            label = { Text(stringResource(R.string.hand_construction)) },
                            modifier = Modifier.testTag(EditorTestTags.HAND_MODE)
                        )
                        FilterChip(
                            selected = mode == FigureMode.FOOT,
                            onClick = { mode = FigureMode.FOOT },
                            label = { Text(stringResource(R.string.foot_construction)) },
                            modifier = Modifier.testTag(EditorTestTags.FOOT_MODE)
                        )
                    }
                    when (mode) {
                        FigureMode.LOOMIS -> {
                            OrbitControls(yaw, pitch, onYaw = { yaw = it }, onPitch = { pitch = it })
                        }

                        FigureMode.PLANAR -> {
                            Text(stringResource(R.string.planar_view))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlanarHeadView.entries.forEach { view ->
                                    FilterChip(
                                        selected = planarView == view,
                                        onClick = { planarView = view },
                                        label = { Text(stringResource(view.labelRes())) }
                                    )
                                }
                            }
                            FilterChip(
                                selected = showPlanes,
                                onClick = { showPlanes = !showPlanes },
                                label = { Text(stringResource(R.string.planar_show_planes)) }
                            )
                            Text(
                                text = stringResource(R.string.planar_hint),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        FigureMode.BODY -> {
                            Text(stringResource(R.string.body_head_units, bodyHeadUnits))
                            Slider(
                                value = bodyHeadUnits.toFloat(),
                                onValueChange = { bodyHeadUnits = it.toInt() },
                                valueRange = bodyUnitMin..bodyUnitMax,
                                steps = bodyUnitSteps,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(EditorTestTags.BODY_HEAD_UNITS)
                            )
                        }

                        FigureMode.HAND -> {
                            OrbitControls(yaw, pitch, onYaw = { yaw = it }, onPitch = { pitch = it })
                        }

                        FigureMode.FOOT -> {
                            OrbitControls(yaw, pitch, onYaw = { yaw = it }, onPitch = { pitch = it })
                        }

                        FigureMode.MANNEQUIN -> {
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
                            FilterChip(
                                selected = showAnatomy,
                                onClick = { showAnatomy = !showAnatomy },
                                label = { Text(stringResource(R.string.mannequin_anatomy)) }
                            )
                            FilterChip(
                                selected = showPerspective,
                                onClick = { showPerspective = !showPerspective },
                                label = { Text(stringResource(R.string.mannequin_perspective)) }
                            )
                            Text(stringResource(R.string.custom_poses))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                customPoses.forEach { custom ->
                                    FilterChip(
                                        selected = selectedCustomId == custom.id,
                                        onClick = { applyCustom(custom) },
                                        label = { Text(custom.name) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = customName,
                                onValueChange = { customName = it },
                                label = { Text(stringResource(R.string.custom_pose_name)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(EditorTestTags.CUSTOM_POSE_NAME)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        actions.onSavePose(customName, currentSpec())
                                        customName = ""
                                        selectedCustomId = null
                                    },
                                    enabled = customName.isNotBlank(),
                                    modifier = Modifier.testTag(EditorTestTags.CUSTOM_POSE_SAVE)
                                ) {
                                    Text(stringResource(R.string.save_pose))
                                }
                                TextButton(
                                    onClick = {
                                        selectedCustomId?.let { id ->
                                            actions.onRenamePose(id, customName)
                                        }
                                    },
                                    enabled = selectedCustomId != null && customName.isNotBlank()
                                ) {
                                    Text(stringResource(R.string.rename_pose))
                                }
                                TextButton(
                                    onClick = {
                                        selectedCustomId?.let { id ->
                                            actions.onDeletePose(id)
                                            selectedCustomId = null
                                            customName = ""
                                        }
                                    },
                                    enabled = selectedCustomId != null,
                                    modifier = Modifier.testTag(EditorTestTags.CUSTOM_POSE_DELETE)
                                ) {
                                    Text(stringResource(R.string.delete_pose))
                                }
                            }
                            Text(
                                text = stringResource(R.string.mannequin_hint),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val spec = when (mode) {
                        FigureMode.MANNEQUIN -> currentSpec()
                        FigureMode.LOOMIS -> ScaffoldSpec.LoomisHead3D(yaw, pitch)
                        FigureMode.PLANAR -> ScaffoldSpec.PlanarHead(planarView, showPlanes)
                        FigureMode.BODY -> ScaffoldSpec.BodyProportions(bodyHeadUnits)
                        FigureMode.HAND -> ScaffoldSpec.Hand3D(yaw, pitch)
                        FigureMode.FOOT -> ScaffoldSpec.Foot3D(yaw, pitch)
                    }
                    actions.onAdd(spec)
                    onDismiss()
                },
                modifier = Modifier.testTag(mode.addTag())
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
private fun OrbitControls(yaw: Float, pitch: Float, onYaw: (Float) -> Unit, onPitch: (Float) -> Unit) {
    Text(stringResource(R.string.mannequin_orbit, yaw.toInt()))
    Slider(
        value = yaw,
        onValueChange = onYaw,
        valueRange = -YAW_RANGE_DEGREES..YAW_RANGE_DEGREES,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(EditorTestTags.MODEL_ORBIT)
    )
    Text(stringResource(R.string.mannequin_pitch, pitch.toInt()))
    Slider(
        value = pitch,
        onValueChange = onPitch,
        valueRange = -PITCH_RANGE_DEGREES..PITCH_RANGE_DEGREES,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(EditorTestTags.MODEL_PITCH)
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

private fun FigureMode.addTag(): String = when (this) {
    FigureMode.MANNEQUIN -> EditorTestTags.MANNEQUIN_ADD
    FigureMode.LOOMIS -> EditorTestTags.LOOMIS_ADD
    FigureMode.PLANAR -> EditorTestTags.PLANAR_ADD
    FigureMode.BODY -> EditorTestTags.BODY_ADD
    FigureMode.HAND -> EditorTestTags.HAND_ADD
    FigureMode.FOOT -> EditorTestTags.FOOT_ADD
}

private fun PlanarHeadView.labelRes(): Int = when (this) {
    PlanarHeadView.FRONT -> R.string.planar_front
    PlanarHeadView.THREE_QUARTER -> R.string.planar_three_quarter
    PlanarHeadView.PROFILE -> R.string.planar_profile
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
    MannequinPose.KNEELING to R.string.pose_kneeling,
    MannequinPose.LYING to R.string.pose_lying,
    MannequinPose.LEANING to R.string.pose_leaning,
    MannequinPose.KICK to R.string.pose_kick,
    MannequinPose.FALLING to R.string.pose_falling
)

private fun MannequinPose.labelRes(): Int = requireNotNull(POSE_LABELS[this]) { "No label for $this" }
