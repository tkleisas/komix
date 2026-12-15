package dev.komix.scaffold

import dev.komix.core.model.FootView
import dev.komix.core.model.HandView
import dev.komix.core.model.ItemId
import dev.komix.core.model.LoomisView
import dev.komix.core.model.MannequinBodyType
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose
import dev.komix.core.model.PlanarHeadView
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldTransform
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@Suppress("LargeClass") // All scaffold geometry variants share one fixture.
class ScaffoldEngineTest {
    private fun block(spec: ScaffoldSpec, transform: ScaffoldTransform = ScaffoldTransform()) = ScaffoldBlock(
        id = ItemId("scaffold"),
        z = 0,
        bounds = RectPt(0f, 0f, 100f, 120f),
        spec = spec,
        transform = transform
    )

    @Test
    fun `front loomis head has silhouette and landmark construction`() {
        val display = ScaffoldEngine.build(block(ScaffoldSpec.LoomisHead(LoomisView.FRONT)))

        assertTrue(display.primitives.size >= 12)
        assertTrue(display.primitives.any { it.role == GuideRole.SILHOUETTE })
        assertTrue(display.primitives.any { it.role == GuideRole.MEASUREMENT })
        assertTrue(display.bounds.width > 80f)
        assertTrue(display.bounds.height > 100f)
    }

    @Test
    fun `three-quarter and profile heads produce distinct construction`() {
        val front = ScaffoldEngine.build(block(ScaffoldSpec.LoomisHead(LoomisView.FRONT)))
        val threeQuarter = ScaffoldEngine.build(
            block(ScaffoldSpec.LoomisHead(LoomisView.THREE_QUARTER))
        )
        val profile = ScaffoldEngine.build(block(ScaffoldSpec.LoomisHead(LoomisView.PROFILE)))

        assertTrue(threeQuarter.primitives.isNotEmpty())
        assertTrue(profile.primitives.isNotEmpty())
        assertTrue(front != threeQuarter)
        assertTrue(front != profile)
        assertTrue(profile.bounds.width > 80f)
    }

    @Test
    fun `feature lines can be disabled without losing the silhouette`() {
        val display = ScaffoldEngine.build(
            block(ScaffoldSpec.LoomisHead(showFeatureLines = false))
        )

        assertTrue(display.primitives.any { it.role == GuideRole.SILHOUETTE })
        assertTrue(display.primitives.none { it.role == GuideRole.LANDMARK })
    }

    @Test
    fun `face grid eye columns toggle independently`() {
        val withColumns = ScaffoldEngine.build(
            block(ScaffoldSpec.FaceGrid(showEyeColumns = true, showEarLines = false))
        )
        val withoutColumns = ScaffoldEngine.build(
            block(ScaffoldSpec.FaceGrid(showEyeColumns = false, showEarLines = false))
        )

        val measurementLines = withColumns.primitives.count { it.role == GuideRole.MEASUREMENT }
        assertTrue(measurementLines >= 6)
        assertTrue(withoutColumns.primitives.none { it.role == GuideRole.MEASUREMENT })
    }

    @Test
    fun `body chart scales with head units`() {
        val eightHeads = ScaffoldEngine.build(
            block(ScaffoldSpec.BodyProportions(headUnits = 8))
        )
        val sixHeads = ScaffoldEngine.build(
            block(ScaffoldSpec.BodyProportions(headUnits = 6))
        )

        assertTrue(eightHeads.bounds.height > sixHeads.bounds.height)
        assertTrue(eightHeads.primitives.any { it.role == GuideRole.MEASUREMENT })
    }

    @Test
    fun `hand views are distinct and finger detail is optional`() {
        val palm = ScaffoldEngine.build(block(ScaffoldSpec.Hand(HandView.PALM)))
        val back = ScaffoldEngine.build(block(ScaffoldSpec.Hand(HandView.BACK)))
        val side = ScaffoldEngine.build(block(ScaffoldSpec.Hand(HandView.SIDE)))
        val noFingers = ScaffoldEngine.build(
            block(ScaffoldSpec.Hand(HandView.PALM, showFingers = false))
        )

        assertTrue(palm.primitives.any { it.role == GuideRole.SILHOUETTE })
        assertTrue(palm != back)
        assertTrue(palm != side)
        assertTrue(palm.primitives.size > noFingers.primitives.size)
        assertTrue(palm.bounds.height > 80f)
    }

