package dev.komix.scaffold

import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldSpec

/** A head-unit proportion chart, not a poseable figure. */
object BodyProportionsScaffold {
    private const val CANONICAL_WIDTH = 100f
    private const val HEAD_UNIT_HEIGHT = 20f
    private const val CENTER_X = 50f
    private const val CHIN_UNITS = 1f
    private const val SHOULDER_UNITS = 1.4f
    private const val NIPPLE_UNITS = 2f
    private const val NAVEL_UNITS = 3f
    private const val CROTCH_UNITS = 4f
    private const val LANDMARK_CROSSHAIR_SIZE = 3f

    fun build(spec: ScaffoldSpec.BodyProportions): ScaffoldDisplayList {
        val height = spec.headUnits * HEAD_UNIT_HEIGHT
        val primitives = mutableListOf<GuidePrimitive>()
        addAxisAndTicks(primitives, spec.headUnits, height)
        addLandmarks(primitives, spec.headUnits, height)
        addSilhouette(primitives, height)
        return ScaffoldDisplayList(primitives)
    }

    @Suppress("MagicNumber") // Canonical construction coordinates.
    private fun addAxisAndTicks(
        target: MutableList<GuidePrimitive>,
        headUnits: Int,
        height: Float
    ) {
        target.add(GuidePrimitive.Line(Point(CENTER_X, 0f), Point(CENTER_X, height)))
        repeat(headUnits + 1) { unit ->
            val y = unit * HEAD_UNIT_HEIGHT
            target.add(
                GuidePrimitive.Line(
                    start = Point(5f, y),
                    end = Point(95f, y),
                    role = GuideRole.MEASUREMENT
                )
            )
            target.add(GuidePrimitive.Crosshair(Point(CENTER_X, y), 4f))
        }
    }

    @Suppress("MagicNumber") // Landmark widths are construction conventions.
    private fun addLandmarks(
        target: MutableList<GuidePrimitive>,
        headUnits: Int,
        height: Float
    ) {
        addLandmarkLine(target, CHIN_UNITS, headUnits, 30f)
        addLandmarkLine(target, SHOULDER_UNITS, headUnits, 60f)
        addLandmarkLine(target, NIPPLE_UNITS, headUnits, 45f)
        addLandmarkLine(target, NAVEL_UNITS, headUnits, 35f)
        addLandmarkLine(target, CROTCH_UNITS, headUnits, 50f)
        addLandmarkLine(
            target = target,
            headUnits = headUnits * 0.75f,
            totalHeadUnits = headUnits,
            width = 40f,
            role = GuideRole.MEASUREMENT
        )
        addLandmarkLine(
            target = target,
            headUnits = height / HEAD_UNIT_HEIGHT,
            totalHeadUnits = headUnits,
            width = 55f,
            role = GuideRole.MEASUREMENT
        )
    }

    @Suppress("MagicNumber") // Canonical silhouette heights.
    private fun addSilhouette(target: MutableList<GuidePrimitive>, height: Float) {
        target.add(
            GuidePrimitive.Polyline(
                points = listOf(
                    Point(CENTER_X - 30f, SHOULDER_UNITS * HEAD_UNIT_HEIGHT),
                    Point(CENTER_X - 25f, CROTCH_UNITS * HEAD_UNIT_HEIGHT),
                    Point(CENTER_X - 20f, height)
                )
            )
        )
        target.add(
            GuidePrimitive.Polyline(
                points = listOf(
                    Point(CENTER_X + 30f, SHOULDER_UNITS * HEAD_UNIT_HEIGHT),
                    Point(CENTER_X + 25f, CROTCH_UNITS * HEAD_UNIT_HEIGHT),
                    Point(CENTER_X + 20f, height)
                )
            )
        )
    }

    private fun addLandmarkLine(
        target: MutableList<GuidePrimitive>,
        headUnits: Float,
        totalHeadUnits: Int,
        width: Float,
        role: GuideRole = GuideRole.CONSTRUCTION
    ) {
        if (headUnits > totalHeadUnits) return
        val y = headUnits * HEAD_UNIT_HEIGHT
        val x = (CANONICAL_WIDTH - width) / 2f
        target.add(
            GuidePrimitive.Line(
                start = Point(x, y),
                end = Point(x + width, y),
                role = role
            )
        )
        target.add(GuidePrimitive.Crosshair(Point(CENTER_X, y), LANDMARK_CROSSHAIR_SIZE))
    }
}
