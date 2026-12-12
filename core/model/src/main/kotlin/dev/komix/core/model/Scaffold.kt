package dev.komix.core.model

enum class ScaffoldKind {
    LOOMIS_HEAD,
    FACE_GRID,
    BODY_PROPORTIONS
}

enum class LoomisView {
    FRONT,
    THREE_QUARTER,
    PROFILE
}

/** Parametric construction guide. The renderer derives all geometry from this. */
sealed interface ScaffoldSpec {
    val kind: ScaffoldKind

    data class LoomisHead(val view: LoomisView = LoomisView.FRONT, val showFeatureLines: Boolean = true) :
        ScaffoldSpec {
        override val kind: ScaffoldKind = ScaffoldKind.LOOMIS_HEAD
    }

    data class FaceGrid(val showEyeColumns: Boolean = true, val showEarLines: Boolean = true) : ScaffoldSpec {
        override val kind: ScaffoldKind = ScaffoldKind.FACE_GRID
    }

    data class BodyProportions(val headUnits: Int = DEFAULT_HEAD_UNITS) : ScaffoldSpec {
        init {
            require(headUnits in MIN_HEAD_UNITS..MAX_HEAD_UNITS) {
                "Head units must be between $MIN_HEAD_UNITS and $MAX_HEAD_UNITS, was $headUnits"
            }
        }

        override val kind: ScaffoldKind = ScaffoldKind.BODY_PROPORTIONS

        companion object {
            const val MIN_HEAD_UNITS: Int = 4
            const val MAX_HEAD_UNITS: Int = 10
            const val DEFAULT_HEAD_UNITS: Int = 8
        }
    }
}

/** Placement of a canonical scaffold in scene points. */
data class ScaffoldTransform(
    val xPt: Float = 0f,
    val yPt: Float = 0f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f,
    val flipX: Boolean = false,
    val flipY: Boolean = false
) {
    init {
        require(xPt.isFinite() && yPt.isFinite()) { "Scaffold position must be finite" }
        require(scale.isFinite() && scale > 0f) { "Scaffold scale must be positive" }
        require(rotationDegrees.isFinite()) { "Scaffold rotation must be finite" }
    }
}

data class ScaffoldStyle(
    val colorArgb: Int = DEFAULT_GUIDE_COLOR,
    val opacity: Float = 0.55f,
    val lineWidthPt: Float = 1.2f,
    val showLabels: Boolean = false
) {
    init {
        require(opacity in 0f..1f) { "Scaffold opacity must be between 0 and 1" }
        require(lineWidthPt > 0f) { "Scaffold line width must be positive" }
    }

    companion object {
        const val DEFAULT_GUIDE_COLOR: Int = 0xFF4A78C2.toInt()
    }
}

data class ScaffoldBlock(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = true,
    val spec: ScaffoldSpec,
    val transform: ScaffoldTransform = ScaffoldTransform(),
    val style: ScaffoldStyle = ScaffoldStyle()
) : SceneItem {
    init {
        require(z >= 0) { "Scaffold z-index must not be negative, was $z" }
    }
}
