package dev.komix.scaffold

import dev.komix.core.model.Point

private const val MIN_FACE_POINTS = 3

enum class GuideRole {
    SILHOUETTE,
    CONSTRUCTION,
    LANDMARK,
    MEASUREMENT
}

/** A renderer-agnostic construction primitive in canonical or scene points. */
sealed interface GuidePrimitive {
    val role: GuideRole

    data class Line(val start: Point, val end: Point, override val role: GuideRole = GuideRole.CONSTRUCTION) :
        GuidePrimitive

    data class Polyline(
        val points: List<Point>,
        val closed: Boolean = false,
        override val role: GuideRole = GuideRole.CONSTRUCTION
    ) : GuidePrimitive {
        init {
            require(points.size >= 2) { "Polyline requires at least two points" }
        }
    }

    data class Ellipse(
        val center: Point,
        val radiusX: Float,
        val radiusY: Float,
        val rotationDegrees: Float = 0f,
        override val role: GuideRole = GuideRole.CONSTRUCTION
    ) : GuidePrimitive {
        init {
            require(radiusX.isFinite() && radiusX > 0f) { "Ellipse radiusX must be positive" }
            require(radiusY.isFinite() && radiusY > 0f) { "Ellipse radiusY must be positive" }
            require(rotationDegrees.isFinite()) { "Ellipse rotation must be finite" }
        }
    }

    data class Arc(
        val center: Point,
        val radiusX: Float,
        val radiusY: Float,
        val startDegrees: Float,
        val sweepDegrees: Float,
        override val role: GuideRole = GuideRole.CONSTRUCTION
    ) : GuidePrimitive {
        init {
            require(radiusX.isFinite() && radiusX > 0f) { "Arc radiusX must be positive" }
            require(radiusY.isFinite() && radiusY > 0f) { "Arc radiusY must be positive" }
            require(startDegrees.isFinite() && sweepDegrees.isFinite()) {
                "Arc angles must be finite"
            }
        }
    }

    data class Crosshair(val center: Point, val size: Float, override val role: GuideRole = GuideRole.LANDMARK) :
        GuidePrimitive {
        init {
            require(size.isFinite() && size > 0f) { "Crosshair size must be positive" }
        }
    }

    /** A shaded, projected polygon facet from a 3D construction model. */
    data class Face(val points: List<Point>, val shade: Float, override val role: GuideRole = GuideRole.CONSTRUCTION) :
        GuidePrimitive {
        init {
            require(points.size >= MIN_FACE_POINTS) { "Face requires at least three points" }
            require(shade.isFinite() && shade in 0f..1f) { "Face shade must be between 0 and 1" }
        }
    }
}
