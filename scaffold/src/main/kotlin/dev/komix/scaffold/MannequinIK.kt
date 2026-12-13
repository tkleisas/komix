package dev.komix.scaffold

import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldSpec
import kotlin.math.sqrt

/**
 * Small numeric IK solver for dragged mannequin handles. It searches bounded
 * joint adjustments with coordinate descent; it does not change the skeleton
 * topology or hinge limits.
 */
object MannequinIK {
    private const val MAX_ADJUSTMENT = 180f
    private const val INITIAL_STEP = 40f
    private const val STEP_DECAY = 0.82f
    private const val MIN_STEP = 0.5f
    private const val ITERATIONS = 44

    fun solve(spec: ScaffoldSpec.Mannequin3D, handle: MannequinJoint, target: Point): Map<MannequinJoint, Float> {
        val parameters = parametersFor(handle)
        var best = spec.jointAdjustments
        var bestError = error(spec, handle, target, best)
        var step = INITIAL_STEP
        repeat(ITERATIONS) {
            parameters.forEach { joint ->
                val current = best[joint] ?: 0f
                listOf(current - step, current + step).forEach { candidate ->
                    val adjusted = best + (joint to candidate.coerceIn(-MAX_ADJUSTMENT, MAX_ADJUSTMENT))
                    val error = error(spec, handle, target, adjusted)
                    if (error < bestError) {
                        bestError = error
                        best = adjusted
                    }
                }
            }
            step *= STEP_DECAY
            if (step < MIN_STEP) return best
        }
        return best
    }

    private fun parametersFor(handle: MannequinJoint): List<MannequinJoint> = when (handle) {
        MannequinJoint.ARM_SWING_L -> listOf(MannequinJoint.ARM_SWING_L, MannequinJoint.ELBOW_BEND_L)
        MannequinJoint.ARM_SWING_R -> listOf(MannequinJoint.ARM_SWING_R, MannequinJoint.ELBOW_BEND_R)
        MannequinJoint.ELBOW_BEND_L -> listOf(MannequinJoint.ELBOW_BEND_L)
        MannequinJoint.ELBOW_BEND_R -> listOf(MannequinJoint.ELBOW_BEND_R)
        MannequinJoint.KNEE_BEND_L -> listOf(MannequinJoint.HIP_SWING_L, MannequinJoint.KNEE_BEND_L)
        MannequinJoint.KNEE_BEND_R -> listOf(MannequinJoint.HIP_SWING_R, MannequinJoint.KNEE_BEND_R)
        MannequinJoint.TORSO_LEAN -> listOf(MannequinJoint.TORSO_LEAN, MannequinJoint.TORSO_TWIST)
        else -> listOf(handle)
    }

    private fun error(
        spec: ScaffoldSpec.Mannequin3D,
        handle: MannequinJoint,
        target: Point,
        adjustments: Map<MannequinJoint, Float>
    ): Float {
        val candidate = MannequinScaffold.jointHandles(
            spec.copy(jointAdjustments = adjustments)
        ).firstOrNull { it.joint == handle } ?: return Float.MAX_VALUE
        val dx = candidate.point.x - target.x
        val dy = candidate.point.y - target.y
        return sqrt(dx * dx + dy * dy)
    }
}
