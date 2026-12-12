package dev.komix.app.export

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import dev.komix.core.model.ComicPage
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import kotlin.math.ceil

/** Renders pages through the shared compositor and writes PNG/PDF output. */
object PageExporter {
    const val DEFAULT_DPI = 300
    private const val POINTS_PER_INCH = 72f
    private const val PNG_QUALITY_PERCENT = 100

    fun renderPng(page: ComicPage, dpi: Int = DEFAULT_DPI): Bitmap {
        require(dpi > 0) { "Export DPI must be positive" }
        val scale = dpi / POINTS_PER_INCH
        val width = ceil(page.spec.widthPt * scale).toInt().coerceAtLeast(1)
        val height = ceil(page.spec.heightPt * scale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        PageRenderer.draw(
            canvas = Canvas(bitmap),
            page = page,
            view = PageRenderView(
                scale = scale,
                offsetX = 0f,
                offsetY = 0f,
                showGuides = false,
                activePanelId = null
            )
        )
        return bitmap
    }

    fun writePng(page: ComicPage, output: OutputStream, dpi: Int = DEFAULT_DPI) {
        val bitmap = renderPng(page, dpi)
        try {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY_PERCENT, output)) {
                "PNG compression failed"
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun writePng(resolver: ContentResolver, uri: Uri, page: ComicPage) {
        val output = requireNotNull(resolver.openOutputStream(uri)) {
            "Could not open the PNG destination"
        }
        output.use { writePng(page, it) }
    }

    fun renderPdf(page: ComicPage): ByteArray {
        val document = PdfDocument()
        try {
            val info = PdfDocument.PageInfo.Builder(
                page.spec.widthPt.toInt(),
                page.spec.heightPt.toInt(),
                1
            ).create()
            val pdfPage = document.startPage(info)
            PageRenderer.draw(
                canvas = pdfPage.canvas,
                page = page,
                view = PageRenderView(
                    scale = 1f,
                    offsetX = 0f,
                    offsetY = 0f,
                    showGuides = false,
                    activePanelId = null
                )
            )
            document.finishPage(pdfPage)
            val output = ByteArrayOutputStream()
            document.writeTo(output)
            return output.toByteArray()
        } finally {
            document.close()
        }
    }

    fun writePdf(resolver: ContentResolver, uri: Uri, page: ComicPage) {
        val output = requireNotNull(resolver.openOutputStream(uri)) {
            "Could not open the PDF destination"
        }
        output.use { it.write(renderPdf(page)) }
    }
}
