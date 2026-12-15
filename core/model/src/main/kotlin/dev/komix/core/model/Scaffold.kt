package dev.komix.core.model

enum class ScaffoldKind {
    LOOMIS_HEAD,
    FACE_GRID,
    BODY_PROPORTIONS,
    HAND,
    FOOT,
    LOOMIS_HEAD_3D,
    HAND_3D,
    FOOT_3D,
    PLANAR_HEAD_3D,
    MANNEQUIN_3D,
    PLANAR_HEAD
}

enum class LoomisView {
    FRONT,
    THREE_QUARTER,
    PROFILE
}

enum class MannequinPose {
    STANDING,
    CONTRAPPOSTO,
    WALK,
    RUN,
    SIT,
    CROUCH,
    REACH,
    PUNCH,
    KNEELING,
    LYING,
    LEANING,
    KICK,
    FALLING
}

@Suppress("MagicNumber")
enum class MannequinJoint(val minDegrees: Float, val maxDegrees: Float) {
    TORSO_LEAN(-45f, 45f),
    TORSO_TWIST(-60f, 60f),
    ARM_SWING_L(-180f, 180f),
    ARM_SWING_R(-180f, 180f),
    ELBOW_BEND_L(0f, 160f),
    ELBOW_BEND_R(0f, 160f),
    HIP_SWING_L(-120f, 120f),
    HIP_SWING_R(-120f, 120f),
    KNEE_BEND_L(0f, 160f),
    KNEE_BEND_R(0f, 160f)
}

enum class MannequinBodyType {
    NEUTRAL,
    MASCULINE,
    FEMININE,
    CHILD
}

enum class PlanarHeadView {
    FRONT,
    THREE_QUARTER,
    PROFILE
}

enum class LimbSide {
    LEFT,
    RIGHT
}

enum class HandView {
    PALM,
    BACK,
    SIDE
}

enum class FootView {
    FRONT,
    SIDE,
    THREE_QUARTER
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

    data class Hand(val view: HandView = HandView.PALM, val showFingers: Boolean = true) : ScaffoldSpec {
        override val kind: ScaffoldKind = ScaffoldKind.HAND
    }

    data class Foot(val view: FootView = FootView.FRONT, val showToes: Boolean = true) : ScaffoldSpec {
        override val kind: ScaffoldKind = ScaffoldKind.FOOT
    }

    data class LoomisHead3D(val yawDegrees: Float = 0f, val pitchDegrees: Float = 0f, val showFacets: Boolean = true) :
        ScaffoldSpec {
        init {
            require(yawDegrees.isFinite() && pitchDegrees.isFinite()) {
                "3D head angles must be finite"
            }
        }

        override val kind: ScaffoldKind = ScaffoldKind.LOOMIS_HEAD_3D
    }

    data class Hand3D(
        val yawDegrees: Float = 0f,
        val pitchDegrees: Float = 0f,
        val showFacets: Boolean = true,
        val side: LimbSide = LimbSide.RIGHT
    ) : ScaffoldSpec {
        init {
            require(yawDegrees.isFinite() && pitchDegrees.isFinite()) {
                "3D hand angles must be finite"
            }
        }

        override val kind: ScaffoldKind = ScaffoldKind.HAND_3D
    }

    data class Foot3D(
        val yawDegrees: Float = 0f,
        val pitchDegrees: Float = 0f,
        val showFacets: Boolean = true,
        val side: LimbSide = LimbSide.LEFT
    ) : ScaffoldSpec {
        init {
            require(yawDegrees.isFinite() && pitchDegrees.isFinite()) {
                "3D foot angles must be finite"
            }
        }

        override val kind: ScaffoldKind = ScaffoldKind.FOOT_3D
    }

    data class Mannequin3D(
        val pose: MannequinPose = MannequinPose.STANDING,
        val bodyType: MannequinBodyType = MannequinBodyType.NEUTRAL,
        val yawDegrees: Float = 0f,
        val pitchDegrees: Float = 0f,
        val rollDegrees: Float = 0f,
        val heightHeadUnits: Float = 8f,
        val showCrossContours: Boolean = true,
        val showGroundGrid: Boolean = true,
        val jointAdjustments: Map<MannequinJoint, Float> = emptyMap(),
        val showAnatomy: Boolean = false,
        val showPerspectiveGrid: Boolean = false
    ) : ScaffoldSpec {
        init {
            require(yawDegrees.isFinite() && pitchDegrees.isFinite() && rollDegrees.isFinite()) {
                "Mannequin camera angles must be finite"
            }
            require(heightHeadUnits in MIN_HEIGHT_HEAD_UNITS..MAX_HEIGHT_HEAD_UNITS) {
                "Mannequin height must be between $MIN_HEIGHT_HEAD_UNITS and " +
                    "$MAX_HEIGHT_HEAD_UNITS head units"
            }
            require(
                jointAdjustments.values.all {
                    it.isFinite() && it in -MAX_JOINT_ADJUSTMENT..MAX_JOINT_ADJUSTMENT
                }
            ) {
                "Joint adjustments must be finite and between -$MAX_JOINT_ADJUSTMENT and " +
                    "$MAX_JOINT_ADJUSTMENT degrees"
            }
        }

        override val kind: ScaffoldKind = ScaffoldKind.MANNEQUIN_3D

        companion object {
            const val MIN_HEIGHT_HEAD_UNITS: Float = 4f
            const val MAX_HEIGHT_HEAD_UNITS: Float = 10f
            const val DEFAULT_HEIGHT_HEAD_UNITS: Float = 8f
            const val MAX_JOINT_ADJUSTMENT: Float = 180f
        }
    }

    data class PlanarHead(val view: PlanarHeadView = PlanarHeadView.FRONT, val showPlanes: Boolean = true) :
        ScaffoldSpec {
        override val kind: ScaffoldKind = ScaffoldKind.PLANAR_HEAD
    }

    data class PlanarHead3D(val yawDegrees: Float = 0f, val pitchDegrees: Float = 0f, val showFacets: Boolean = true) :
        ScaffoldSpec {
        init {
            require(yawDegrees.isFinite() && pitchDegrees.isFinite()) {
                "3D planar head angles must be finite"
            }
        }

        override val kind: ScaffoldKind = ScaffoldKind.PLANAR_HEAD_3D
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
