@file:Suppress("MagicNumber")

package dev.komix.scaffold

import dev.komix.core.model.MannequinBodyType
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose
import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldSpec
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A preset-driven primitive mannequin. Joints are evaluated in 3D, projected
 * through an orbit camera, and emitted as a 2D construction display list.
 */
data class MannequinJointHandle(val joint: MannequinJoint, val point: Point)

object MannequinScaffold {
    fun jointHandles(spec: ScaffoldSpec.Mannequin3D): List<MannequinJointHandle> {
        val proportions = proportions(spec.bodyType, spec.heightHeadUnits)
        val pose = MannequinPoses.angles(spec.pose).adjusted(spec.jointAdjustments)
        val camera = Camera(
            yawDegrees = spec.yawDegrees,
            pitchDegrees = spec.pitchDegrees,
            rollDegrees = spec.rollDegrees
        )
        val skeleton = skeleton(pose, proportions)
        fun handle(joint: MannequinJoint, world: Vec3): MannequinJointHandle? =
            camera.project(world)?.let { MannequinJointHandle(joint, it.point) }
        return listOfNotNull(
            handle(MannequinJoint.TORSO_LEAN, skeleton.chest),
            handle(MannequinJoint.ARM_SWING_L, skeleton.wristL),
            handle(MannequinJoint.ARM_SWING_R, skeleton.wristR),
            handle(MannequinJoint.ELBOW_BEND_L, skeleton.elbowL),
            handle(MannequinJoint.ELBOW_BEND_R, skeleton.elbowR),
            handle(MannequinJoint.KNEE_BEND_L, skeleton.kneeL),
            handle(MannequinJoint.KNEE_BEND_R, skeleton.kneeR)
        )
    }

    fun build(spec: ScaffoldSpec.Mannequin3D): ScaffoldDisplayList {
        val proportions = proportions(spec.bodyType, spec.heightHeadUnits)
        val pose = MannequinPoses.angles(spec.pose).adjusted(spec.jointAdjustments)
        val camera = Camera(
            yawDegrees = spec.yawDegrees,
            pitchDegrees = spec.pitchDegrees,
            rollDegrees = spec.rollDegrees
        )
        val skeleton = skeleton(pose, proportions)
        val drawing = Drawing(camera)
        skeleton.draw(drawing, spec)
        return ScaffoldDisplayList(drawing.primitives())
    }

    private fun proportions(bodyType: MannequinBodyType, heightHeadUnits: Float): Proportions {
        val type = when (bodyType) {
            MannequinBodyType.NEUTRAL -> Proportions()

            MannequinBodyType.MASCULINE -> Proportions(
                shoulderWidth = 1.05f,
                hipWidth = 0.85f,
                limbThickness = 1.1f,
                chestWidth = 1.08f
            )

            MannequinBodyType.FEMININE -> Proportions(
                shoulderWidth = 0.86f,
                hipWidth = 1.02f,
                limbThickness = 0.9f,
                chestWidth = 0.92f
            )

            MannequinBodyType.CHILD -> Proportions(
                shoulderWidth = 0.8f,
                hipWidth = 0.8f,
                limbThickness = 0.92f,
                headSize = 1.12f
            )
        }
        return type.copy(heightHeadUnits = heightHeadUnits)
    }