    @Test
    fun `foot views are distinct and toe detail is optional`() {
        val front = ScaffoldEngine.build(block(ScaffoldSpec.Foot(FootView.FRONT)))
        val side = ScaffoldEngine.build(block(ScaffoldSpec.Foot(FootView.SIDE)))
        val threeQuarter = ScaffoldEngine.build(block(ScaffoldSpec.Foot(FootView.THREE_QUARTER)))
        val noToes = ScaffoldEngine.build(
            block(ScaffoldSpec.Foot(FootView.FRONT, showToes = false))
        )

        assertTrue(front.primitives.any { it.role == GuideRole.SILHOUETTE })
        assertTrue(front != side)
        assertTrue(front != threeQuarter)
        assertTrue(front.primitives.size > noToes.primitives.size)
        assertTrue(front.bounds.width > 50f)
    }

    @Test
    fun `3d models emit faceted geometry and respond to orbit`() {
        val head = ScaffoldEngine.build(block(ScaffoldSpec.LoomisHead3D()))
        val headSide = ScaffoldEngine.build(
            block(ScaffoldSpec.LoomisHead3D(yawDegrees = 70f, pitchDegrees = 12f))
        )
        val hand = ScaffoldEngine.build(block(ScaffoldSpec.Hand3D()))
        val foot = ScaffoldEngine.build(block(ScaffoldSpec.Foot3D()))
        val planar = ScaffoldEngine.build(block(ScaffoldSpec.PlanarHead3D()))

        listOf(head, hand, foot, planar).forEach { model ->
            assertTrue(model.primitives.any { it is GuidePrimitive.Face })
            assertTrue(model.bounds.width > 20f)
            assertTrue(model.bounds.height > 20f)
        }
        assertTrue(head != headSide)
        val headOutlines = head.primitives.filterIsInstance<GuidePrimitive.Polyline>()
        assertTrue(headOutlines.count { it.closed } >= 8)
        assertTrue(headOutlines.any { it.role == GuideRole.LANDMARK })
        assertTrue(headOutlines.any { it.role == GuideRole.SILHOUETTE })
        assertTrue(hand.primitives.size > 20)
        assertTrue(foot.primitives.size > 10)
    }

    @Test
    fun `hand and foot left and right sides mirror the model`() {
        val rightHand = ScaffoldEngine.build(block(ScaffoldSpec.Hand3D(side = dev.komix.core.model.LimbSide.RIGHT)))
        val leftHand = ScaffoldEngine.build(block(ScaffoldSpec.Hand3D(side = dev.komix.core.model.LimbSide.LEFT)))
        val leftFoot = ScaffoldEngine.build(block(ScaffoldSpec.Foot3D(side = dev.komix.core.model.LimbSide.LEFT)))
        val rightFoot = ScaffoldEngine.build(block(ScaffoldSpec.Foot3D(side = dev.komix.core.model.LimbSide.RIGHT)))

        assertTrue(rightHand != leftHand)
        assertTrue(leftFoot != rightFoot)
        assertEquals(rightHand.bounds.width, leftHand.bounds.width, 0.5f)
        assertEquals(rightHand.bounds.height, leftHand.bounds.height, 0.5f)
        assertEquals(leftFoot.bounds.width, rightFoot.bounds.width, 0.5f)
        assertEquals(leftFoot.bounds.height, rightFoot.bounds.height, 0.5f)
    }

    @Test
    fun `makehuman derived meshes carry anatomical detail and surface guidelines`() {
        val head = GeneratedScaffoldModels.head()
        val hand = GeneratedScaffoldModels.hand()
        val foot = GeneratedScaffoldModels.foot()
        val planar = GeneratedScaffoldModels.planarHead()
        val features = GeneratedScaffoldModels.headFeatures()

        assertTrue(head.faces.size > 700)
        assertTrue(hand.faces.size > 300)
        assertTrue(foot.faces.size > 350)
        assertTrue(planar.faces.size in 100..300)
        assertTrue(features.count { it.closed } >= 8)
        assertTrue(features.any { it.role == GuideRole.LANDMARK })
        assertTrue(features.any { it.role == GuideRole.SILHOUETTE })
        val headLeft = head.vertices.minOf { it.x }
        val headRight = head.vertices.maxOf { it.x }
        val headBottom = head.vertices.minOf { it.y }
        val headTop = head.vertices.maxOf { it.y }
        features.flatMap { it.points }.forEach { point ->
            assertTrue(point.x in headLeft - 0.01f..headRight + 0.01f)
            assertTrue(point.y in headBottom - 0.01f..headTop + 0.01f)
        }
    }

    @Test
    fun `transform uses the canonical centre as the scene pivot`() {
        val display = ScaffoldEngine.build(
            block(
                ScaffoldSpec.LoomisHead(),
                ScaffoldTransform(xPt = 200f, yPt = 100f, scale = 2f)
            )
        )

        assertTrue(abs(display.bounds.center.x - 200f) < 1f)
        assertTrue(abs(display.bounds.center.y - 100f) < 1f)
        assertTrue(display.bounds.width > 150f)
    }

