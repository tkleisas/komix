package dev.komix.core.data

import dev.komix.core.model.Book
import dev.komix.core.model.BookId
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.BubbleTail
import dev.komix.core.model.BubbleTailStyle
import dev.komix.core.model.CameraEasing
import dev.komix.core.model.CameraKeyframe
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.CustomPose
import dev.komix.core.model.FillBlendMode
import dev.komix.core.model.FillShape
import dev.komix.core.model.FootView
import dev.komix.core.model.HandView
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.LoomisView
import dev.komix.core.model.MannequinBodyType
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose
import dev.komix.core.model.PageBackground
import dev.komix.core.model.PageId
import dev.komix.core.model.PageSpec
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelBorder
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.PaperTexture
import dev.komix.core.model.PlanarHeadView
import dev.komix.core.model.Point
import dev.komix.core.model.ProjectId
import dev.komix.core.model.ProjectSettings
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldTransform
import dev.komix.core.model.SceneBackground
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.SceneView
import dev.komix.core.model.Story
import dev.komix.core.model.StoryId
import dev.komix.core.model.StrokePayload
import dev.komix.core.model.TextRun
import dev.komix.core.model.ToneFill
import dev.komix.core.model.ToneGradient
import dev.komix.core.model.ToneKind
import dev.komix.core.model.ToneSpec
import java.time.Instant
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
            seventhScaffold = ScaffoldSpec.Foot(FootView.THREE_QUARTER, showToes = false)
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

    @Suppress("LongParameterList") // Fixture exposes every scaffold variant by name.
    private fun sampleProject(
        firstScaffold: ScaffoldSpec = ScaffoldSpec.LoomisHead(),
        secondScaffold: ScaffoldSpec = ScaffoldSpec.LoomisHead(view = LoomisView.THREE_QUARTER),
        thirdScaffold: ScaffoldSpec = ScaffoldSpec.FaceGrid(),
        fourthScaffold: ScaffoldSpec = ScaffoldSpec.BodyProportions(),
        fifthScaffold: ScaffoldSpec = ScaffoldSpec.PlanarHead(),
        sixthScaffold: ScaffoldSpec = ScaffoldSpec.Hand(),
        seventhScaffold: ScaffoldSpec = ScaffoldSpec.Foot()
    ): ComicProject {
        val projectId = ProjectId("project")
        val pageId = PageId("page")
        return ComicProject(
            id = projectId,
            title = "Codec fixture",
            pages = listOf(
                ComicPage(
                    id = pageId,
                    projectId = projectId,
                    position = 0,
                    spec = PageSpec.A4Portrait,
                    background = PageBackground.Paper(
                        colorArgb = 0xFFF7F4EE.toInt(),
                        texture = PaperTexture.CANVAS,
                        grainStrength = 0.2f
                    ),
                    panels = listOf(
                        firstScaffold,
                        secondScaffold,
                        thirdScaffold,
                        fourthScaffold,
                        fifthScaffold,
                        sixthScaffold,
                        seventhScaffold
                    ).mapIndexed { index, scaffold ->
                        panel(
                            id = PanelId("panel-${index + 1}"),
                            position = index,
                            scaffold = scaffold
                        )
                    },
                    pageLayers = pageLayers()
                )
            ),
            settings = settings(),
            books = listOf(book(pageId))
        )
    }

    private fun book(pageId: PageId): Book = Book(
        id = BookId("book-1"),
        title = "Codec book",
        coverPageId = pageId,
        stories = listOf(
            Story(
                id = StoryId("story-1"),
                title = "Codec story",
                pageIds = listOf(pageId)
            )
        )
    )

    private fun settings(): ProjectSettings = ProjectSettings(
        defaultPageSpec = PageSpec.USComicTrim,
        paletteArgb = listOf(0xFF112233.toInt(), 0xFFAABBCC.toInt()),
        fontIds = listOf("lettering-main"),
        customPoseIds = listOf("hero"),
        customPoses = listOf(
            CustomPose(
                id = "pose-hero",
                name = "Hero landing",
                pose = dev.komix.core.model.MannequinPose.CROUCH,
                bodyType = MannequinBodyType.FEMININE,
                heightHeadUnits = 7.5f,
                jointAdjustments = mapOf(MannequinJoint.ARM_SWING_L to 25f)
            )
        ),
        cameraTour = CameraTour(
            keyframes = listOf(
                CameraKeyframe(
                    focus = RectPt(0f, 0f, 595f, 842f),
                    travelMs = 0,
                    holdMs = 500,
                    label = "Page 1"
                ),
                CameraKeyframe(
                    focus = RectPt(36f, 36f, 523f, 370f),
                    travelMs = 800,
                    holdMs = 1200,
                    easing = CameraEasing.LINEAR,
                    label = "Panel 1"
                )
            ),
            fps = 24,
            widthPx = 1280,
            heightPx = 720
        )
    )

    private fun pageLayers(): List<SceneLayer> = listOf(
        SceneLayer(
            id = LayerId("page-lettering"),
            name = "Page lettering",
            kind = LayerKind.LETTERING,
            z = 0,
            items = listOf(
                BubbleBlock(
                    id = ItemId("page-caption"),
                    z = 0,
                    bounds = RectPt(40f, 700f, 300f, 60f),
                    kind = BubbleKind.CAPTION,
                    text = "Meanwhile...",
                    tail = null
                )
            )
        )
    )

    private fun panel(id: PanelId, position: Int, scaffold: ScaffoldSpec): Panel {
        val frame = RectPt(10f, 10f + position * 100f, 200f, 90f)
        val scaffoldBlock = ScaffoldBlock(
            id = ItemId("scaffold-${id.value}"),
            z = 0,
            bounds = RectPt(20f, 20f, 100f, 120f),
            spec = scaffold,
            transform = ScaffoldTransform(60f, 50f, 1.5f, 10f)
        )
        val stroke = InkStroke(
            id = ItemId("stroke-${id.value}"),
            z = 0,
            bounds = RectPt(30f, 30f, 40f, 8f),
            input = StrokePayload.of(byteArrayOf(1, 2, 3, 4)),
            brush = BrushSpec(),
            createdAt = Instant.parse("2026-12-12T00:00:00Z")
        )
        val guides = SceneLayer(
            id = LayerId("guides-${id.value}"),
            name = "Construction",
            kind = LayerKind.GUIDES,
            z = 0,
            exportable = false,
            items = listOf(scaffoldBlock)
        )
        val colour = colourLayer(id)
        val tone = toneLayer(id)
        val ink = SceneLayer(
            id = LayerId("ink-${id.value}"),
            name = "Ink",
            kind = LayerKind.INK,
            z = 3,
            items = listOf(stroke)
        )
        val lettering = letteringLayer(id)
        return Panel(
            id = id,
            frame = frame,
            z = position,
            readingOrder = position,
            border = PanelBorder(),
            scene = PanelScene(
                background = SceneBackground.White,
                view = SceneView(originXpt = 2f, originYpt = 3f, scale = 1.25f),
                layers = listOf(guides, colour, tone, ink, lettering)
            )
        )
    }

    private fun colourLayer(id: PanelId): SceneLayer = SceneLayer(
        id = LayerId("colour-${id.value}"),
        name = "Colour",
        kind = LayerKind.COLOUR,
        z = 1,
        items = listOf(
            ColorFill(
                id = ItemId("fill-${id.value}"),
                z = 0,
                bounds = RectPt(15f, 15f, 170f, 60f),
                shape = FillShape.Mask("aGVsbG8="),
                colorArgb = 0xFFDDAACC.toInt(),
                opacity = 0.85f,
                blendMode = FillBlendMode.MULTIPLY,
                expandPt = 1.5f,
                featherPt = 2f
            )
        )
    )

    private fun toneLayer(id: PanelId): SceneLayer = SceneLayer(
        id = LayerId("tone-${id.value}"),
        name = "Tone",
        kind = LayerKind.TONE,
        z = 2,
        items = listOf(
            ToneFill(
                id = ItemId("tone-${id.value}"),
                z = 0,
                bounds = RectPt(20f, 20f, 120f, 50f),
                shape = FillShape.Polygon(
                    listOf(
                        Point(20f, 20f),
                        Point(140f, 25f),
                        Point(80f, 70f)
                    )
                ),
                tone = ToneSpec(
                    kind = ToneKind.LINES,
                    coverage = 0.35f,
                    angleDegrees = 15f,
                    backgroundArgb = 0xFFFFFFFF.toInt(),
                    gradient = ToneGradient(0.1f, 0.9f, 30f)
                ),
                opacity = 0.7f,
                blendMode = FillBlendMode.SCREEN,
                expandPt = 0.5f,
                featherPt = 1f
            )
        )
    )

    private fun letteringLayer(id: PanelId): SceneLayer = SceneLayer(
        id = LayerId("lettering-${id.value}"),
        name = "Lettering",
        kind = LayerKind.LETTERING,
        z = 4,
        items = listOf(
            BubbleBlock(
                id = ItemId("bubble-${id.value}"),
                z = 0,
                bounds = RectPt(30f, 20f, 140f, 60f),
                kind = BubbleKind.BURST,
                text = "Boom!",
                textSizePt = 22f,
                runs = listOf(
                    TextRun("Boom", bold = true, colorArgb = 0xFFCC0000.toInt()),
                    TextRun("!", italic = true)
                ),
                tail = BubbleTail(
                    anchor = Point(40f, 110f),
                    baseWidthPt = 20f,
                    style = BubbleTailStyle.CURVED
                )
            )
        )
    )
}
