package dev.komix.core.model

import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertTrue

class PerformanceBenchmarkTest {
    private val budgetMs = 10_000L

    @Test
    fun `two hundred panels with a thousand items validate under budget`() {
        val elapsed = measureTimeMillis { performanceProject() }

        assertTrue(elapsed < budgetMs, "200-panel project took ${elapsed}ms")
    }

    private fun performanceProject(): ComicProject {
        val panels = (0 until 200).map { index ->
            val frame = RectPt(
                x = (index % 20) * 25f,
                y = (index / 20) * 70f,
                width = 24f,
                height = 68f
            )
            val items = (0 until 5).map { itemIndex ->
                ColorFill(
                    id = ItemId("fill-$index-$itemIndex"),
                    z = itemIndex,
                    bounds = RectPt(1f, 1f, 20f, 20f),
                    colorArgb = 0xFF336699.toInt()
                )
            }
            Panel(
                id = PanelId("panel-$index"),
                frame = frame,
                z = index,
                readingOrder = index,
                scene = PanelScene(
                    layers = listOf(
                        SceneLayer(
                            id = LayerId("colour-$index"),
                            name = "Colour",
                            kind = LayerKind.COLOUR,
                            z = 0,
                            items = items
                        )
                    )
                )
            )
        }
        return ComicProject(
            id = ProjectId("performance"),
            title = "Performance",
            pages = listOf(
                ComicPage(
                    id = PageId("page"),
                    projectId = ProjectId("performance"),
                    position = 0,
                    spec = PageSpec.A4Portrait,
                    panels = panels
                )
            )
        )
    }

    @Test
    fun `one thousand stroke scene validates under budget`() {
        val elapsed = measureTimeMillis {
            val strokes = (0 until 1_000).map { index ->
                InkStroke(
                    id = ItemId("stroke-$index"),
                    z = index,
                    bounds = RectPt(10f, 10f, 20f, 20f),
                    input = StrokePayload.of(byteArrayOf(1, 2, 3, 4)),
                    brush = BrushSpec(),
                    createdAt = java.time.Instant.EPOCH
                )
            }
            SceneLayer(
                id = LayerId("ink"),
                name = "Ink",
                kind = LayerKind.INK,
                z = 0,
                items = strokes
            )
        }

        assertTrue(elapsed < budgetMs, "1,000-stroke layer took ${elapsed}ms")
    }
}
