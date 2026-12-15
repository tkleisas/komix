package dev.komix.core.model

private const val MIN_POLYGON_POINTS = 3
private const val MAX_EDGE_PT = 24f

/** Tests whether a scene point lies inside [this] fill geometry. */
fun FillShape.contains(point: Point, bounds: RectPt): Boolean = when (this) {
    FillShape.Bounds -> bounds.contains(point)
    is FillShape.Polygon -> polygonContains(point)
    is FillShape.Mask -> bounds.contains(point)
}

@Suppress("NestedBlockDepth")
private fun FillShape.Polygon.polygonContains(point: Point): Boolean {
    var inside = false
    var previous = points.lastIndex
    for (index in points.indices) {
        val currentPoint = points[index]
        val previousPoint = points[previous]
        val crosses = (currentPoint.y > point.y) != (previousPoint.y > point.y)
        if (crosses) {
            val xAtY = (previousPoint.x - currentPoint.x) *
                (point.y - currentPoint.y) / (previousPoint.y - currentPoint.y) + currentPoint.x
            if (point.x < xAtY) inside = !inside
        }
        previous = index
    }
    return inside
}

/** Where a fill paints inside its bounding rectangle. */
sealed interface FillShape {
    /** The whole item bounds rectangle. */
    data object Bounds : FillShape

    /** A closed vector polygon in scene points. */
    data class Polygon(val points: List<Point>) : FillShape {
        init {
            require(points.size >= MIN_POLYGON_POINTS) {
                "A polygon fill needs at least $MIN_POLYGON_POINTS points"
            }
        }

        fun bounds(): RectPt {
            val left = points.minOf { it.x }
            val top = points.minOf { it.y }
            val right = points.maxOf { it.x }
            val bottom = points.maxOf { it.y }
            return RectPt(left, top, right - left, bottom - top)
        }
    }

    /** A raster alpha mask stored as a base64 PNG, mapped onto the item bounds. */
    data class Mask(val pngBase64: String) : FillShape {
        init {
            require(pngBase64.isNotBlank()) { "A mask fill needs encoded PNG data" }
        }
    }
}

/** A flat colour fill under the ink layer. */
data class ColorFill(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = false,
    val shape: FillShape = FillShape.Bounds,
    val colorArgb: Int,
    val opacity: Float = 1f,
    val blendMode: FillBlendMode = FillBlendMode.NORMAL,
    val expandPt: Float = 0f,
    val featherPt: Float = 0f
) : SceneItem {
    init {
        require(z >= 0) { "Fill z-index must not be negative, was $z" }
        require(opacity.isFinite() && opacity in 0f..1f) {
            "Fill opacity must be between 0 and 1, was $opacity"
        }
        require(expandPt.isFinite() && expandPt in 0f..MAX_EDGE_PT) {
            "Fill expand must be between 0 and $MAX_EDGE_PT"
        }
        require(featherPt.isFinite() && featherPt in 0f..MAX_EDGE_PT) {
            "Fill feather must be between 0 and $MAX_EDGE_PT"
        }
    }
}

/** A procedural halftone or solid tone fill under the ink layer. */
data class ToneFill(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = false,
    val shape: FillShape = FillShape.Bounds,
    val tone: ToneSpec = ToneSpec(),
    val opacity: Float = 1f,
    val blendMode: FillBlendMode = FillBlendMode.NORMAL,
    val expandPt: Float = 0f,
    val featherPt: Float = 0f
) : SceneItem {
    init {
        require(z >= 0) { "Tone z-index must not be negative, was $z" }
        require(opacity.isFinite() && opacity in 0f..1f) {
            "Tone opacity must be between 0 and 1, was $opacity"
        }
        require(expandPt.isFinite() && expandPt in 0f..MAX_EDGE_PT) {
            "Tone expand must be between 0 and $MAX_EDGE_PT"
        }
        require(featherPt.isFinite() && featherPt in 0f..MAX_EDGE_PT) {
            "Tone feather must be between 0 and $MAX_EDGE_PT"
        }
    }
}
