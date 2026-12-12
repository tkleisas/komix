package dev.komix.core.model

import java.time.Instant

internal val pageId = PageId("page-1")
internal val projectId = ProjectId("project-1")
internal val panelId = PanelId("panel-1")
internal val guidesLayerId = LayerId("guides")
internal val inkLayerId = LayerId("ink")

internal fun testPage(): ComicPage {
    val panel = Panel(
        id = panelId,
        frame = RectPt(x = 10f, y = 20f, width = 200f, height = 150f),
        z = 0,
        readingOrder = 0,
        scene = PanelScene(
            view = SceneView(originXpt = 5f, originYpt = 6f, scale = 2f),
            layers = listOf(
                SceneLayer(
                    id = guidesLayerId,
                    name = "Guides",
                    kind = LayerKind.GUIDES,
                    z = 0,
                    exportable = false
                ),
                SceneLayer(
                    id = inkLayerId,
                    name = "Ink",
                    kind = LayerKind.INK,
                    z = 1
                )
            )
        )
    )
    return ComicPage(
        id = pageId,
        projectId = projectId,
        position = 0,
        spec = PageSpec.A4Portrait,
        panels = listOf(panel)
    )
}

internal fun testStroke(id: String = "stroke-1", z: Int = 0, locked: Boolean = false): InkStroke = InkStroke(
    id = ItemId(id),
    z = z,
    bounds = RectPt(20f, 30f, 40f, 10f),
    locked = locked,
    input = StrokePayload.of(byteArrayOf(1, 2, 3)),
    brush = BrushSpec(),
    createdAt = Instant.parse("2026-12-12T00:00:00Z")
)

internal fun testScaffold(id: String = "scaffold-1", z: Int = 0): ScaffoldBlock = ScaffoldBlock(
    id = ItemId(id),
    z = z,
    bounds = RectPt(0f, 0f, 100f, 120f),
    spec = ScaffoldSpec.LoomisHead()
)