    private fun skeleton(pose: PoseAngles, proportions: Proportions): Skeleton {
        val height = proportions.heightHeadUnits / 8f
        val pelvis = Vec3(0f, 4.2f + pose.rootDrop, 0f)
        val chestOffset = Vec3(0f, 1.35f, 0f)
            .rotateX(pose.torsoLean)
            .rotateY(pose.torsoTwist)
        val chest = pelvis + chestOffset
        val neck = chest + Vec3(0f, 0.55f, 0f).rotateX(pose.torsoLean)
        val head = neck + Vec3(0f, 0.58f, 0f).rotateX(pose.torsoLean)
        val shoulderHalf = 0.8f * proportions.shoulderWidth
        val hipHalf = 0.42f * proportions.hipWidth

        fun jointAt(origin: Vec3, offset: Vec3): Vec3 = origin + offset.rotateY(pose.torsoTwist)
        val shoulderL = jointAt(chest, Vec3(-shoulderHalf, 0.1f, 0f))
        val shoulderR = jointAt(chest, Vec3(shoulderHalf, 0.1f, 0f))
        val hipL = pelvis + Vec3(-hipHalf, -0.1f, 0f)
        val hipR = pelvis + Vec3(hipHalf, -0.1f, 0f)

        fun arm(shoulder: Vec3, swing: Float, lift: Float, elbow: Float): Triple<Vec3, Vec3, Vec3> {
            val upper = Vec3(0f, -1.15f, 0f).rotateX(swing).rotateZ(lift)
            val elbowPoint = shoulder + upper
            val forearm = Vec3(0f, -1.08f, 0f).rotateX(swing + elbow)
            val wrist = elbowPoint + forearm
            return Triple(shoulder, elbowPoint, wrist)
        }

        fun leg(hip: Vec3, swing: Float, knee: Float, lift: Float): Triple<Vec3, Vec3, Vec3> {
            val thigh = Vec3(0f, -1.55f, 0f).rotateX(swing).rotateZ(lift)
            val kneePoint = hip + thigh
            val shin = Vec3(0f, -1.45f, 0f).rotateX(swing + knee)
            val ankle = kneePoint + shin
            return Triple(hip, kneePoint, ankle)
        }

        val leftArm = arm(shoulderL, pose.armSwingL, pose.shoulderLiftL, pose.elbowBendL)
        val rightArm = arm(shoulderR, pose.armSwingR, pose.shoulderLiftR, pose.elbowBendR)
        val leftLeg = leg(hipL, pose.hipSwingL, pose.kneeBendL, -3f)
        val rightLeg = leg(hipR, pose.hipSwingR, pose.kneeBendR, 3f)

        fun scaled(point: Vec3): Vec3 = Vec3(point.x, point.y * height, point.z * height)
        val raw = Skeleton(
            pelvis = scaled(pelvis),
            chest = scaled(chest),
            neck = scaled(neck),
            head = scaled(head),
            shoulderL = scaled(shoulderL),
            shoulderR = scaled(shoulderR),
            elbowL = scaled(leftArm.second),
            elbowR = scaled(rightArm.second),
            wristL = scaled(leftArm.third),
            wristR = scaled(rightArm.third),
            hipL = scaled(hipL),
            hipR = scaled(hipR),
            kneeL = scaled(leftLeg.second),
            kneeR = scaled(rightLeg.second),
            ankleL = scaled(leftLeg.third),
            ankleR = scaled(rightLeg.third),
            height = 8f * height,
            proportions = proportions
        )
        return raw.oriented(pose.rootPitch)
    }

    private fun Skeleton.oriented(pitchDegrees: Float): Skeleton {
        if (pitchDegrees == 0f) return this
        val pivot = pelvis
        fun rotate(point: Vec3): Vec3 = pivot + (point - pivot).rotateX(pitchDegrees)
        val points = listOf(
            pelvis, chest, neck, head, shoulderL, shoulderR, elbowL, elbowR,
            wristL, wristR, hipL, hipR, kneeL, kneeR, ankleL, ankleR
        ).map(::rotate)
        val minY = points.minOf { it.y }
        fun lift(point: Vec3): Vec3 = Vec3(point.x, point.y - minY, point.z)
        return copy(
            pelvis = lift(points[0]),
            chest = lift(points[1]),
            neck = lift(points[2]),
            head = lift(points[3]),
            shoulderL = lift(points[4]),
            shoulderR = lift(points[5]),
            elbowL = lift(points[6]),
            elbowR = lift(points[7]),
            wristL = lift(points[8]),
            wristR = lift(points[9]),
            hipL = lift(points[10]),
            hipR = lift(points[11]),
            kneeL = lift(points[12]),
            kneeR = lift(points[13]),
            ankleL = lift(points[14]),
            ankleR = lift(points[15])
        )
    }

