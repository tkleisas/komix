@file:Suppress("MagicNumber") // Canonical construction coordinates.

package dev.komix.scaffold

import dev.komix.core.model.FootView
import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldSpec

/** Foot construction with front, side, and three-quarter views. */
object FootScaffold {
    private const val CENTER_X = 50f

    fun build(spec: ScaffoldSpec.Foot): ScaffoldDisplayList {
        val primitives = when (spec.view) {
            FootView.FRONT -> front(spec.showToes)
            FootView.SIDE -> side(spec.showToes)
            FootView.THREE_QUARTER -> threeQuarter(spec.showToes)
        }
        return ScaffoldDisplayList(primitives)
    }

    private fun front(showToes: Boolean): List<GuidePrimitive> = buildList {
        add(
            outline(
                listOf(
                    Point(36f, 28f),
                    Point(24f, 48f),
                    Point(18f, 72f),
                    Point(26f, 94f),
                    Point(42f, 106f),
                    Point(58f, 106f),
                    Point(74f, 94f),
                    Point(82f, 72f),
                    Point(76f, 48f),
                    Point(64f, 28f)
                )
            )
        )
        add(
            GuidePrimitive.Ellipse(
                center = Point(CENTER_X, 22f),
                radiusX = 16f,
                radiusY = 10f,
                role = GuideRole.LANDMARK
            )
        )
        add(GuidePrimitive.Line(Point(CENTER_X, 12f), Point(CENTER_X, 104f), GuideRole.MEASUREMENT))
        add(GuidePrimitive.Line(Point(22f, 74f), Point(78f, 74f), GuideRole.MEASUREMENT))
        add(GuidePrimitive.Crosshair(Point(CENTER_X, 60f), 3f))
        if (showToes) {
            addAll(
                listOf(
                    Triple(30f, 98f, 6f),
                    Triple(40f, 102f, 7f),
                    Triple(50f, 103f, 8f),
                    Triple(60f, 102f, 7f),
                    Triple(70f, 98f, 6f)
                ).map { (x, y, radius) ->
                    GuidePrimitive.Ellipse(
                        center = Point(x, y),
                        radiusX = radius,
                        radiusY = radius,
                        role = GuideRole.CONSTRUCTION
                    )
                }
            )
        }
    }

    @Suppress("LongMethod") // Side-view foot construction is one coherent list.
    private fun side(showToes: Boolean): List<GuidePrimitive> = buildList {
        add(
            outline(
                listOf(
                    Point(30f, 38f),
                    Point(38f, 22f),
                    Point(52f, 24f),
                    Point(62f, 40f),
                    Point(82f, 72f),
                    Point(92f, 84f),
                    Point(88f, 94f),
                    Point(64f, 98f),
                    Point(36f, 102f),
                    Point(24f, 92f),
                    Point(26f, 56f)
                )
            )
        )
        add(
            GuidePrimitive.Ellipse(
                center = Point(48f, 28f),
                radiusX = 12f,
                radiusY = 8f,
                role = GuideRole.LANDMARK
            )
        )
        add(
            GuidePrimitive.Polyline(
                points = listOf(Point(32f, 86f), Point(46f, 78f), Point(60f, 84f), Point(76f, 92f)),
                role = GuideRole.MEASUREMENT
            )
        )
        add(GuidePrimitive.Line(Point(38f, 30f), Point(82f, 84f), GuideRole.MEASUREMENT))
        if (showToes) {
            addAll(
                listOf(
                    Triple(80f, 82f, 5f),
                    Triple(86f, 88f, 5f),
                    Triple(82f, 94f, 4f)
                ).map { (x, y, radius) ->
                    GuidePrimitive.Ellipse(
                        center = Point(x, y),
                        radiusX = radius,
                        radiusY = radius,
                        role = GuideRole.CONSTRUCTION
                    )
                }
            )
        }
    }

    private fun threeQuarter(showToes: Boolean): List<GuidePrimitive> = buildList {
        fun shift(point: Point): Point = Point(
            x = CENTER_X + (point.x - CENTER_X) * 0.92f + (point.y - 60f) * 0.06f,
            y = point.y
        )
        addAll(front(showToes = false).map { primitive -> primitive.shift(::shift) })
        add(
            GuidePrimitive.Line(shift(Point(24f, 74f)), shift(Point(76f, 74f)), GuideRole.MEASUREMENT)
        )
        if (showToes) {
            addAll(
                listOf(
                    Triple(29f, 97f, 6f),
                    Triple(40f, 102f, 7f),
                    Triple(51f, 103f, 7f),
                    Triple(62f, 101f, 6f),
                    Triple(71f, 96f, 5f)
                ).map { (x, y, radius) ->
                    GuidePrimitive.Ellipse(
                        center = shift(Point(x, y)),
                        radiusX = radius,
                        radiusY = radius,
                        role = GuideRole.CONSTRUCTION
                    )
                }
            )
        }
    }

    private fun GuidePrimitive.shift(transform: (Point) -> Point): GuidePrimitive = when (this) {
        is GuidePrimitive.Line -> copy(start = transform(start), end = transform(end))
        is GuidePrimitive.Polyline -> copy(points = points.map(transform))
        is GuidePrimitive.Ellipse -> copy(center = transform(center))
        is GuidePrimitive.Arc -> copy(center = transform(center))
        is GuidePrimitive.Crosshair -> copy(center = transform(center))
        is GuidePrimitive.Face -> copy(points = points.map(transform))
    }

    private fun outline(points: List<Point>) = GuidePrimitive.Polyline(
        points = points,
        closed = true,
        role = GuideRole.SILHOUETTE
    )
}
