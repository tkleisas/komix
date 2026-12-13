package dev.komix.core.model

private const val MIN_POLYGON_POINTS = 3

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
    val blendMode: FillBlendMode = FillBlendMode.NORMAL
) : SceneItem {
    init {
        require(z >= 0) { "Fill z-index must not be negative, was $z" }
        require(opacity.isFinite() && opacity in 0f..1f) {
            "Fill opacity must be between 0 and 1, was $opacity"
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
    val blendMode: FillBlendMode = FillBlendMode.NORMAL
) : SceneItem {
    init {
        require(z >= 0) { "Tone z-index must not be negative, was $z" }
        require(opacity.isFinite() && opacity in 0f..1f) {
            "Tone opacity must be between 0 and 1, was $opacity"
        }
    }
}
