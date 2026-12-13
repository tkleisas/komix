package dev.komix.app.render

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.ink.brush.InputToolType
import androidx.ink.storage.encode
import androidx.ink.strokes.MutableStrokeInputBatch
import dev.komix.app.ink.InkAdapter
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.NewInkStroke
import dev.komix.core.model.PageId
import dev.komix.core.model.PageSpec
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.ProjectId
import dev.komix.core.model.RectPt
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.StrokePayload
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import dev.komix.render.PageSceneCache
import java.io.ByteArrayOutputStream
import java.time.Instant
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

    @Test
    fun thousandStrokePageRendersUnderBudget() {
        val page = strokePage(1_000)
        val bitmap = Bitmap.createBitmap(600, 850, Bitmap.Config.ARGB_8888)
        val elapsed = measureTimeMillis {
            PageRenderer.draw(
                canvas = Canvas(bitmap),
                page = page,
                view = PageRenderView(scale = 1f, offsetX = 0f, offsetY = 0f, showGuides = false)
            )
        }
        bitmap.recycle()

        assertTrue("1,000-stroke page render took ${elapsed}ms", elapsed < 15_000)
    }

    @Test
    fun committedStrokeRenderLatencyStaysInteractive() {
        var page = strokePage(200)
        val bitmap = Bitmap.createBitmap(600, 850, Bitmap.Config.ARGB_8888)
        val view = PageRenderView(scale = 1f, offsetX = 0f, offsetY = 0f)
        val iterations = 20
        val elapsed = measureTimeMillis {
            repeat(iterations) { index ->
                val panel = page.panels.first()
                val layer = requireNotNull(panel.scene.layers.first())
                val stroke = encodedStroke(
                    id = "edit-$index",
                    z = layer.items.size,
                    x = 5f + index,
                    y = 200f + index
                )
                page = page.mapPanel(panel.id) {
                    it.withLayerItems(layer.id, layer.items + stroke)
                }
                PageRenderer.draw(Canvas(bitmap), page, view)
            }
        }
        bitmap.recycle()
        val average = elapsed.toDouble() / iterations
        assertTrue("Committed stroke render averaged ${average}ms", average < 250.0)
    }

    @Test
    fun cachedPageReplayStaysUnderBudget() {
        val page = strokePage(500)
        val bitmap = Bitmap.createBitmap(600, 850, Bitmap.Config.ARGB_8888)
        val view = PageRenderView(scale = 1f, offsetX = 0f, offsetY = 0f)
        PageSceneCache.clear()
        PageSceneCache.draw(Canvas(bitmap), page, view)
        val iterations = 10
        val elapsed = measureTimeMillis {
            repeat(iterations) {
                PageSceneCache.draw(Canvas(bitmap), page, view)
            }
        }
        bitmap.recycle()
        val average = elapsed.toDouble() / iterations
        assertTrue("Cached page replay averaged ${average}ms", average < 100.0)
        assertTrue(PageSceneCache.hits >= iterations)
        PageSceneCache.clear()
    }

    private fun strokePage(count: Int): ComicPage {
        val strokes = (0 until count).map { index ->
            encodedStroke(
                id = "stroke-$index",
                z = index,
                x = 2f + (index % 20) * 1.2f,
                y = 2f + (index / 20) * 16f
            )
        }
        val inkLayer = SceneLayer(
            id = LayerId("ink-strokes"),
            name = "Ink",
            kind = LayerKind.INK,
            z = 0,
            items = strokes
        )
        return ComicPage(
            id = PageId("stroke-page"),
            projectId = ProjectId("performance-project"),
            position = 0,
            spec = PageSpec(595f, 842f),
            panels = listOf(
                Panel(
                    id = PanelId("stroke-panel"),
                    frame = RectPt(0f, 0f, 595f, 842f),
                    z = 0,
                    readingOrder = 0,
                    scene = PanelScene(layers = listOf(inkLayer))
                )
            )
        )
    }

    private fun encodedStroke(id: String, z: Int, x: Float, y: Float): InkStroke {
        val batch = MutableStrokeInputBatch()
        batch.add(InputToolType.STYLUS, x, y, 0L, 0f, 1f, 0f, 0f)
        batch.add(InputToolType.STYLUS, x + 18f, y + 4f, 8L, 0f, 1f, 0f, 0f)
        val output = ByteArrayOutputStream()
        batch.encode(output)
        val payload = StrokePayload.of(output.toByteArray())
        val brush = BrushSpec(sizePt = 1.5f)
        return InkStroke(
            id = ItemId(id),
            z = z,
            bounds = InkAdapter.boundsOf(NewInkStroke(payload, brush)),
            input = payload,
            brush = brush,
            createdAt = Instant.parse("2026-12-14T00:00:00Z")
        )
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
