package dev.komix.app.export

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.komix.app.data.SampleDocument
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import org.junit.Assert.assertEquals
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