    private data class Proportions(
        val heightHeadUnits: Float = 8f,
        val shoulderWidth: Float = 1f,
        val hipWidth: Float = 1f,
        val limbThickness: Float = 1f,
        val chestWidth: Float = 1f,
        val headSize: Float = 1f
    )

    private data class Skeleton(
        val pelvis: Vec3,
        val chest: Vec3,
        val neck: Vec3,
        val head: Vec3,
        val shoulderL: Vec3,
        val shoulderR: Vec3,
        val elbowL: Vec3,
        val elbowR: Vec3,
        val wristL: Vec3,
        val wristR: Vec3,
        val hipL: Vec3,
        val hipR: Vec3,
        val kneeL: Vec3,
        val kneeR: Vec3,
        val ankleL: Vec3,
        val ankleR: Vec3,
        val height: Float,
        val proportions: Proportions
    ) {
        fun draw(drawing: Drawing, spec: ScaffoldSpec.Mannequin3D) {
            drawing.line(pelvis, chest, GuideRole.SILHOUETTE)
            drawing.line(chest, neck, GuideRole.SILHOUETTE)
            drawing.line(neck, head, GuideRole.SILHOUETTE)
            drawing.bodyEllipse(chest, 0.72f * proportions.chestWidth, 0.55f, SILHOUETTE)
            drawing.bodyEllipse(pelvis, 0.62f * proportions.hipWidth, 0.42f, SILHOUETTE)
            drawing.head(head, proportions.headSize)
            drawing.limb(shoulderL, elbowL, 0.20f * proportions.limbThickness)
            drawing.limb(elbowL, wristL, 0.16f * proportions.limbThickness)
            drawing.limb(shoulderR, elbowR, 0.20f * proportions.limbThickness)
            drawing.limb(elbowR, wristR, 0.16f * proportions.limbThickness)
            drawing.limb(hipL, kneeL, 0.28f * proportions.limbThickness)
            drawing.limb(kneeL, ankleL, 0.22f * proportions.limbThickness)
            drawing.limb(hipR, kneeR, 0.28f * proportions.limbThickness)
            drawing.limb(kneeR, ankleR, 0.22f * proportions.limbThickness)
            drawing.line(shoulderL, shoulderR, GuideRole.CONSTRUCTION)
            drawing.line(hipL, hipR, GuideRole.CONSTRUCTION)
            drawing.joints(
                listOf(
                    shoulderL, shoulderR, elbowL, elbowR, wristL, wristR,
                    hipL, hipR, kneeL, kneeR, ankleL, ankleR
                ),
                showCrossContours = spec.showCrossContours
            )
            if (spec.showAnatomy) {
                drawing.anatomy(this)
            }
            if (spec.showGroundGrid) {
                drawing.groundGuide()
            }
            if (spec.showPerspectiveGrid) {
                drawing.perspectiveGuide()
            }
        }
    }

    private class Drawing(private val camera: Camera) {
        private val entries = mutableListOf<Entry>()

        fun line(a: Vec3, b: Vec3, role: GuideRole) {
            val pa = camera.project(a)
            val pb = camera.project(b)
            if (pa == null || pb == null) return
            entries += Entry(
                GuidePrimitive.Line(pa.point, pb.point, role),
                (pa.depth + pb.depth) / 2f
            )
        }

        fun bodyEllipse(center: Vec3, radiusX: Float, radiusY: Float, role: GuideRole) {
            val p = camera.project(center) ?: return
            entries += Entry(
                GuidePrimitive.Ellipse(
                    center = p.point,
                    radiusX = radiusX * p.scale,
                    radiusY = radiusY * p.scale,
                    role = role
                ),
                p.depth
            )
        }