    @Test
    fun `flip and rotation are deterministic`() {
        val transform = ScaffoldTransform(
            xPt = 50f,
            yPt = 60f,
            scale = 1.5f,
            rotationDegrees = 15f,
            flipX = true
        )
        val first = ScaffoldEngine.build(block(ScaffoldSpec.LoomisHead(), transform))
        val second = ScaffoldEngine.build(block(ScaffoldSpec.LoomisHead(), transform))

        assertEquals(first, second)
    }

    @Test
    fun `line transforms map endpoints and preserve role`() {
        val source = ScaffoldDisplayList(
            listOf(
                GuidePrimitive.Line(
                    start = Point(0f, 0f),
                    end = Point(10f, 0f),
                    role = GuideRole.LANDMARK
                )
            )
        )

        val transformed = source.transformed(
            ScaffoldTransform(xPt = 100f, yPt = 50f, scale = 2f)
        )
        val line = transformed.primitives.single() as GuidePrimitive.Line

        assertEquals(GuideRole.LANDMARK, line.role)
        assertTrue(abs(line.start.x - 90f) < 0.01f)
        assertTrue(abs(line.end.x - 110f) < 0.01f)
        assertTrue(abs(line.start.y - 50f) < 0.01f)
    }

    @Test
    fun `mannequin poses produce distinct 3d construction`() {
        val standing = ScaffoldEngine.build(
            block(ScaffoldSpec.Mannequin3D(pose = MannequinPose.STANDING))
        )
        val walk = ScaffoldEngine.build(
            block(ScaffoldSpec.Mannequin3D(pose = MannequinPose.WALK))
        )
        val punch = ScaffoldEngine.build(
            block(ScaffoldSpec.Mannequin3D(pose = MannequinPose.PUNCH))
        )

        assertTrue(standing.primitives.size > 20)
        assertTrue(walk.primitives.isNotEmpty())
        assertTrue(punch.primitives.isNotEmpty())
        assertTrue(standing != walk)
        assertTrue(walk != punch)
        assertTrue(standing.bounds.height > 100f)
    }

    @Test
    fun `mannequin orbit and body type change the projection`() {
        val front = ScaffoldEngine.build(
            block(ScaffoldSpec.Mannequin3D(yawDegrees = 0f, pitchDegrees = 0f))
        )
        val threeQuarter = ScaffoldEngine.build(
            block(ScaffoldSpec.Mannequin3D(yawDegrees = 40f, pitchDegrees = -12f))
        )
        val feminine = ScaffoldEngine.build(
            block(
                ScaffoldSpec.Mannequin3D(
                    bodyType = MannequinBodyType.FEMININE,
                    heightHeadUnits = 7.5f
                )
            )
        )

        assertTrue(front != threeQuarter)
        assertTrue(front != feminine)
        assertTrue(threeQuarter.bounds.width > 40f)
    }

    @Test
    fun `standing mannequin is upright with the ground below the head`() {
        val display = ScaffoldEngine.build(
            block(
                ScaffoldSpec.Mannequin3D(
                    pose = MannequinPose.STANDING,
                    yawDegrees = 0f,
                    pitchDegrees = 0f
                )
            )
        )
        val head = display.primitives
            .filterIsInstance<GuidePrimitive.Ellipse>()
            .maxBy { it.radiusX }
        val lowestLine = display.primitives
            .filterIsInstance<GuidePrimitive.Line>()
            .maxOf { maxOf(it.start.y, it.end.y) }

        assertTrue(head.center.y < display.bounds.center.y)
        assertTrue(lowestLine > head.center.y + display.bounds.height * 0.5f)
    }

    @Test
    fun `kneeling pose and direct joint adjustments change the rig`() {
        val standing = ScaffoldEngine.build(block(ScaffoldSpec.Mannequin3D()))
        val kneeling = ScaffoldEngine.build(
            block(ScaffoldSpec.Mannequin3D(pose = MannequinPose.KNEELING))
        )
        val adjusted = ScaffoldEngine.build(
            block(
                ScaffoldSpec.Mannequin3D(
                    jointAdjustments = mapOf(
                        MannequinJoint.ARM_SWING_L to 45f,
                        MannequinJoint.KNEE_BEND_R to 30f
                    )
                )
            )
        )

        assertTrue(standing != kneeling)
        assertTrue(standing != adjusted)
        assertTrue(kneeling.primitives.isNotEmpty())
    }

