package dev.komix.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.LruCache
import dev.komix.core.model.ReferenceImageBlock
import java.util.Base64
import kotlin.math.max
import kotlin.math.roundToInt

/** Downsampled, cached rendering for non-exporting reference images. */
object ReferenceImagePainter {
    private const val MAX_DIMENSION_PX = 2048
    private const val MAX_SOURCE_PIXELS = 40_000_000L
    private const val ALPHA_MAX = 255f
    private const val CACHE_SIZE = 8
    private val cache = LruCache<String, Bitmap>(CACHE_SIZE)

    fun register(id: String, bitmap: Bitmap) {
        cache.put(id, bitmap)
    }

    fun draw(canvas: Canvas, item: ReferenceImageBlock) {
        val bitmap = cache.get(item.id.value) ?: runCatching { decode(item.encodedImage) }
            .getOrNull()
            ?.also { register(item.id.value, it) }
            ?: return
        val bounds = item.bounds
        val destination = RectF(-bounds.width / 2f, -bounds.height / 2f, bounds.width / 2f, bounds.height / 2f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (item.opacity * ALPHA_MAX).roundToInt()
        }
        canvas.save()
        canvas.translate(bounds.centerX, bounds.centerY)
        canvas.rotate(item.rotationDegrees)
        canvas.scale(if (item.flipX) -1f else 1f, if (item.flipY) -1f else 1f)
        canvas.drawBitmap(bitmap, null, destination, paint)
        canvas.restore()
    }

    fun decode(encodedImage: String): Bitmap {
        val bytes = Base64.getDecoder().decode(encodedImage)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unsupported reference image" }
        require(bounds.outWidth.toLong() * bounds.outHeight.toLong() <= MAX_SOURCE_PIXELS) {
            "Reference image has too many pixels"
        }
        var sampleSize = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= MAX_DIMENSION_PX) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)) {
            "Could not decode reference image"
        }
    }
}
