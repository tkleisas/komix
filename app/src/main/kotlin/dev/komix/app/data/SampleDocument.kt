package dev.komix.app.data

import dev.komix.core.model.Book
import dev.komix.core.model.BookId
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.LoomisView
import dev.komix.core.model.PageBackground
import dev.komix.core.model.PageId
import dev.komix.core.model.PageLayoutPreset
import dev.komix.core.model.PageLayoutPresets
import dev.komix.core.model.PageSpec
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelBorder
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.ProjectId
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldTransform
import dev.komix.core.model.SceneBackground
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.SceneView
import dev.komix.core.model.Story
import dev.komix.core.model.StoryId

/** A two-panel demonstration page for the 0.1 foundation slice. */
object SampleDocument {
    private val pageId = PageId("sample-page")
    private val projectId = ProjectId("sample-project")
    private const val MARGIN_PT = 36f
    private const val GUTTER_PT = 24f
    private const val HEAD_SCALE = 2.2f
    private const val HEAD_CANONICAL_WIDTH = 100f
    private const val HEAD_CANONICAL_HEIGHT = 120f

    fun createProject(): ComicProject {
        val page = create()
        return ComicProject(
            id = projectId,
            title = "Komix demo",
            pages = listOf(page),
            books = listOf(
                Book(
                    id = BookId("sample-book"),
                    title = "Komix demo",
                    coverPageId = page.id,
                    stories = listOf(
                        Story(
                            id = StoryId("sample-story"),
                            title = "Demo story",
                            pageIds = listOf(page.id)
                        )
                    )
                )
            )
        )
    }

    fun createBlankPage(
        projectId: ProjectId,
        pageId: PageId,
        position: Int,
        spec: PageSpec = PageSpec.A4Portrait
    ): ComicPage {
        val base = create()
        val frame = PageLayoutPresets.frames(spec, PageLayoutPreset.SPLASH).single()
        val panel = base.panels.first().copy(
            frame = frame,
            scene = base.panels.first().scene.copy(
                layers = base.panels.first().scene.layers.map { layer ->
                    if (layer.kind == LayerKind.GUIDES) layer.copy(items = emptyList()) else layer
                }
            )
        )
        return base.copy(
            id = pageId,
            projectId = projectId,
            position = position,
            spec = spec,
            panels = listOf(panel)
        )
    }

    fun create(): ComicPage {
        val spec = PageSpec.A4Portrait
        val margin = MARGIN_PT
        val gutter = GUTTER_PT
        val panelWidth = spec.widthPt - margin * 2f
        val panelHeight = (spec.heightPt - margin * 2f - gutter) / 2f
        val firstFrame = RectPt(margin, margin, panelWidth, panelHeight)
        val secondFrame = RectPt(margin, margin + panelHeight + gutter, panelWidth, panelHeight)

        return ComicPage(
            id = pageId,
            projectId = projectId,
            position = 0,
            spec = spec,
            background = PageBackground.Paper(colorArgb = 0xFFF7F4EE.toInt()),
            panels = listOf(
                panel(
                    id = PanelId("panel-1"),
                    suffix = "1",
                    frame = firstFrame,
                    z = 0,
                    readingOrder = 0,
                    view = LoomisView.FRONT
                ),
                panel(
                    id = PanelId("panel-2"),
                    suffix = "2",
                    frame = secondFrame,
                    z = 1,
                    readingOrder = 1,
                    view = LoomisView.THREE_QUARTER
                )
            )
        )
    }

    private fun panel(id: PanelId, suffix: String, frame: RectPt, z: Int, readingOrder: Int, view: LoomisView): Panel {
        val scale = HEAD_SCALE
        val headWidth = HEAD_CANONICAL_WIDTH * scale
        val headHeight = HEAD_CANONICAL_HEIGHT * scale
        val scaffold = ScaffoldBlock(
            id = ItemId("scaffold-$suffix"),
            z = 0,
            bounds = RectPt(
                x = frame.width / 2f - headWidth / 2f,
                y = frame.height / 2f - headHeight / 2f,
                width = headWidth,
                height = headHeight
            ),
            spec = ScaffoldSpec.LoomisHead3D(
                yawDegrees = when (view) {
                    LoomisView.FRONT -> 0f
                    LoomisView.THREE_QUARTER -> 35f
                    LoomisView.PROFILE -> 90f
                }
            ),
            locked = false,
            transform = ScaffoldTransform(
                xPt = frame.width / 2f,
                yPt = frame.height / 2f,
                scale = scale
            )
        )
        val guides = SceneLayer(
            id = LayerId("guides-$suffix"),
            name = "Construction",
            kind = LayerKind.GUIDES,
            z = 0,
            exportable = false,
            items = listOf(scaffold)
        )
        return Panel(
            id = id,
            frame = frame,
            z = z,
            readingOrder = readingOrder,
            border = PanelBorder(widthPt = 3f),
            scene = PanelScene(
                background = SceneBackground.White,
                view = SceneView(),
                layers = listOf(guides) + fillAndInkLayers(suffix)
            )
        )
    }

    private fun fillAndInkLayers(suffix: String): List<SceneLayer> = listOf(
        SceneLayer(
            id = LayerId("colour-$suffix"),
            name = "Colour",
            kind = LayerKind.COLOUR,
            z = 1
        ),
        SceneLayer(
            id = LayerId("tone-$suffix"),
            name = "Tone",
            kind = LayerKind.TONE,
            z = 2
        ),
        SceneLayer(
            id = LayerId("ink-$suffix"),
            name = "Ink",
            kind = LayerKind.INK,
            z = 3
        ),
        SceneLayer(
            id = LayerId("lettering-$suffix"),
            name = "Lettering",
            kind = LayerKind.LETTERING,
            z = 4
        )
    )
}