    @Test
    fun `joint adjustments are range-checked`() {
        assertFailsWith<IllegalArgumentException> {
            ScaffoldSpec.Mannequin3D(
                jointAdjustments = mapOf(MannequinJoint.TORSO_LEAN to 181f)
            )
        }
    }

    @Test
    fun `planar head views expose plane facets`() {
        val front = ScaffoldEngine.build(block(ScaffoldSpec.PlanarHead(PlanarHeadView.FRONT)))
        val threeQuarter = ScaffoldEngine.build(
            block(ScaffoldSpec.PlanarHead(PlanarHeadView.THREE_QUARTER))
        )
        val profile = ScaffoldEngine.build(block(ScaffoldSpec.PlanarHead(PlanarHeadView.PROFILE)))

        assertTrue(front.primitives.size >= 10)
        assertTrue(threeQuarter.primitives.size >= 10)
        assertTrue(profile.primitives.size >= 6)
        assertTrue(front != threeQuarter)
        assertTrue(threeQuarter != profile)
        assertTrue(front.primitives.any { it.role == GuideRole.SILHOUETTE })
    }

    @Test
    fun `planar head can hide plane facets`() {
        val withPlanes = ScaffoldEngine.build(block(ScaffoldSpec.PlanarHead()))
        val withoutPlanes = ScaffoldEngine.build(
            block(ScaffoldSpec.PlanarHead(showPlanes = false))
        )

        assertTrue(withPlanes.primitives.size > withoutPlanes.primitives.size)
    }

    @Test
    fun `mannequin joint handles follow joint adjustments`() {
        val base = MannequinScaffold.jointHandles(
            ScaffoldSpec.Mannequin3D(pose = MannequinPose.STANDING)
        )
        val adjusted = MannequinScaffold.jointHandles(
            ScaffoldSpec.Mannequin3D(
                pose = MannequinPose.STANDING,
                jointAdjustments = mapOf(MannequinJoint.ARM_SWING_L to 40f)
            )
        )

        assertTrue(base.size >= 5)
        assertTrue(base.map { it.joint }.distinct().size >= 5)
        assertTrue(base != adjusted)
    }

    @Test
    fun `lying pose and anatomy overlays enrich the rig`() {
        val standing = ScaffoldEngine.build(block(ScaffoldSpec.Mannequin3D()))
        val lying = ScaffoldEngine.build(
            block(ScaffoldSpec.Mannequin3D(pose = MannequinPose.LYING))
        )
        val anatomy = ScaffoldEngine.build(
            block(ScaffoldSpec.Mannequin3D(showAnatomy = true))
        )
        val perspective = ScaffoldEngine.build(
            block(ScaffoldSpec.Mannequin3D(showPerspectiveGrid = true))
        )

        assertTrue(standing != lying)
        assertTrue(lying.primitives.isNotEmpty())
        assertTrue(anatomy.primitives.size > standing.primitives.size)
        assertTrue(perspective.primitives.size > standing.primitives.size)
    }

    @Test
    fun `joint limits clamp hinge angles`() {
        val pose = MannequinPoses.angles(MannequinPose.STANDING).adjusted(
            mapOf(MannequinJoint.ELBOW_BEND_L to 400f)
        )

        assertTrue(pose.elbowBendL <= MannequinJoint.ELBOW_BEND_L.maxDegrees)
    }

    @Test
    fun `ik solve moves the wrist closer to the drag target`() {
        val spec = ScaffoldSpec.Mannequin3D(pose = MannequinPose.STANDING)
        val handle = MannequinScaffold.jointHandles(spec)
            .first { it.joint == MannequinJoint.ARM_SWING_L }
        val target = Point(handle.point.x + 14f, handle.point.y + 10f)

        val solved = MannequinIK.solve(spec, MannequinJoint.ARM_SWING_L, target)
        val after = MannequinScaffold.jointHandles(spec.copy(jointAdjustments = solved))
            .first { it.joint == MannequinJoint.ARM_SWING_L }

        assertTrue(distance(after.point, target) < distance(handle.point, target))
    }

    @Test
    fun `all mannequin presets produce construction`() {
        val displays = MannequinPose.entries.map { pose ->
            ScaffoldEngine.build(block(ScaffoldSpec.Mannequin3D(pose = pose)))
        }

        assertTrue(displays.all { it.primitives.isNotEmpty() })
        assertTrue(displays.map { it.primitives }.toSet().size > 10)
    }

    private fun distance(a: Point, b: Point): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    @Test
    fun `empty scaffold lists are rejected`() {
        assertFailsWith<IllegalArgumentException> { ScaffoldDisplayList(emptyList()) }
    }
}
