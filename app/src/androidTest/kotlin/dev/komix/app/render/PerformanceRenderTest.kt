package dev.komix.app.render

import android.graphics.Bitmap
import android.graphics.Canvas
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageId
import dev.komix.core.model.PageSpec
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.ProjectId
import dev.komix.core.model.RectPt
import dev.komix.core.model.SceneLayer
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import kotlin.system.measureTimeMillis
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceRenderTest {
    @Test
    fun thousandItemPageRendersUnderBudget() {
        val page = performancePage()
        val bitmap = Bitmap.createBitmap(600, 850, Bitmap.Config.ARGB_8888)
        val elapsed = measureTimeMillis {
            PageRenderer.draw(
                canvas = Canvas(bitmap),
                page = page,
                view = PageRenderView(scale = 1f, offsetX = 0f, offsetY = 0f, showGuides = false)
            )
        }
        bitmap.recycle()

        assertTrue("1,000-item page render took ${elapsed}ms", elapsed < 10_000)
    }

    private fun performancePage(): ComicPage {
        val panels = (0 until 200).map { index ->
            val frame = RectPt(
                x = (index % 20) * 29f,
                y = (index / 20) * 80f,
                width = 28f,
                height = 78f
            )
            val fills = (0 until 5).map { itemIndex ->
                ColorFill(
                    id = ItemId("fill-$index-$itemIndex"),
                    z = itemIndex,
                    bounds = RectPt(1f, 1f, 24f, 24f),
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
                            items = fills
                        )
                    )
                )
            )
        }
        return ComicPage(
            id = PageId("performance-page"),
            projectId = ProjectId("performance-project"),
            position = 0,
            spec = PageSpec(595f, 842f),
            panels = panels
        )
    }
}
