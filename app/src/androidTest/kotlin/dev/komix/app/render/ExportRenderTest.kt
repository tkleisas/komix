package dev.komix.app.render

import android.graphics.Bitmap
import android.graphics.Canvas
import dev.komix.app.data.SampleDocument
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.ToneFill
import dev.komix.core.model.ToneKind
import dev.komix.core.model.ToneSpec
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Test

class ExportRenderTest {
    private val exportScale = 2f

    @Test
    fun flatColourFillAppearsInExportRendering() {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val colourLayer = requireNotNull(panel.scene.layerOfKind(LayerKind.COLOUR))
        val colour = 0xFFCC2222.toInt()
        val fill = ColorFill(
            id = ItemId("export-colour"),
            z = 0,
            bounds = panel.visibleSceneBounds(),
            colorArgb = colour
        )
        val filled = page.mapPanel(panel.id) { it.withLayerItems(colourLayer.id, listOf(fill)) }

        assertEquals(colour, centrePixel(filled))
    }

    @Test
    fun solidToneFillAppearsAboveColourInExportRendering() {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val toneLayer = requireNotNull(panel.scene.layerOfKind(LayerKind.TONE))
        val toneColor = 0xFF3366AA.toInt()
        val fill = ToneFill(
            id = ItemId("export-tone"),
            z = 0,
            bounds = panel.visibleSceneBounds(),
            tone = ToneSpec(kind = ToneKind.SOLID, foregroundArgb = toneColor, coverage = 1f)
        )
        val toned = page.mapPanel(panel.id) { it.withLayerItems(toneLayer.id, listOf(fill)) }

        assertEquals(toneColor, centrePixel(toned))
    }

    private fun centrePixel(page: ComicPage): Int = render(page).let { bitmap ->
        val panel = page.panels.first()
        bitmap.getPixel(
            (panel.frame.centerX * exportScale).roundToInt(),
            (panel.frame.centerY * exportScale).roundToInt()
        )
    }

    private fun render(page: ComicPage): Bitmap {
        val width = (page.spec.widthPt * exportScale).roundToInt()
        val height = (page.spec.heightPt * exportScale).roundToInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        PageRenderer.draw(
            canvas = Canvas(bitmap),
            page = page,
            view = PageRenderView(scale = exportScale, offsetX = 0f, offsetY = 0f, showGuides = false)
        )
        return bitmap
    }
}
