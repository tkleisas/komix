package dev.komix.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import dev.komix.core.model.ComicPage
import dev.komix.core.model.PanelId
import kotlin.math.ceil

/**
 * Reuses a rasterised page until the page object, view flags, or zoom bucket
 * changes. The cache is quantised upward so replaying at the current viewport
 * scale always downsamples rather than blurring.
 */
object PageSceneCache {
    private const val SCALE_STEP = 0.5f
    private const val MAX_CACHE_SCALE = 3f
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

    private var cachedPage: ComicPage? = null
    private var cachedFlags: ViewFlags? = null
    private var cachedScale: Float = 0f
    private var bitmap: Bitmap? = null

    var hits: Int = 0
        private set
    var misses: Int = 0
        private set

    @Suppress("ComplexCondition") // Cache-hit predicate is intentionally explicit.
    fun draw(canvas: Canvas, page: ComicPage, view: PageRenderView) {
        val flags = ViewFlags(view.showGuides, view.traceMode, view.activePanelId)
        val bucket = bucketFor(view.scale)
        val cached = bitmap
        val display = if (
            cachedPage === page &&
            cachedFlags == flags &&
            cachedScale == bucket &&
            cached != null
        ) {
            hits++
            cached
        } else {
            misses++
            render(page, view, bucket)
        }
        val destination = RectF(
            view.offsetX,
            view.offsetY,
            view.offsetX + page.spec.widthPt * view.scale,
            view.offsetY + page.spec.heightPt * view.scale
        )
        canvas.drawBitmap(display, null, destination, bitmapPaint)
        cachedPage = page
        cachedFlags = flags
        cachedScale = bucket
        bitmap = display
    }

    fun clear() {
        bitmap?.recycle()
        bitmap = null
        cachedPage = null
        cachedFlags = null
        cachedScale = 0f
        hits = 0
        misses = 0
    }

    private fun render(page: ComicPage, view: PageRenderView, scale: Float): Bitmap {
        val width = ceil(page.spec.widthPt * scale).toInt().coerceAtLeast(1)
        val height = ceil(page.spec.heightPt * scale).toInt().coerceAtLeast(1)
        bitmap?.recycle()
        val next = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        PageRenderer.draw(
            canvas = Canvas(next),
            page = page,
            view = view.copy(scale = scale, offsetX = 0f, offsetY = 0f)
        )
        bitmap = next
        return next
    }

    private fun bucketFor(scale: Float): Float {
        val quantised = ceil(scale / SCALE_STEP) * SCALE_STEP
        return quantised.coerceIn(SCALE_STEP, MAX_CACHE_SCALE)
    }

    private data class ViewFlags(val showGuides: Boolean, val traceMode: Boolean, val activePanelId: PanelId?)
}
