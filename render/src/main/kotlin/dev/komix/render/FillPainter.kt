package dev.komix.render

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import dev.komix.core.model.ColorFill
import dev.komix.core.model.FillBlendMode
import dev.komix.core.model.FillShape
import dev.komix.core.model.RectPt
import dev.komix.core.model.ToneFill
import kotlin.math.roundToInt

private const val ALPHA_MAX = 255f

/** Draws flat colour fills and delegates procedural tone to [TonePainter]. */
object FillPainter {
    fun drawColor(canvas: Canvas, fill: ColorFill) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fill.colorArgb
            alpha = (fill.opacity * ALPHA_MAX).roundToInt()
            applyFillBlend(fill.blendMode)
            if (fill.featherPt > 0f) {
                maskFilter = BlurMaskFilter(fill.featherPt, BlurMaskFilter.Blur.NORMAL)
            }
        }
        when (val shape = fill.shape) {
            is FillShape.Mask -> drawMasked(canvas, fill.bounds, shape, fill.expandPt, fill.featherPt) {
                canvas.drawRect(fill.bounds.toRectF(), paint)
            }

            else -> canvas.drawPath(expandedPath(shape, fill.bounds, fill.expandPt), paint)
        }
    }

    fun drawTone(canvas: Canvas, fill: ToneFill, pattern: TonePatternTransform = TonePatternTransform()) {
        when (val shape = fill.shape) {
            is FillShape.Mask -> drawMasked(canvas, fill.bounds, shape, fill.expandPt, fill.featherPt) {
                TonePainter.draw(canvas, fill, pattern)
            }

            else -> {
                canvas.save()
                canvas.clipPath(expandedPath(shape, fill.bounds, fill.expandPt))
                TonePainter.draw(canvas, fill, pattern)
                canvas.restore()
            }
        }
    }

    private fun drawMasked(
        canvas: Canvas,
        bounds: RectPt,
        shape: FillShape.Mask,
        expandPt: Float,
        featherPt: Float,
        content: () -> Unit
    ) {
        canvas.saveLayer(bounds.toRectF(), null)
        content()
        fillMask(canvas, bounds, shape, expandPt, featherPt)
        canvas.restore()
    }

    private fun fillMask(canvas: Canvas, bounds: RectPt, shape: FillShape.Mask, expandPt: Float, featherPt: Float) {
        val mask = FillMaskCache.bitmap(shape.pngBase64) ?: return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            isFilterBitmap = true
            if (featherPt > 0f) {
                maskFilter = BlurMaskFilter(featherPt, BlurMaskFilter.Blur.NORMAL)
            }
        }
        val destination = bounds.toRectF().apply { inset(-expandPt, -expandPt) }
        canvas.drawBitmap(mask, null, destination, paint)
    }

    private fun expandedPath(shape: FillShape, bounds: RectPt, expandPt: Float): Path {
        val base = shapePath(shape, bounds)
        if (expandPt <= 0f) return base
        val stroke = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = expandPt * 2f
            strokeJoin = Paint.Join.ROUND
        }
        val expanded = Path()
        stroke.getFillPath(base, expanded)
        expanded.op(base, Path.Op.UNION)
        return expanded
    }

    internal fun shapePath(shape: FillShape, bounds: RectPt): Path = Path().apply {
        when (shape) {
            FillShape.Bounds -> addRect(bounds.x, bounds.y, bounds.right, bounds.bottom, Path.Direction.CW)
            is FillShape.Polygon -> addPolygon(shape)
            is FillShape.Mask -> Unit
        }
    }

    private fun Path.addPolygon(shape: FillShape.Polygon) {
        val first = shape.points.first()
        moveTo(first.x, first.y)
        shape.points.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
}

internal fun Paint.applyFillBlend(mode: FillBlendMode) {
    xfermode = when (mode) {
        FillBlendMode.NORMAL -> null
        FillBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        FillBlendMode.SCREEN -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
    }
}

internal fun RectPt.toRectF(): RectF = RectF(x, y, right, bottom)
