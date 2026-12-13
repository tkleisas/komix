@file:Suppress("MagicNumber") // Canonical construction coordinates.

package dev.komix.scaffold

import dev.komix.core.model.HandView
import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldSpec

/** Hand construction with palm, back, and side views. */
object HandScaffold {
    private const val CENTER_X = 50f

    fun build(spec: ScaffoldSpec.Hand): ScaffoldDisplayList {
        val primitives = when (spec.view) {
            HandView.PALM -> palm(spec.showFingers)
            HandView.BACK -> back(spec.showFingers)
            HandView.SIDE -> side(spec.showFingers)
        }
        return ScaffoldDisplayList(primitives)
    }

    private fun palm(showFingers: Boolean): List<GuidePrimitive> = buildList {
        add(outline(palmOutline()))
        add(GuidePrimitive.Line(Point(40f, 110f), Point(65f, 110f), GuideRole.SILHOUETTE))
        add(GuidePrimitive.Line(Point(CENTER_X, 24f), Point(CENTER_X, 110f), GuideRole.MEASUREMENT))
        add(GuidePrimitive.Line(Point(30f, 46f), Point(72f, 48f), GuideRole.MEASUREMENT))
        add(GuidePrimitive.Crosshair(Point(CENTER_X, 70f), 4f))
        add(GuidePrimitive.Crosshair(Point(CENTER_X, 46f), 3f))
        if (showFingers) {
            addAll(fingerLines())
            add(thumbPalm())
        }
    }

    private fun back(showFingers: Boolean): List<GuidePrimitive> = buildList {
        add(outline(palmOutline()))
        add(GuidePrimitive.Line(Point(40f, 110f), Point(65f, 110f), GuideRole.SILHOUETTE))
        add(GuidePrimitive.Line(Point(CENTER_X, 24f), Point(CENTER_X, 110f), GuideRole.MEASUREMENT))
        add(GuidePrimitive.Line(Point(30f, 46f), Point(72f, 48f), GuideRole.MEASUREMENT))
        if (showFingers) {
            addAll(fingerLines())
            add(thumbBack())
            listOf(36f, 47f, 59f, 70f).forEachIndexed { index, x ->
                add(
                    GuidePrimitive.Ellipse(
                        center = Point(x, 30f - index * 2f),
                        radiusX = 6f,
                        radiusY = 8f,
                        role = GuideRole.LANDMARK
                    )
                )
            }
        }
    }

    @Suppress("LongMethod") // Side-view finger construction is one coherent list.
    private fun side(showFingers: Boolean): List<GuidePrimitive> = buildList {
        add(
            outline(
                listOf(
                    Point(44f, 112f),
                    Point(36f, 92f),
                    Point(38f, 66f),
                    Point(42f, 40f),
                    Point(48f, 24f),
                    Point(60f, 22f),
                    Point(66f, 40f),
                    Point(64f, 66f),
                    Point(56f, 94f),
                    Point(52f, 112f)
                )
            )
        )
        add(GuidePrimitive.Line(Point(50f, 24f), Point(50f, 110f), GuideRole.MEASUREMENT))
        add(
            GuidePrimitive.Arc(
                center = Point(58f, 62f),
                radiusX = 18f,
                radiusY = 22f,
                startDegrees = -90f,
                sweepDegrees = 120f,
                role = GuideRole.CONSTRUCTION
            )
        )
        if (showFingers) {
            add(
                GuidePrimitive.Polyline(
                    points = listOf(Point(42f, 40f), Point(30f, 28f), Point(32f, 18f))
                )
            )
            add(
                GuidePrimitive.Polyline(
                    points = listOf(Point(48f, 34f), Point(42f, 18f), Point(44f, 10f))
                )
            )
            add(
                GuidePrimitive.Polyline(
                    points = listOf(Point(56f, 32f), Point(56f, 14f), Point(60f, 8f))
                )
            )
            add(
                GuidePrimitive.Polyline(
                    points = listOf(Point(64f, 40f), Point(72f, 24f), Point(74f, 18f))
                )
            )
        }
    }

    private fun palmOutline(): List<Point> = listOf(
        Point(34f, 106f),
        Point(30f, 82f),
        Point(32f, 58f),
        Point(37f, 38f),
        Point(44f, 24f),
        Point(55f, 20f),
        Point(67f, 26f),
        Point(74f, 42f),
        Point(75f, 68f),
        Point(71f, 92f),
        Point(63f, 108f),
        Point(44f, 108f)
    )

    private fun fingerLines(): List<GuidePrimitive> = listOf(
        finger(listOf(Point(37f, 44f), Point(34f, 24f), Point(35f, 12f))),
        finger(listOf(Point(47f, 40f), Point(46f, 16f), Point(48f, 6f))),
        finger(listOf(Point(58f, 40f), Point(61f, 18f), Point(61f, 10f))),
        finger(listOf(Point(68f, 47f), Point(74f, 30f), Point(76f, 22f)))
    )

    private fun finger(points: List<Point>): GuidePrimitive.Polyline = GuidePrimitive.Polyline(points)

    private fun thumbPalm(): GuidePrimitive = GuidePrimitive.Polyline(
        points = listOf(Point(31f, 80f), Point(17f, 66f), Point(13f, 52f), Point(20f, 44f), Point(32f, 58f))
    )

    private fun thumbBack(): GuidePrimitive = GuidePrimitive.Polyline(
        points = listOf(Point(31f, 82f), Point(16f, 68f), Point(14f, 54f), Point(22f, 48f), Point(34f, 62f))
    )

    private fun outline(points: List<Point>) = GuidePrimitive.Polyline(
        points = points,
        closed = true,
        role = GuideRole.SILHOUETTE
    )
}
