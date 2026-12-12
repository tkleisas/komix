package dev.komix.scaffold

import dev.komix.core.model.LoomisView
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldSpec

/**
 * Canonical Loomis head construction in a 100 x 120 box.
 *
 * The head is a cranium sphere, a jaw wedge, a centreline, and the brow / eye /
 * nose / mouth / ear landmark lines. Coordinates are construction data, not
 * layout constants.
 */
object LoomisHeadScaffold {
    private const val HEAD_WIDTH = 100f
    private const val HEAD_HEIGHT = 120f
    private const val CENTER_X = 50f
    private const val CRANIUM_CENTER_Y = 50f
    private const val CRANIUM_RADIUS_X = 44f
    private const val CRANIUM_RADIUS_Y = 48f
    private const val BROW_Y = 52f
    private const val EYE_Y = 60f
    private const val NOSE_Y = 86f
    private const val MOUTH_Y = 100f
    private const val CHIN_Y = 112f
    private const val JAW_TOP_Y = 58f
    private const val FACE_LEFT = 7f
    private const val FACE_RIGHT = 93f

    @Suppress("MagicNumber") // Canonical construction coordinates.
    fun build(spec: ScaffoldSpec.LoomisHead): ScaffoldDisplayList {
        val primitives = when (spec.view) {
            LoomisView.FRONT -> front(spec.showFeatureLines)
            LoomisView.THREE_QUARTER -> threeQuarter(spec.showFeatureLines)
            LoomisView.PROFILE -> profile(spec.showFeatureLines)
        }
        return ScaffoldDisplayList(primitives)
    }

    @Suppress("MagicNumber")
    private fun front(showFeatureLines: Boolean): List<GuidePrimitive> = buildList {
        add(cranium())
        add(
            GuidePrimitive.Polyline(
                points = listOf(
                    Point(FACE_LEFT, JAW_TOP_Y),
                    Point(20f, 100f),
                    Point(CENTER_X, CHIN_Y),
                    Point(80f, 100f),
                    Point(FACE_RIGHT, JAW_TOP_Y)
                ),
                role = GuideRole.SILHOUETTE
            )
        )
        add(GuidePrimitive.Line(Point(CENTER_X, 4f), Point(CENTER_X, CHIN_Y)))
        add(GuidePrimitive.Line(Point(10f, BROW_Y), Point(90f, BROW_Y)))
        add(GuidePrimitive.Line(Point(10f, EYE_Y), Point(90f, EYE_Y)))
        add(GuidePrimitive.Line(Point(35f, NOSE_Y), Point(65f, NOSE_Y)))
        add(GuidePrimitive.Line(Point(38f, MOUTH_Y), Point(62f, MOUTH_Y)))
        add(GuidePrimitive.Line(Point(20f, 30f), Point(80f, 30f)))

        if (showFeatureLines) {
            addAll(eyeColumns())
            add(GuidePrimitive.Ellipse(Point(32f, EYE_Y), 10f, 4.5f))
            add(GuidePrimitive.Ellipse(Point(68f, EYE_Y), 10f, 4.5f))
            add(
                GuidePrimitive.Polyline(
                    points = listOf(
                        Point(CENTER_X, EYE_Y),
                        Point(44f, NOSE_Y),
                        Point(56f, NOSE_Y),
                        Point(CENTER_X, EYE_Y)
                    ),
                    role = GuideRole.CONSTRUCTION
                )
            )
            add(GuidePrimitive.Ellipse(Point(7f, 68f), 3.5f, 16f, role = GuideRole.LANDMARK))
            add(GuidePrimitive.Ellipse(Point(93f, 68f), 3.5f, 16f, role = GuideRole.LANDMARK))
            add(GuidePrimitive.Line(Point(78f, 30f), Point(78f, 100f)))
        }
    }

