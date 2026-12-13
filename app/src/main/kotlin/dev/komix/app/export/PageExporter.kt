package dev.komix.app.export

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import dev.komix.core.model.ComicPage
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import kotlin.math.ceil

/** Print-oriented PDF options. Pixel DPI is controlled by the PNG path. */
data class PdfExportOptions(
    val includeGuides: Boolean = false,
    val bleedPt: Float = 0f,
    val cropMarks: Boolean = false,
    val marginPt: Float = 0f
) {
    init {
        require(bleedPt.isFinite() && bleedPt >= 0f) { "Bleed must be finite and non-negative" }
        require(marginPt.isFinite() && marginPt >= 0f) { "Margin must be finite and non-negative" }
    }
}

/** Renders pages through the shared compositor and writes PNG/PDF output. */
object PageExporter {
    const val DEFAULT_DPI = 300
    private const val POINTS_PER_INCH = 72f
    private const val PNG_QUALITY_PERCENT = 100
    private const val CROP_MARK_LENGTH_PT = 6f
    private const val CROP_MARK_INSET_PT = 2f
    private const val CROP_MARK_WIDTH_PT = 0.5f
    private const val CROP_MARK_COLOR = 0xFF000000.toInt()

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

    fun writePng(resolver: ContentResolver, uri: Uri, page: ComicPage, dpi: Int = DEFAULT_DPI) {
        val output = requireNotNull(resolver.openOutputStream(uri)) {
            "Could not open the PNG destination"
        }
        output.use { writePng(page, it, dpi) }
    }

    fun pdfSize(page: ComicPage, options: PdfExportOptions): Pair<Int, Int> {
        val border = options.bleedPt + options.marginPt
        return Pair(
            ceil(page.spec.widthPt + border * 2f).toInt().coerceAtLeast(1),
            ceil(page.spec.heightPt + border * 2f).toInt().coerceAtLeast(1)
        )
    }

    fun renderPdf(page: ComicPage, options: PdfExportOptions = PdfExportOptions()): ByteArray {
        val document = PdfDocument()
        try {
            val bleed = options.bleedPt
            val offset = bleed + options.marginPt
            val (width, height) = pdfSize(page, options)
            val info = PdfDocument.PageInfo.Builder(width, height, 1).create()
            val pdfPage = document.startPage(info)
            pdfPage.canvas.translate(offset, offset)
            PageRenderer.draw(
                canvas = pdfPage.canvas,
                page = page,
                view = PageRenderView(
                    scale = 1f,
                    offsetX = 0f,
                    offsetY = 0f,
                    showGuides = options.includeGuides,
                    activePanelId = null,
                    outlineText = true
                )
            )
            if (options.cropMarks && bleed >= CROP_MARK_LENGTH_PT + CROP_MARK_INSET_PT) {
                pdfPage.canvas.translate(-offset, -offset)
                drawCropMarks(pdfPage.canvas, page, offset)
            }
            document.finishPage(pdfPage)
            val output = ByteArrayOutputStream()
            document.writeTo(output)
            return output.toByteArray()
        } finally {
            document.close()
        }
    }

    fun writePdf(resolver: ContentResolver, uri: Uri, page: ComicPage, options: PdfExportOptions = PdfExportOptions()) {
        val output = requireNotNull(resolver.openOutputStream(uri)) {
            "Could not open the PDF destination"
        }
        output.use { it.write(renderPdf(page, options)) }
    }

    private fun drawCropMarks(canvas: Canvas, page: ComicPage, offset: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CROP_MARK_COLOR
            strokeWidth = CROP_MARK_WIDTH_PT
        }
        val left = offset
        val top = offset
        val right = offset + page.spec.widthPt
        val bottom = offset + page.spec.heightPt
        drawCornerMarks(canvas, paint, left, top, horizontalSign = -1f, verticalSign = -1f)
        drawCornerMarks(canvas, paint, right, top, horizontalSign = 1f, verticalSign = -1f)
        drawCornerMarks(canvas, paint, left, bottom, horizontalSign = -1f, verticalSign = 1f)
        drawCornerMarks(canvas, paint, right, bottom, horizontalSign = 1f, verticalSign = 1f)
    }

    private fun drawCornerMarks(
        canvas: Canvas,
        paint: Paint,
        x: Float,
        y: Float,
        horizontalSign: Float,
        verticalSign: Float
    ) {
        canvas.drawLine(
            x + horizontalSign * CROP_MARK_INSET_PT,
            y,
            x + horizontalSign * (CROP_MARK_INSET_PT + CROP_MARK_LENGTH_PT),
            y,
            paint
        )
        canvas.drawLine(
            x,
            y + verticalSign * CROP_MARK_INSET_PT,
            x,
            y + verticalSign * (CROP_MARK_INSET_PT + CROP_MARK_LENGTH_PT),
            paint
        )
    }
}
