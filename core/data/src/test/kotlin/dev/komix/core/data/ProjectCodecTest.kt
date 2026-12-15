package dev.komix.core.data

import dev.komix.core.model.FootView
import dev.komix.core.model.HandView
import dev.komix.core.model.LimbSide
import dev.komix.core.model.LoomisView
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose
import dev.komix.core.model.PlanarHeadView
import dev.komix.core.model.ScaffoldSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ProjectCodecTest {
    @Test
    fun `project round-trips with panels, scaffolds, and ink`() {
        val project = sampleProject()

        val encoded = ProjectCodec.encode(project)
        val decoded = ProjectCodec.decode(encoded)

        assertEquals(project, decoded)
        assertTrue(encoded.contains("\"schemaVersion\": 1"))
        assertTrue(encoded.contains("\"type\": \"ink\""))
        assertTrue(encoded.contains("\"type\": \"scaffold\""))
        assertTrue(encoded.contains("\"type\": \"referenceImage\""))
    }

    @Test
    fun `all scaffold variants round-trip`() {
        val project = sampleProject(
            firstScaffold = ScaffoldSpec.LoomisHead(view = LoomisView.PROFILE),
            secondScaffold = ScaffoldSpec.FaceGrid(showEyeColumns = false),
            thirdScaffold = ScaffoldSpec.Mannequin3D(
                pose = MannequinPose.PUNCH,
                yawDegrees = 35f,
                pitchDegrees = -10f,
                heightHeadUnits = 7.5f,
                showGroundGrid = false,
                jointAdjustments = mapOf(
                    MannequinJoint.ARM_SWING_L to 20f,
                    MannequinJoint.KNEE_BEND_R to -15f
                ),
                showAnatomy = true,
                showPerspectiveGrid = true
            ),
            fourthScaffold = ScaffoldSpec.BodyProportions(headUnits = 6),
            fifthScaffold = ScaffoldSpec.PlanarHead(PlanarHeadView.THREE_QUARTER, showPlanes = false),
            sixthScaffold = ScaffoldSpec.Hand(HandView.SIDE, showFingers = false),
            seventhScaffold = ScaffoldSpec.Foot(FootView.THREE_QUARTER, showToes = false),
            eighthScaffold = ScaffoldSpec.LoomisHead3D(yawDegrees = 25f, pitchDegrees = -8f),
            ninthScaffold = ScaffoldSpec.Hand3D(yawDegrees = 40f, side = LimbSide.LEFT),
            tenthScaffold = ScaffoldSpec.Foot3D(
                pitchDegrees = 15f,
                showFacets = false,
                side = LimbSide.RIGHT
            ),
            eleventhScaffold = ScaffoldSpec.PlanarHead3D(yawDegrees = 30f)
        )

        assertEquals(project, ProjectCodec.decode(ProjectCodec.encode(project)))
    }

    @Test
    fun `unsupported schema is rejected`() {
        val encoded = ProjectCodec.encode(sampleProject())
            .replace("\"schemaVersion\": 1", "\"schemaVersion\": 2")

        assertFailsWith<IllegalArgumentException> { ProjectCodec.decode(encoded) }
    }

    @Test
    fun `unknown item type is rejected`() {
        val encoded = ProjectCodec.encode(sampleProject())
            .replaceFirst("\"type\": \"ink\"", "\"type\": \"mystery\"")

        assertFailsWith<IllegalArgumentException> { ProjectCodec.decode(encoded) }
    }

    @Test
    fun `malformed json is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            ProjectCodec.decode("{ not-json")
        }
    }
}
