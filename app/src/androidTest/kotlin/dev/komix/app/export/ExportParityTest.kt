package dev.komix.app.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.komix.app.data.SampleDocument
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExportParityTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun pngExportMatchesTheSharedRenderer() {
        val page = SampleDocument.create()
        val exported = PageExporter.renderPng(page, dpi = 72)
        val direct = Bitmap.createBitmap(exported.width, exported.height, Bitmap.Config.ARGB_8888)
        try {
            PageRenderer.draw(
                canvas = Canvas(direct),
                page = page,
                view = PageRenderView(scale = 1f, offsetX = 0f, offsetY = 0f)
            )
            val difference = averageDifference(exported, direct)
            assertTrue("PNG/direct average difference was $difference", difference < 1.0)
        } finally {
            exported.recycle()
            direct.recycle()
        }
    }

    @Test
    fun pdfExportMatchesTheSharedRendererWithinRasterTolerance() {
        val page = SampleDocument.create()
        val file = File(context.cacheDir, "export-parity.pdf")
        file.writeBytes(PageExporter.renderPdf(page))
        val direct = Bitmap.createBitmap(
            page.spec.widthPt.toInt(),
            page.spec.heightPt.toInt(),
            Bitmap.Config.ARGB_8888
        )
        try {
            PageRenderer.draw(
                canvas = Canvas(direct),
                page = page,
                view = PageRenderView(scale = 1f, offsetX = 0f, offsetY = 0f)
            )
            val rendered = renderPdfFirstPage(file, direct.width, direct.height)
            try {
                val difference = averageDifference(direct, rendered)
                assertTrue("PDF/direct average difference was $difference", difference < 25.0)
            } finally {
                rendered.recycle()
            }
        } finally {
            direct.recycle()
            file.delete()
        }
    }

    private fun renderPdfFirstPage(file: File, width: Int, height: Int): Bitmap {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return PdfRenderer(descriptor).use { renderer ->
            renderer.openPage(0).use { page ->
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(
                    bitmap,
                    null,
                    null,
                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                )
                bitmap
            }
        }
    }

    private fun averageDifference(first: Bitmap, second: Bitmap): Double {
        var total = 0L
        var samples = 0
        var x = 0
        while (x < minOf(first.width, second.width)) {
            var y = 0
            while (y < minOf(first.height, second.height)) {
                val a = first.getPixel(x, y)
                val b = second.getPixel(x, y)
                total += abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF))
                total += abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF))
                total += abs((a and 0xFF) - (b and 0xFF))
                samples += 3
                y += 8
            }
            x += 8
        }
        return total.toDouble() / samples.coerceAtLeast(1)
    }
}
