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
    private const val FACE_SHADE_BUCKETS = 8
    private const val MAX_BATCHED_DISPLAYS = 16
    private const val CACHE_INITIAL_CAPACITY = 16
    private const val CACHE_LOAD_FACTOR = 0.75f

    private val batchCache = object : LinkedHashMap<IdentityKey, BatchedDisplay>(
        CACHE_INITIAL_CAPACITY,
        CACHE_LOAD_FACTOR,
        true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<IdentityKey, BatchedDisplay>?): Boolean =
            size > MAX_BATCHED_DISPLAYS
    }

    fun draw(canvas: Canvas, displayList: ScaffoldDisplayList, style: ScaffoldStyle) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            color = style.colorArgb
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        batched(displayList).operations.forEach { operation ->
            operation.draw(canvas, paint, style)
        }
    }

    private fun batched(displayList: ScaffoldDisplayList): BatchedDisplay {
        val key = IdentityKey(displayList)
        synchronized(batchCache) {
            batchCache[key]?.let { return it }
        }
        val built = buildBatchedDisplay(displayList)
        synchronized(batchCache) {
            batchCache[key] = built
        }
        return built
    }

    private fun buildBatchedDisplay(displayList: ScaffoldDisplayList): BatchedDisplay {
        val operations = mutableListOf<BatchedOperation>()
        val pendingFaces = mutableListOf<GuidePrimitive.Face>()

        fun flushFaces() {
            if (pendingFaces.isEmpty()) return
            operations += buildFaceBatches(pendingFaces)
            pendingFaces.clear()
        }

        displayList.primitives.forEach { primitive ->
            when (primitive) {
                is GuidePrimitive.Face -> pendingFaces += primitive

                is GuidePrimitive.Polyline -> {
                    flushFaces()
                    operations += PolylineOperation(polylinePath(primitive), primitive.role)
                }

                else -> {
                    flushFaces()
                    operations += PrimitiveOperation(primitive)
                }
            }
        }
        flushFaces()
        return BatchedDisplay(operations)
    }

    private fun buildFaceBatches(faces: List<GuidePrimitive.Face>): List<FaceBatch> {
        val buckets = arrayOfNulls<Path>(FACE_SHADE_BUCKETS)
        val bucketOrder = mutableListOf<Int>()
        faces.forEach { face ->
            val bucket = shadeBucket(faceBrightness(face.shade))
            val path = buckets[bucket] ?: Path().also {
                buckets[bucket] = it
                bucketOrder += bucket
            }
            appendFace(path, face)
        }
        return bucketOrder.map { bucket ->
            FaceBatch(requireNotNull(buckets[bucket]), bucketBrightness(bucket))
        }
    }

    private fun faceBrightness(shade: Float): Float = FACE_MIN_BRIGHTNESS + (1f - FACE_MIN_BRIGHTNESS) * shade

    private fun shadeBucket(brightness: Float): Int {
        val normalized = (brightness - FACE_MIN_BRIGHTNESS) / (1f - FACE_MIN_BRIGHTNESS)
        return (normalized * (FACE_SHADE_BUCKETS - 1)).roundToInt()
            .coerceIn(0, FACE_SHADE_BUCKETS - 1)
    }

    private fun bucketBrightness(bucket: Int): Float {
        val fraction = bucket.toFloat() / (FACE_SHADE_BUCKETS - 1).toFloat()
        return FACE_MIN_BRIGHTNESS + (1f - FACE_MIN_BRIGHTNESS) * fraction
    }

    private fun appendFace(path: Path, face: GuidePrimitive.Face) {
        val first = face.points.first()
        path.moveTo(first.x, first.y)
        for (index in 1 until face.points.size) {
            val point = face.points[index]
            path.lineTo(point.x, point.y)
        }
        path.close()
    }

    @Suppress("MagicNumber") // ARGB channel extraction.
    private fun shade(colorArgb: Int, factor: Float): Int {
        val red = (((colorArgb shr 16) and 0xFF) * factor).roundToInt().coerceIn(0, 0xFF)
        val green = (((colorArgb shr 8) and 0xFF) * factor).roundToInt().coerceIn(0, 0xFF)
        val blue = ((colorArgb and 0xFF) * factor).roundToInt().coerceIn(0, 0xFF)
        return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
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
        paint.style = Paint.Style.STROKE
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
        for (index in 1 until polyline.points.size) {
            val point = polyline.points[index]
            lineTo(point.x, point.y)
        }
        if (polyline.closed) close()
    }

    private fun ovalOf(center: Point, radiusX: Float, radiusY: Float): RectF = RectF(
        center.x - radiusX,
        center.y - radiusY,
        center.x + radiusX,
        center.y + radiusY
    )

    private class BatchedDisplay(val operations: List<BatchedOperation>)

    private sealed interface BatchedOperation {
        fun draw(canvas: Canvas, paint: Paint, style: ScaffoldStyle)
    }

    private class FaceBatch(private val path: Path, private val brightness: Float) : BatchedOperation {
        override fun draw(canvas: Canvas, paint: Paint, style: ScaffoldStyle) {
            paint.style = Paint.Style.FILL_AND_STROKE
            paint.strokeWidth = style.lineWidthPt * FACE_STROKE_FACTOR
            paint.pathEffect = null
            paint.color = shade(style.colorArgb, brightness)
            paint.alpha = (style.opacity.coerceIn(0f, 1f) * FACE_ALPHA * ALPHA_MAX).roundToInt()
            canvas.drawPath(path, paint)
        }
    }

    private class PolylineOperation(private val path: Path, private val role: GuideRole) : BatchedOperation {
        override fun draw(canvas: Canvas, paint: Paint, style: ScaffoldStyle) {
            applyRole(paint, role, style)
            canvas.drawPath(path, paint)
        }
    }

    private class PrimitiveOperation(private val primitive: GuidePrimitive) : BatchedOperation {
        override fun draw(canvas: Canvas, paint: Paint, style: ScaffoldStyle) {
            applyRole(paint, primitive.role, style)
            when (primitive) {
                is GuidePrimitive.Line -> drawLine(canvas, primitive, paint)

                is GuidePrimitive.Ellipse -> drawEllipse(canvas, primitive, paint)

                is GuidePrimitive.Arc -> canvas.drawArc(
                    ovalOf(primitive.center, primitive.radiusX, primitive.radiusY),
                    primitive.startDegrees,
                    primitive.sweepDegrees,
                    false,
                    paint
                )

                is GuidePrimitive.Crosshair -> drawCrosshair(canvas, primitive, paint)

                is GuidePrimitive.Face, is GuidePrimitive.Polyline -> Unit
            }
        }
    }

    private class IdentityKey(private val target: Any) {
        override fun hashCode(): Int = System.identityHashCode(target)

        override fun equals(other: Any?): Boolean = other is IdentityKey && other.target === target
    }
}