    @Suppress("MagicNumber")
    private fun threeQuarter(showFeatureLines: Boolean): List<GuidePrimitive> {
        val shift = 10f
        val chinX = 58f
        return buildList {
            add(cranium())
            add(
                GuidePrimitive.Polyline(
                    points = listOf(
                        Point(FACE_LEFT, JAW_TOP_Y),
                        Point(24f, 100f),
                        Point(chinX, CHIN_Y),
                        Point(82f, 100f),
                        Point(FACE_RIGHT, JAW_TOP_Y)
                    ),
                    role = GuideRole.SILHOUETTE
                )
            )
            add(
                GuidePrimitive.Polyline(
                    points = listOf(
                        Point(CENTER_X + shift, 4f),
                        Point(CENTER_X + shift + 4f, EYE_Y),
                        Point(chinX, CHIN_Y)
                    ),
                    role = GuideRole.CONSTRUCTION
                )
            )
            add(GuidePrimitive.Line(Point(18f, BROW_Y), Point(86f, BROW_Y)))
            add(GuidePrimitive.Line(Point(18f, EYE_Y), Point(86f, EYE_Y)))
            add(GuidePrimitive.Line(Point(40f, NOSE_Y), Point(72f, NOSE_Y)))
            add(GuidePrimitive.Line(Point(44f, MOUTH_Y), Point(70f, MOUTH_Y)))

            if (showFeatureLines) {
                addAll(threeQuarterFeatures(shift))
            }
        }
    }

    @Suppress("MagicNumber") // Canonical construction coordinates.
    private fun threeQuarterFeatures(shift: Float): List<GuidePrimitive> = buildList {
        addAll(eyeColumns(shift = shift))
        add(GuidePrimitive.Ellipse(Point(42f + shift, EYE_Y), 8f, 4.5f))
        add(GuidePrimitive.Ellipse(Point(70f + shift, EYE_Y), 10f, 4.5f))
        add(
            GuidePrimitive.Polyline(
                points = listOf(
                    Point(CENTER_X + shift, EYE_Y),
                    Point(48f + shift, NOSE_Y),
                    Point(60f + shift, NOSE_Y),
                    Point(CENTER_X + shift, EYE_Y)
                ),
                role = GuideRole.CONSTRUCTION
            )
        )
        add(GuidePrimitive.Ellipse(Point(96f, 68f), 3f, 15f, role = GuideRole.LANDMARK))
        add(GuidePrimitive.Line(Point(84f, 30f), Point(84f, 100f)))
    }

    @Suppress("MagicNumber")
    private fun profile(showFeatureLines: Boolean): List<GuidePrimitive> = buildList {
        add(cranium())
        add(
            GuidePrimitive.Polyline(
                points = listOf(
                    Point(10f, 58f),
                    Point(10f, 80f),
                    Point(30f, 108f),
                    Point(50f, 114f),
                    Point(80f, 108f),
                    Point(93f, 94f),
                    Point(96f, 84f),
                    Point(92f, 78f),
                    Point(100f, 64f),
                    Point(94f, 50f),
                    Point(88f, 40f),
                    Point(80f, 28f),
                    Point(60f, 6f),
                    Point(35f, 8f),
                    Point(15f, 30f),
                    Point(10f, 58f)
                ),
                role = GuideRole.SILHOUETTE
            )
        )
        add(GuidePrimitive.Line(Point(68f, BROW_Y), Point(94f, BROW_Y)))
        add(GuidePrimitive.Line(Point(68f, EYE_Y), Point(94f, EYE_Y)))
        add(GuidePrimitive.Line(Point(86f, 84f), Point(98f, 84f)))
        add(GuidePrimitive.Line(Point(88f, MOUTH_Y), Point(98f, MOUTH_Y)))
        add(GuidePrimitive.Line(Point(92f, 52f), Point(100f, 64f)))

        if (showFeatureLines) {
            add(GuidePrimitive.Ellipse(Point(80f, EYE_Y), 7f, 4f))
            add(GuidePrimitive.Ellipse(Point(40f, 68f), 4f, 15f, role = GuideRole.LANDMARK))
            add(GuidePrimitive.Line(Point(76f, 30f), Point(76f, 100f)))
        }
    }

    private fun cranium(): GuidePrimitive.Ellipse = GuidePrimitive.Ellipse(
        center = Point(CENTER_X, CRANIUM_CENTER_Y),
        radiusX = CRANIUM_RADIUS_X,
        radiusY = CRANIUM_RADIUS_Y,
        role = GuideRole.SILHOUETTE
    )

    @Suppress("MagicNumber")
    private fun eyeColumns(shift: Float = 0f): List<GuidePrimitive> = listOf(5f, 23f, 41f, 59f, 77f, 95f)
        .map { x ->
            GuidePrimitive.Line(
                start = Point(x + shift, BROW_Y),
                end = Point(x + shift, EYE_Y + 8f),
                role = GuideRole.MEASUREMENT
            )
        }

    // Kept explicit so the canonical box is discoverable and testable.
    val canonicalBounds: RectPt = RectPt(0f, 0f, HEAD_WIDTH, HEAD_HEIGHT)
}
