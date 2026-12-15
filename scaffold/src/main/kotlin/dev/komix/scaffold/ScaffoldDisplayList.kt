package dev.komix.scaffold

import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldTransform
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * A resolved construction drawing in points.
 *
 * The canonical templates are authored in a small local box; [transformed]
 * moves them into scene coordinates. [ScaffoldTransform.xPt]/[yPt] is the scene
 * position of the canonical drawing's centre, so rotation and flip happen around
 * a stable pivot.
 */
data class ScaffoldDisplayList(val primitives: List<GuidePrimitive>) {
    init {
        require(primitives.isNotEmpty()) { "A scaffold must contain at least one primitive" }
    }

    val bounds: RectPt = calculateBounds(primitives)

    fun mapPoint(point: Point, transform: ScaffoldTransform): Point =
        PointMapper(transform = transform, pivot = bounds.center).map(point)

    fun unmapPoint(point: Point, transform: ScaffoldTransform): Point =
        PointMapper(transform = transform, pivot = bounds.center).unmap(point)

    fun transformed(transform: ScaffoldTransform): ScaffoldDisplayList {
        val mapper = PointMapper(transform = transform, pivot = bounds.center)
        return ScaffoldDisplayList(
            primitives.map { transformPrimitive(it, mapper, transform) }
        )
    }

    private fun transformPrimitive(
        primitive: GuidePrimitive,
        mapper: PointMapper,
        transform: ScaffoldTransform
    ): GuidePrimitive = when (primitive) {
        is GuidePrimitive.Line -> primitive.copy(
            start = mapper.map(primitive.start),
            end = mapper.map(primitive.end)
        )

        is GuidePrimitive.Polyline -> primitive.copy(
            points = primitive.points.map(mapper::map)
        )

        is GuidePrimitive.Ellipse -> primitive.copy(
            center = mapper.map(primitive.center),
            radiusX = primitive.radiusX * transform.scale,
            radiusY = primitive.radiusY * transform.scale,
            rotationDegrees = transformedEllipseRotation(primitive.rotationDegrees, transform)
        )

        is GuidePrimitive.Arc -> transformArc(primitive, mapper, transform)

        is GuidePrimitive.Crosshair -> primitive.copy(
            center = mapper.map(primitive.center),
            size = primitive.size * transform.scale
        )

        is GuidePrimitive.Face -> primitive.copy(
            points = primitive.points.map(mapper::map)
        )
    }

    private fun transformedEllipseRotation(rotationDegrees: Float, transform: ScaffoldTransform): Float {
        val rotation = rotationDegrees + transform.rotationDegrees
        return if (transform.flipX.xor(transform.flipY)) -rotation else rotation
    }

    private fun transformArc(
        arc: GuidePrimitive.Arc,
        mapper: PointMapper,
        transform: ScaffoldTransform
    ): GuidePrimitive.Arc {
        var start = arc.startDegrees
        var sweep = arc.sweepDegrees
        if (transform.flipX) {
            start = HALF_TURN_DEGREES - start
            sweep = -sweep
        }
        if (transform.flipY) {
            start = -start
            sweep = -sweep
        }
        return arc.copy(
            center = mapper.map(arc.center),
            radiusX = arc.radiusX * transform.scale,
            radiusY = arc.radiusY * transform.scale,
            startDegrees = start + transform.rotationDegrees,
            sweepDegrees = sweep
        )
    }

    private class PointMapper(private val transform: ScaffoldTransform, private val pivot: Point) {
        private val radians = Math.toRadians(transform.rotationDegrees.toDouble())
        private val cos = cos(radians).toFloat()
        private val sin = sin(radians).toFloat()

        fun map(point: Point): Point {
            var dx = point.x - pivot.x
            var dy = point.y - pivot.y
            if (transform.flipX) dx = -dx
            if (transform.flipY) dy = -dy
            val rotatedX = dx * cos - dy * sin
            val rotatedY = dx * sin + dy * cos
            return Point(
                x = transform.xPt + rotatedX * transform.scale,
                y = transform.yPt + rotatedY * transform.scale
            )
        }

        fun unmap(point: Point): Point {
            val scaledX = (point.x - transform.xPt) / transform.scale
            val scaledY = (point.y - transform.yPt) / transform.scale
            var dx = scaledX * cos + scaledY * sin
            var dy = -scaledX * sin + scaledY * cos
            if (transform.flipX) dx = -dx
            if (transform.flipY) dy = -dy
            return Point(dx + pivot.x, dy + pivot.y)
        }
    }

    private companion object {
        const val MIN_EXTENT = 0.001f
        const val HALF_TURN_DEGREES = 180f

        @Suppress("CyclomaticComplexMethod") // One branch per primitive kind.
        fun calculateBounds(primitives: List<GuidePrimitive>): RectPt {
            var minX = Float.POSITIVE_INFINITY
            var minY = Float.POSITIVE_INFINITY
            var maxX = Float.NEGATIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY

            fun include(point: Point) {
                minX = minOf(minX, point.x)
                minY = minOf(minY, point.y)
                maxX = maxOf(maxX, point.x)
                maxY = maxOf(maxY, point.y)
            }

            primitives.forEach { primitive ->
                when (primitive) {
                    is GuidePrimitive.Line -> {
                        include(primitive.start)
                        include(primitive.end)
                    }

                    is GuidePrimitive.Polyline -> primitive.points.forEach(::include)

                    is GuidePrimitive.Ellipse -> {
                        val radius = max(primitive.radiusX, primitive.radiusY)
                        include(Point(primitive.center.x - radius, primitive.center.y - radius))
                        include(Point(primitive.center.x + radius, primitive.center.y + radius))
                    }

                    is GuidePrimitive.Arc -> {
                        val radius = max(primitive.radiusX, primitive.radiusY)
                        include(Point(primitive.center.x - radius, primitive.center.y - radius))
                        include(Point(primitive.center.x + radius, primitive.center.y + radius))
                    }

                    is GuidePrimitive.Crosshair -> {
                        include(
                            Point(
                                primitive.center.x - primitive.size / 2f,
                                primitive.center.y - primitive.size / 2f
                            )
                        )
                        include(
                            Point(
                                primitive.center.x + primitive.size / 2f,
                                primitive.center.y + primitive.size / 2f
                            )
                        )
                    }

                    is GuidePrimitive.Face -> primitive.points.forEach(::include)
                }
            }

            if (!minX.isFinite()) {
                minX = 0f
                minY = 0f
                maxX = MIN_EXTENT
                maxY = MIN_EXTENT
            }
            val width = max(maxX - minX, MIN_EXTENT)
            val height = max(maxY - minY, MIN_EXTENT)
            return RectPt(x = minX, y = minY, width = width, height = height)
        }
    }
}
