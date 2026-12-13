package dev.komix.app.export

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.komix.app.data.SampleDocument
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.RectPt
import dev.komix.core.model.SceneLayer
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageExporterTest {
    @Test
    fun pngUsesThePhysicalPageAtTheRequestedDpi() {
        val page = SampleDocument.create()
        val bitmap = PageExporter.renderPng(page, dpi = 300)
        try {
            assertEquals(ceil(page.spec.widthPt * 300f / 72f).toInt(), bitmap.width)
            assertEquals(ceil(page.spec.heightPt * 300f / 72f).toInt(), bitmap.height)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun pngExcludesConstructionGuides() {
        val page = SampleDocument.create()
        val scale = 300f / 72f
        val firstPanel = page.panels.minBy { it.readingOrder }
        val x = (firstPanel.frame.centerX * scale).toInt()
        val y = (firstPanel.frame.centerY * scale).toInt()
        val bitmap = PageExporter.renderPng(page, dpi = 300)
        try {
            val pixel = bitmap.getPixel(x, y)
            val red = (pixel shr 16) and 0xFF
            val green = (pixel shr 8) and 0xFF
            val blue = pixel and 0xFF
            assertTrue("Exported page should be white where a guide was", red > 240)
            assertTrue("Exported page should be white where a guide was", green > 240)
            assertTrue("Exported page should be white where a guide was", blue > 240)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun pdfIsAValidPdfDocument() {
        val bytes = PageExporter.renderPdf(SampleDocument.create())

        assertTrue("PDF size=${bytes.size}", bytes.size > 100)
        assertEquals("%PDF", String(bytes, 0, 4, Charsets.US_ASCII))
    }

    @Test
    fun pdfPrintOptionsAddBleedAndCropMarks() {
        val page = SampleDocument.create()
        val plain = PageExporter.renderPdf(page)
        val print = PageExporter.renderPdf(
            page,
            PdfExportOptions(bleedPt = 9f, cropMarks = true)
        )

        assertTrue("Print PDF should be larger than the plain PDF", print.size > plain.size)
        assertEquals("%PDF", String(print, 0, 4, Charsets.US_ASCII))
    }

    @Test
    fun pdfMarginAndBleedExpandThePhysicalPage() {
        val page = SampleDocument.create()
        val options = PdfExportOptions(bleedPt = 9f, marginPt = 12f, cropMarks = true)

        val (width, height) = PageExporter.pdfSize(page, options)

        assertEquals(ceil(page.spec.widthPt + 42f).toInt(), width)
        assertEquals(ceil(page.spec.heightPt + 42f).toInt(), height)
        val bytes = PageExporter.renderPdf(page, options)
        assertEquals("%PDF", String(bytes, 0, 4, Charsets.US_ASCII))
    }

    @Test
    fun pdfTextUsesOutlinesWithoutEmbeddedFontFiles() {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val bubble = BubbleBlock(
            id = ItemId("pdf-bubble"),
            z = 0,
            bounds = RectPt(80f, 80f, 180f, 90f),
            kind = BubbleKind.SPEECH,
            text = "OUTLINED"
        )
        val withBubble = page.copy(
            pageLayers = listOf(
                SceneLayer(
                    id = LayerId("pdf-lettering"),
                    name = "Lettering",
                    kind = LayerKind.LETTERING,
                    z = 0,
                    items = listOf(bubble)
                )
            )
        )

        val bytes = PageExporter.renderPdf(withBubble)

        assertTrue(bytes.size > 100)
        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("/FontFile"))
        assertEquals("%PDF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals(panel.id, page.panels.first().id)
    }

    @Test
    fun pngCanBeWrittenToAStream() {
        val output = ByteArrayOutputStream()
        PageExporter.writePng(SampleDocument.create(), output, dpi = 72)
        val bytes = output.toByteArray()

        assertTrue(bytes.size > 8)
        assertEquals(0x89, bytes[0].toInt() and 0xFF)
        assertEquals('P'.code, bytes[1].toInt() and 0xFF)
        assertEquals('N'.code, bytes[2].toInt() and 0xFF)
        assertEquals('G'.code, bytes[3].toInt() and 0xFF)
    }
}
