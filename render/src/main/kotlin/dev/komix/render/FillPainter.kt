package dev.komix.render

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
        }
        canvas.drawPath(shapePath(fill.shape, fill.bounds), paint)
    }

    fun drawTone(canvas: Canvas, fill: ToneFill) {
        canvas.save()
        canvas.clipPath(shapePath(fill.shape, fill.bounds))
        TonePainter.draw(canvas, fill)
        canvas.restore()
    }

    internal fun shapePath(shape: FillShape, bounds: RectPt): Path = Path().apply {
        when (shape) {
            FillShape.Bounds -> addRect(bounds.x, bounds.y, bounds.right, bounds.bottom, Path.Direction.CW)
            is FillShape.Polygon -> addPolygon(shape)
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