        fun head(center: Vec3, headSize: Float) {
            val p = camera.project(center) ?: return
            val radius = 0.48f * headSize * p.scale
            entries += Entry(
                GuidePrimitive.Ellipse(p.point, radius, radius * 1.12f, role = GuideRole.SILHOUETTE),
                p.depth
            )
            val top = camera.project(center + Vec3(0f, 0.5f * headSize, 0f))
            val bottom = camera.project(center + Vec3(0f, -0.5f * headSize, 0f))
            if (top != null && bottom != null) {
                entries += Entry(
                    GuidePrimitive.Line(top.point, bottom.point, GuideRole.CONSTRUCTION),
                    p.depth
                )
            }
            entries += Entry(
                GuidePrimitive.Line(
                    Point(p.point.x - radius * 0.75f, p.point.y),
                    Point(p.point.x + radius * 0.75f, p.point.y),
                    GuideRole.LANDMARK
                ),
                p.depth
            )
        }

        fun limb(a: Vec3, b: Vec3, radiusUnits: Float) {
            val pa = camera.project(a) ?: return
            val pb = camera.project(b) ?: return
            val dx = pb.point.x - pa.point.x
            val dy = pb.point.y - pa.point.y
            val length = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
            val px = -dy / length
            val py = dx / length
            val radiusA = radiusUnits * pa.scale
            val radiusB = radiusUnits * pb.scale
            val outline = listOf(
                Point(pa.point.x + px * radiusA, pa.point.y + py * radiusA),
                Point(pb.point.x + px * radiusB, pb.point.y + py * radiusB),
                Point(pb.point.x - px * radiusB, pb.point.y - py * radiusB),
                Point(pa.point.x - px * radiusA, pa.point.y - py * radiusA)
            )
            val depth = (pa.depth + pb.depth) / 2f
            entries += Entry(GuidePrimitive.Polyline(outline, closed = true), depth)
            entries += Entry(GuidePrimitive.Line(pa.point, pb.point, GuideRole.CONSTRUCTION), depth)
        }

        fun joints(points: List<Vec3>, showCrossContours: Boolean) {
            points.forEach { joint ->
                val p = camera.project(joint) ?: return@forEach
                entries += Entry(GuidePrimitive.Crosshair(p.point, 3f, GuideRole.LANDMARK), p.depth)
                if (showCrossContours) {
                    entries += Entry(
                        GuidePrimitive.Ellipse(
                            p.point,
                            2.5f,
                            1.4f,
                            role = GuideRole.MEASUREMENT
                        ),
                        p.depth
                    )
                }
            }
        }

        fun groundGuide() {
            val y = 0f
            repeat(GRID_POINTS) { index ->
                val x = (index - GRID_HALF_POINTS).toFloat()
                val extent = GRID_HALF_POINTS.toFloat()
                line(Vec3(x, y, -extent), Vec3(x, y, extent), GuideRole.MEASUREMENT)
                line(Vec3(-extent, y, x), Vec3(extent, y, x), GuideRole.MEASUREMENT)
            }
        }

        fun anatomy(skeleton: Skeleton) {
            val chest = skeleton.chest
            val pelvis = skeleton.pelvis
            bodyEllipse(chest, 0.5f, 0.28f, GuideRole.LANDMARK)
            bodyEllipse(pelvis, 0.38f, 0.24f, GuideRole.LANDMARK)
            bodyEllipse(midpoint(skeleton.shoulderL, skeleton.elbowL), 0.16f, 0.3f, GuideRole.LANDMARK)
            bodyEllipse(midpoint(skeleton.shoulderR, skeleton.elbowR), 0.16f, 0.3f, GuideRole.LANDMARK)
            bodyEllipse(midpoint(skeleton.hipL, skeleton.kneeL), 0.22f, 0.45f, GuideRole.LANDMARK)
            bodyEllipse(midpoint(skeleton.hipR, skeleton.kneeR), 0.22f, 0.45f, GuideRole.LANDMARK)
            bodyEllipse(midpoint(skeleton.kneeL, skeleton.ankleL), 0.15f, 0.3f, GuideRole.LANDMARK)
            bodyEllipse(midpoint(skeleton.kneeR, skeleton.ankleR), 0.15f, 0.3f, GuideRole.LANDMARK)
        }

