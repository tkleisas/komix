package dev.komix.render

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import dev.komix.core.model.ToneFill
import dev.komix.core.model.ToneGradient
import dev.komix.core.model.ToneKind
import dev.komix.core.model.ToneSpec
import java.util.Random
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val ALPHA_MAX = 255f
private const val OPAQUE = 255
private const val POINTS_PER_INCH = 72f
private const val DOT_GAIN_SCALE = 0.5f

/** Renders a [ToneFill] as a repeating procedural screen. */
object TonePainter {
    fun draw(canvas: Canvas, fill: ToneFill, pattern: TonePatternTransform = TonePatternTransform()) {
        val gradient = fill.tone.gradient
        if (gradient == null) {
            drawContent(canvas, fill, pattern)
        } else {
            canvas.saveLayer(fill.bounds.toRectF(), null)
            drawContent(canvas, fill, pattern)
            drawGradientMask(canvas, fill)
            canvas.restore()
        }
    }

    private fun drawContent(canvas: Canvas, fill: ToneFill, pattern: TonePatternTransform) {
        val tone = fill.tone
        tone.backgroundArgb?.let { background ->
            val paint = Paint().apply {
                color = background
                alpha = (fill.opacity * ALPHA_MAX).roundToInt()
            }
            canvas.drawRect(fill.bounds.toRectF(), paint)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tone.foregroundArgb
            alpha = (fill.opacity * Color.alpha(tone.foregroundArgb)).roundToInt()
            applyFillBlend(fill.blendMode)
        }
        if (tone.kind == ToneKind.SOLID) {
            canvas.drawRect(fill.bounds.toRectF(), paint)
            return
        }
        val cellPt = POINTS_PER_INCH / tone.frequencyLpi.coerceAtLeast(1f) * pattern.scale
        val shader = BitmapShader(
            ToneTileFactory.tile(tone),
            Shader.TileMode.REPEAT,
            Shader.TileMode.REPEAT
        ).apply {
            setLocalMatrix(
                Matrix().apply {
                    setScale(cellPt / ToneTileFactory.TILE_PX, cellPt / ToneTileFactory.TILE_PX)
                    postRotate(tone.angleDegrees)
                    postTranslate(pattern.offsetX, pattern.offsetY)
                }
            )
        }
        paint.shader = shader
        canvas.drawRect(fill.bounds.toRectF(), paint)
    }

    private fun drawGradientMask(canvas: Canvas, fill: ToneFill) {
        val gradient = requireNotNull(fill.tone.gradient)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = gradientShader(fill.bounds, gradient)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        canvas.drawRect(fill.bounds.toRectF(), paint)
    }

    private fun gradientShader(bounds: dev.komix.core.model.RectPt, gradient: ToneGradient): Shader {
        val startAlpha = (gradient.start * ALPHA_MAX).roundToInt()
        val endAlpha = (gradient.end * ALPHA_MAX).roundToInt()
        val colors = intArrayOf(
            Color.argb(startAlpha, OPAQUE, OPAQUE, OPAQUE),
            Color.argb(endAlpha, OPAQUE, OPAQUE, OPAQUE)
        )
        if (gradient.radial) {
            val radius = maxOf(bounds.width, bounds.height) / 2f
            return RadialGradient(bounds.centerX, bounds.centerY, radius, colors, null, Shader.TileMode.CLAMP)
        }
        val radians = Math.toRadians(gradient.angleDegrees.toDouble())
        val dx = cos(radians).toFloat() * bounds.width / 2f
        val dy = sin(radians).toFloat() * bounds.height / 2f
        return LinearGradient(
            bounds.centerX - dx,
            bounds.centerY - dy,
            bounds.centerX + dx,
            bounds.centerY + dy,
            colors,
            null,
            Shader.TileMode.CLAMP
        )
    }
}

/** Builds and caches small repeating tone tiles. */
private object ToneTileFactory {
    const val TILE_PX = 64
    private const val TILE_HALF = TILE_PX / 2f
    private const val MAX_DOT_RADIUS = TILE_HALF - 0.5f
    private const val CACHE_SIZE = 16
    private const val NOISE_SEED = 0x4B4F4D49L
    private val cache = LinkedHashMap<ToneSpec, Bitmap>()

    fun tile(tone: ToneSpec): Bitmap {
        val key = tone.copy(gradient = null)
        cache[key]?.let { return it }
        if (cache.size >= CACHE_SIZE) {
            cache.remove(cache.keys.first())
        }
        return createTile(tone).also { cache[key] = it }
    }

    private fun createTile(tone: ToneSpec): Bitmap {
        val bitmap = Bitmap.createBitmap(TILE_PX, TILE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tone.foregroundArgb
            style = Paint.Style.FILL
        }
        when (tone.kind) {
            ToneKind.DOTS -> drawDot(canvas, paint, tone)

            ToneKind.LINES -> drawLine(canvas, paint, tone, vertical = false)

            ToneKind.CROSSHATCH -> {
                drawLine(canvas, paint, tone, vertical = false)
                drawLine(canvas, paint, tone, vertical = true)
            }

            ToneKind.NOISE -> drawNoise(canvas, tone)

            ToneKind.SOLID -> canvas.drawRect(0f, 0f, TILE_PX.toFloat(), TILE_PX.toFloat(), paint)
        }
        return bitmap
    }

    private fun drawDot(canvas: Canvas, paint: Paint, tone: ToneSpec) {
        val coverage = adjustedCoverage(tone)
        val radius = (TILE_HALF * sqrt(coverage / Math.PI.toFloat()))
            .coerceIn(0f, MAX_DOT_RADIUS)
        if (radius > 0f) canvas.drawCircle(TILE_HALF, TILE_HALF, radius, paint)
    }

    private fun drawLine(canvas: Canvas, paint: Paint, tone: ToneSpec, vertical: Boolean) {
        val width = (adjustedCoverage(tone) * TILE_PX).coerceIn(0f, TILE_PX.toFloat())
        if (width <= 0f) return
        if (vertical) {
            canvas.drawRect(TILE_HALF - width / 2f, 0f, TILE_HALF + width / 2f, TILE_PX.toFloat(), paint)
        } else {
            canvas.drawRect(0f, TILE_HALF - width / 2f, TILE_PX.toFloat(), TILE_HALF + width / 2f, paint)
        }
    }

    private fun drawNoise(canvas: Canvas, tone: ToneSpec) {
        val random = Random(NOISE_SEED)
        val paint = Paint().apply { color = tone.foregroundArgb }
        val coverage = adjustedCoverage(tone)
        repeat(TILE_PX * TILE_PX) { index ->
            if (random.nextFloat() < coverage) {
                val x = (index % TILE_PX).toFloat()
                val y = (index / TILE_PX).toFloat()
                canvas.drawRect(x, y, x + 1f, y + 1f, paint)
            }
        }
    }

    private fun adjustedCoverage(tone: ToneSpec): Float =
        (tone.coverage + tone.dotGain * DOT_GAIN_SCALE).coerceIn(0f, 1f)
}
