@file:Suppress("MagicNumber")

package dev.komix.scaffold

import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose

internal data class PoseAngles(
    val rootDrop: Float = 0f,
    val rootPitch: Float = 0f,
    val torsoLean: Float = 0f,
    val torsoTwist: Float = 0f,
    val armSwingL: Float = 0f,
    val armSwingR: Float = 0f,
    val shoulderLiftL: Float = 0f,
    val shoulderLiftR: Float = 0f,
    val elbowBendL: Float = 0f,
    val elbowBendR: Float = 0f,
    val hipSwingL: Float = 0f,
    val hipSwingR: Float = 0f,
    val kneeBendL: Float = 0f,
    val kneeBendR: Float = 0f
) {
    fun adjusted(adjustments: Map<MannequinJoint, Float>): PoseAngles {
        fun value(joint: MannequinJoint, base: Float): Float = (base + (adjustments[joint] ?: 0f))
            .coerceIn(joint.minDegrees, joint.maxDegrees)
        return copy(
            torsoLean = value(MannequinJoint.TORSO_LEAN, torsoLean),
            torsoTwist = value(MannequinJoint.TORSO_TWIST, torsoTwist),
            armSwingL = value(MannequinJoint.ARM_SWING_L, armSwingL),
            armSwingR = value(MannequinJoint.ARM_SWING_R, armSwingR),
            elbowBendL = value(MannequinJoint.ELBOW_BEND_L, elbowBendL),
            elbowBendR = value(MannequinJoint.ELBOW_BEND_R, elbowBendR),
            hipSwingL = value(MannequinJoint.HIP_SWING_L, hipSwingL),
            hipSwingR = value(MannequinJoint.HIP_SWING_R, hipSwingR),
            kneeBendL = value(MannequinJoint.KNEE_BEND_L, kneeBendL),
            kneeBendR = value(MannequinJoint.KNEE_BEND_R, kneeBendR)
        )
    }
}

/** Preset joint-angle tables. Direct joint posing arrives in 0.6. */
@Suppress("TooManyFunctions")
internal object MannequinPoses {
    fun angles(pose: MannequinPose): PoseAngles = requireNotNull(PRESETS[pose]) { "No preset for $pose" }.invoke()

    private val PRESETS: Map<MannequinPose, () -> PoseAngles> = mapOf(
        MannequinPose.STANDING to ::standing,
        MannequinPose.CONTRAPPOSTO to ::contrapposto,
        MannequinPose.WALK to ::walk,
        MannequinPose.RUN to ::run,
        MannequinPose.SIT to ::sit,
        MannequinPose.CROUCH to ::crouch,
        MannequinPose.REACH to ::reach,
        MannequinPose.PUNCH to ::punch,
        MannequinPose.KNEELING to ::kneeling,
        MannequinPose.LYING to ::lying,
        MannequinPose.LEANING to ::leaning,
        MannequinPose.KICK to ::kick,
        MannequinPose.FALLING to ::falling
    )

    private fun standing() = PoseAngles(
        shoulderLiftL = -8f,
        shoulderLiftR = 8f,
        elbowBendL = 6f,
        elbowBendR = 6f
    )

    private fun contrapposto() = PoseAngles(
        shoulderLiftL = -10f,
        shoulderLiftR = 12f,
        hipSwingL = 4f,
        hipSwingR = -6f,
        kneeBendL = 12f,
        kneeBendR = 6f,
        torsoLean = 3f,
        torsoTwist = 5f
    )

    private fun walk() = PoseAngles(
        armSwingL = -28f,
        armSwingR = 28f,
        elbowBendL = 18f,
        elbowBendR = 18f,
        hipSwingL = 24f,
        hipSwingR = -24f,
        kneeBendL = 14f,
        kneeBendR = 26f,
        torsoLean = 3f,
        torsoTwist = -6f
    )

    private fun run() = PoseAngles(
        armSwingL = -58f,
        armSwingR = 58f,
        elbowBendL = 62f,
        elbowBendR = 62f,
        hipSwingL = 42f,
        hipSwingR = -46f,
        kneeBendL = 32f,
        kneeBendR = 76f,
        torsoLean = 12f,
        torsoTwist = -10f
    )

    private fun sit() = PoseAngles(
        rootDrop = -1.6f,
        armSwingL = -20f,
        armSwingR = 20f,
        elbowBendL = 45f,
        elbowBendR = 45f,
        hipSwingL = 82f,
        hipSwingR = 82f,
        kneeBendL = 88f,
        kneeBendR = 88f,
        torsoLean = 6f
    )

    private fun crouch() = PoseAngles(
        rootDrop = -1.2f,
        armSwingL = -20f,
        armSwingR = 20f,
        elbowBendL = 35f,
        elbowBendR = 35f,
        hipSwingL = 62f,
        hipSwingR = 62f,
        kneeBendL = 112f,
        kneeBendR = 112f,
        torsoLean = 18f
    )

    private fun reach() = PoseAngles(
        armSwingL = -145f,
        armSwingR = -110f,
        elbowBendL = -8f,
        elbowBendR = 12f,
        hipSwingL = -5f,
        hipSwingR = 5f,
        torsoLean = -5f,
        torsoTwist = 8f
    )

    private fun leaning() = PoseAngles(
        torsoLean = 18f,
        torsoTwist = 8f,
        armSwingL = -30f,
        armSwingR = 20f,
        elbowBendL = 12f,
        elbowBendR = 18f,
        hipSwingL = -6f,
        hipSwingR = 6f,
        kneeBendL = 8f,
        kneeBendR = 12f
    )

    private fun kick() = PoseAngles(
        torsoLean = -8f,
        torsoTwist = -12f,
        armSwingL = -38f,
        armSwingR = 30f,
        elbowBendL = 24f,
        elbowBendR = 32f,
        hipSwingL = -95f,
        hipSwingR = 10f,
        kneeBendL = 18f,
        kneeBendR = 8f
    )

    private fun falling() = PoseAngles(
        rootPitch = 34f,
        torsoLean = -10f,
        armSwingL = -120f,
        armSwingR = -95f,
        elbowBendL = 20f,
        elbowBendR = 15f,
        hipSwingL = 25f,
        hipSwingR = 18f,
        kneeBendL = 40f,
        kneeBendR = 55f
    )

    private fun lying() = PoseAngles(
        rootPitch = 82f,
        armSwingL = -32f,
        armSwingR = 28f,
        elbowBendL = 18f,
        elbowBendR = 22f,
        hipSwingL = -10f,
        hipSwingR = 8f,
        kneeBendL = 12f,
        kneeBendR = 18f,
        torsoLean = 2f
    )

    private fun kneeling() = PoseAngles(
        rootDrop = -1.1f,
        armSwingL = -18f,
        armSwingR = 18f,
        elbowBendL = 30f,
        elbowBendR = 30f,
        hipSwingL = 48f,
        hipSwingR = 48f,
        kneeBendL = 96f,
        kneeBendR = 96f,
        torsoLean = 10f
    )

    private fun punch() = PoseAngles(
        armSwingL = -82f,
        armSwingR = 22f,
        elbowBendL = 6f,
        elbowBendR = 62f,
        hipSwingL = 18f,
        hipSwingR = -18f,
        kneeBendL = 18f,
        kneeBendR = 10f,
        torsoLean = 8f,
        torsoTwist = 26f
    )
}