        fun perspectiveGuide() {
            line(Vec3(-8f, 4f, -12f), Vec3(8f, 4f, -12f), GuideRole.MEASUREMENT)
            line(Vec3(0f, 0f, -12f), Vec3(0f, 8f, -12f), GuideRole.MEASUREMENT)
            line(Vec3(-4f, 0f, -8f), Vec3(-8f, 4f, -12f), GuideRole.MEASUREMENT)
            line(Vec3(4f, 0f, -8f), Vec3(8f, 4f, -12f), GuideRole.MEASUREMENT)
        }

        private fun midpoint(a: Vec3, b: Vec3): Vec3 = Vec3(
            (a.x + b.x) / 2f,
            (a.y + b.y) / 2f,
            (a.z + b.z) / 2f
        )

        fun primitives(): List<GuidePrimitive> =
            entries.sortedWith(compareByDescending { it.depth }).map { it.primitive }

        private data class Entry(val primitive: GuidePrimitive, val depth: Float)
    }

    private data class Projected(val point: Point, val depth: Float, val scale: Float)

    private class Camera(yawDegrees: Float, pitchDegrees: Float, rollDegrees: Float) {
        private val target = Vec3(0f, 4f, 0f)
        private val forward: Vec3
        private val right: Vec3
        private val up: Vec3
        private val cameraPosition: Vec3
        private val roll: Float = Math.toRadians(rollDegrees.toDouble()).toFloat()
        private val focal: Float

        init {
            val yaw = Math.toRadians(yawDegrees.toDouble()).toFloat()
            val pitch = Math.toRadians(pitchDegrees.toDouble()).toFloat()
            val distance = 17f
            cameraPosition = target + Vec3(
                sin(yaw) * cos(pitch) * distance,
                sin(pitch) * distance,
                cos(yaw) * cos(pitch) * distance
            )
            forward = (target - cameraPosition).normalized()
            right = forward.cross(Vec3(0f, 1f, 0f)).normalized()
            up = right.cross(forward).normalized()
            focal = 1f / kotlin.math.tan(Math.toRadians(35.0 / 2.0).toFloat())
        }

        fun project(world: Vec3): Projected? {
            val relative = world - cameraPosition
            val z = relative.dot(forward)
            if (z <= 0.1f) return null
            var x = relative.dot(right) / z * focal
            var y = -relative.dot(up) / z * focal
            if (roll != 0f) {
                val c = cos(roll)
                val s = sin(roll)
                val rx = x * c - y * s
                val ry = x * s + y * c
                x = rx
                y = ry
            }
            return Projected(
                point = Point(100f + x * 100f, 180f + y * 100f),
                depth = z,
                scale = 100f / z * focal
            )
        }
    }

    private data class Vec3(val x: Float, val y: Float, val z: Float) {
        operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
        operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
        operator fun times(value: Float) = Vec3(x * value, y * value, z * value)

        fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

        fun cross(other: Vec3): Vec3 = Vec3(
            y * other.z - z * other.y,
            z * other.x - x * other.z,
            x * other.y - y * other.x
        )

        fun length(): Float = sqrt(x * x + y * y + z * z)

        fun normalized(): Vec3 {
            val length = length().coerceAtLeast(0.0001f)
            return Vec3(x / length, y / length, z / length)
        }

        fun rotateX(degrees: Float): Vec3 {
            val radians = Math.toRadians(degrees.toDouble()).toFloat()
            val c = cos(radians)
            val s = sin(radians)
            return Vec3(x, y * c - z * s, y * s + z * c)
        }

        fun rotateY(degrees: Float): Vec3 {
            val radians = Math.toRadians(degrees.toDouble()).toFloat()
            val c = cos(radians)
            val s = sin(radians)
            return Vec3(x * c + z * s, y, -x * s + z * c)
        }

        fun rotateZ(degrees: Float): Vec3 {
            val radians = Math.toRadians(degrees.toDouble()).toFloat()
            val c = cos(radians)
            val s = sin(radians)
            return Vec3(x * c - y * s, x * s + y * c, z)
        }
    }

    private const val GRID_HALF_POINTS = 2
    private const val GRID_POINTS = 5
    private val SILHOUETTE = GuideRole.SILHOUETTE
}
