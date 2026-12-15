@file:Suppress("TooManyFunctions") // One small draw helper per guide primitive.

package dev.komix.render

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldStyle
import dev.komix.scaffold.GuidePrimitive
import dev.komix.scaffold.GuideRole
import dev.komix.scaffold.ScaffoldDisplayList
import kotlin.math.roundToInt

/** Draws construction primitives in scene points. */
object ScaffoldPainter {
    private const val ALPHA_MAX = 255f
    private const val SILHOUETTE_WIDTH_FACTOR = 1.5f
    private const val CONSTRUCTION_ALPHA_FACTOR = 0.85f
    private const val LANDMARK_WIDTH_FACTOR = 0.85f
    private const val LANDMARK_ALPHA_FACTOR = 0.75f
    private const val MEASUREMENT_WIDTH_FACTOR = 0.7f
    private const val MEASUREMENT_ALPHA_FACTOR = 0.6f
    private const val DASH_LONG_PT = 4f
    private const val DASH_SHORT_PT = 3f
    private const val DASH_DOT_PT = 2f
    private const val FACE_ALPHA = 0.22f
    private const val FACE_MIN_BRIGHTNESS = 0.45f
    private const val FACE_STROKE_FACTOR = 0.55f

    fun draw(canvas: Canvas, displayList: ScaffoldDisplayList, style: ScaffoldStyle) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            color = style.colorArgb
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        displayList.primitives.forEach { primitive ->
            drawPrimitive(canvas, primitive, paint, style)
        }
    }

    private fun drawPrimitive(canvas: Canvas, primitive: GuidePrimitive, paint: Paint, style: ScaffoldStyle) {
        applyRole(paint, primitive.role, style)
        when (primitive) {
            is GuidePrimitive.Line -> drawLine(canvas, primitive, paint)

            is GuidePrimitive.Polyline -> canvas.drawPath(polylinePath(primitive), paint)

            is GuidePrimitive.Ellipse -> drawEllipse(canvas, primitive, paint)

            is GuidePrimitive.Arc -> {
                canvas.drawArc(
                    ovalOf(primitive.center, primitive.radiusX, primitive.radiusY),
                    primitive.startDegrees,
                    primitive.sweepDegrees,
                    false,
                    paint
                )
            }

            is GuidePrimitive.Crosshair -> drawCrosshair(canvas, primitive, paint)

            is GuidePrimitive.Face -> drawFace(canvas, primitive, paint, style)
        }
    }

    private fun drawLine(canvas: Canvas, line: GuidePrimitive.Line, paint: Paint) {
        canvas.drawLine(line.start.x, line.start.y, line.end.x, line.end.y, paint)
    }

    private fun drawEllipse(canvas: Canvas, ellipse: GuidePrimitive.Ellipse, paint: Paint) {
        canvas.save()
        canvas.rotate(ellipse.rotationDegrees, ellipse.center.x, ellipse.center.y)
        canvas.drawOval(ovalOf(ellipse.center, ellipse.radiusX, ellipse.radiusY), paint)
        canvas.restore()
    }

    private fun drawFace(canvas: Canvas, face: GuidePrimitive.Face, paint: Paint, style: ScaffoldStyle) {
        paint.style = Paint.Style.FILL_AND_STROKE
        paint.strokeWidth = style.lineWidthPt * FACE_STROKE_FACTOR
        paint.pathEffect = null
        val brightness = FACE_MIN_BRIGHTNESS + (1f - FACE_MIN_BRIGHTNESS) * face.shade
        paint.color = shade(style.colorArgb, brightness)
        paint.alpha = (style.opacity * FACE_ALPHA * ALPHA_MAX).roundToInt()
        canvas.drawPath(facePath(face), paint)
    }

    @Suppress("MagicNumber") // ARGB channel extraction.
    private fun shade(colorArgb: Int, factor: Float): Int {
        val red = (((colorArgb shr 16) and 0xFF) * factor).roundToInt().coerceIn(0, 0xFF)
        val green = (((colorArgb shr 8) and 0xFF) * factor).roundToInt().coerceIn(0, 0xFF)
        val blue = ((colorArgb and 0xFF) * factor).roundToInt().coerceIn(0, 0xFF)
        return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
    }

    private fun facePath(face: GuidePrimitive.Face): Path = Path().apply {
        val first = face.points.first()
        moveTo(first.x, first.y)
        face.points.drop(1).forEach { point -> lineTo(point.x, point.y) }
        close()
    }

    private fun drawCrosshair(canvas: Canvas, crosshair: GuidePrimitive.Crosshair, paint: Paint) {
        val half = crosshair.size / 2f
        canvas.drawLine(
            crosshair.center.x - half,
            crosshair.center.y,
            crosshair.center.x + half,
            crosshair.center.y,
            paint
        )
        canvas.drawLine(
            crosshair.center.x,
            crosshair.center.y - half,
            crosshair.center.x,
            crosshair.center.y + half,
            paint
        )
    }

    private fun applyRole(paint: Paint, role: GuideRole, style: ScaffoldStyle) {
        val opacity = (style.opacity.coerceIn(0f, 1f) * ALPHA_MAX).roundToInt()
        when (role) {
            GuideRole.SILHOUETTE -> {
                paint.strokeWidth = style.lineWidthPt * SILHOUETTE_WIDTH_FACTOR
                paint.alpha = opacity
                paint.pathEffect = null
            }

            GuideRole.CONSTRUCTION -> {
                paint.strokeWidth = style.lineWidthPt
                paint.alpha = (opacity * CONSTRUCTION_ALPHA_FACTOR).roundToInt()
                paint.pathEffect = null
            }

            GuideRole.LANDMARK -> {
                paint.strokeWidth = style.lineWidthPt * LANDMARK_WIDTH_FACTOR
                paint.alpha = (opacity * LANDMARK_ALPHA_FACTOR).roundToInt()
                paint.pathEffect = DashPathEffect(
                    floatArrayOf(DASH_LONG_PT, DASH_SHORT_PT),
                    0f
                )
            }

            GuideRole.MEASUREMENT -> {
                paint.strokeWidth = style.lineWidthPt * MEASUREMENT_WIDTH_FACTOR
                paint.alpha = (opacity * MEASUREMENT_ALPHA_FACTOR).roundToInt()
                paint.pathEffect = DashPathEffect(
                    floatArrayOf(DASH_DOT_PT, DASH_LONG_PT),
                    0f
                )
            }
        }
    }

    private fun polylinePath(polyline: GuidePrimitive.Polyline): Path = Path().apply {
        val first = polyline.points.first()
        moveTo(first.x, first.y)
        polyline.points.drop(1).forEach { point -> lineTo(point.x, point.y) }
        if (polyline.closed) close()
    }

    private fun ovalOf(center: Point, radiusX: Float, radiusY: Float): RectF = RectF(
        center.x - radiusX,
        center.y - radiusY,
        center.x + radiusX,
        center.y + radiusY
    )
}
