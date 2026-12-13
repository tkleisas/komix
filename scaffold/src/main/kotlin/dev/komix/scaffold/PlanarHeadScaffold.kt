@file:Suppress("MagicNumber")

package dev.komix.scaffold

import dev.komix.core.model.PlanarHeadView
import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldSpec

/** An Asaro-style planar head made from vector facets. */
object PlanarHeadScaffold {
    private const val CENTER_X = 50f
    private const val CHIN_Y = 112f

    fun build(spec: ScaffoldSpec.PlanarHead): ScaffoldDisplayList {
        val primitives = when (spec.view) {
            PlanarHeadView.FRONT -> front(spec.showPlanes)
            PlanarHeadView.THREE_QUARTER -> threeQuarter(spec.showPlanes)
            PlanarHeadView.PROFILE -> profile(spec.showPlanes)
        }
        return ScaffoldDisplayList(primitives)
    }

    private fun front(showPlanes: Boolean): List<GuidePrimitive> = buildList {
        add(outline(frontOutline()))
        add(GuidePrimitive.Line(Point(CENTER_X, 6f), Point(CENTER_X, CHIN_Y)))
        add(GuidePrimitive.Line(Point(20f, 50f), Point(80f, 50f)))
        add(GuidePrimitive.Line(Point(38f, 82f), Point(62f, 82f)))
        if (showPlanes) {
            addAll(frontFacets())
        }
    }

    private fun threeQuarter(showPlanes: Boolean): List<GuidePrimitive> {
        val shear = 7f
        fun shift(point: Point): Point = Point(
            x = CENTER_X + (point.x - CENTER_X) * 0.9f + (point.y - 50f) * 0.035f + shear,
            y = point.y
        )
        return buildList {
            add(outline(frontOutline().map(::shift)))
            add(GuidePrimitive.Line(shift(Point(CENTER_X, 6f)), shift(Point(CENTER_X, CHIN_Y))))
            if (showPlanes) {
                addAll(frontFacets().map { polygon(it.points.map(::shift)) })
                add(
                    polygon(
                        listOf(
                            shift(Point(80f, 40f)),
                            shift(Point(90f, 52f)),
                            shift(Point(84f, 72f)),
                            shift(Point(74f, 62f))
                        )
                    )
                )
            }
        }
    }

    private fun profile(showPlanes: Boolean): List<GuidePrimitive> = buildList {
        val outline = listOf(
            Point(34f, 8f),
            Point(58f, 6f),
            Point(72f, 20f),
            Point(74f, 40f),
            Point(62f, 54f),
            Point(74f, 62f),
            Point(66f, 72f),
            Point(56f, 76f),
            Point(60f, 92f),
            Point(50f, 108f),
            Point(34f, 100f),
            Point(28f, 72f),
            Point(26f, 40f)
        )
        add(outline(outline))
        add(GuidePrimitive.Line(Point(34f, 8f), Point(50f, 108f), GuideRole.LANDMARK))
        if (showPlanes) {
            add(polygon(listOf(Point(34f, 8f), Point(58f, 6f), Point(54f, 30f), Point(36f, 34f))))
            add(polygon(listOf(Point(36f, 34f), Point(54f, 30f), Point(58f, 50f), Point(38f, 52f))))
            add(polygon(listOf(Point(38f, 52f), Point(58f, 50f), Point(62f, 54f), Point(56f, 62f))))
            add(polygon(listOf(Point(56f, 62f), Point(66f, 72f), Point(56f, 76f), Point(46f, 70f))))
            add(polygon(listOf(Point(46f, 70f), Point(56f, 76f), Point(60f, 92f), Point(50f, 108f), Point(40f, 92f))))
        }
    }

    private fun frontOutline(): List<Point> = listOf(
        Point(50f, 6f),
        Point(28f, 18f),
        Point(18f, 40f),
        Point(20f, 72f),
        Point(32f, 100f),
        Point(50f, CHIN_Y),
        Point(68f, 100f),
        Point(80f, 72f),
        Point(82f, 40f),
        Point(72f, 18f)
    )

    private fun frontFacets(): List<GuidePrimitive.Polyline> = listOf(
        polygon(
            listOf(Point(50f, 6f), Point(28f, 18f), Point(35f, 40f), Point(50f, 42f), Point(65f, 40f), Point(72f, 18f))
        ),
        polygon(listOf(Point(20f, 45f), Point(35f, 40f), Point(50f, 42f), Point(50f, 50f), Point(30f, 54f))),
        polygon(listOf(Point(50f, 42f), Point(65f, 40f), Point(80f, 45f), Point(70f, 54f), Point(50f, 50f))),
        polygon(listOf(Point(50f, 42f), Point(45f, 55f), Point(50f, 72f), Point(55f, 55f))),
        polygon(listOf(Point(40f, 72f), Point(50f, 80f), Point(60f, 72f), Point(50f, 68f))),
        polygon(listOf(Point(20f, 45f), Point(30f, 54f), Point(40f, 72f), Point(30f, 90f), Point(20f, 72f))),
        polygon(listOf(Point(80f, 45f), Point(70f, 54f), Point(60f, 72f), Point(70f, 90f), Point(80f, 72f))),
        polygon(listOf(Point(32f, 100f), Point(50f, CHIN_Y), Point(50f, 92f), Point(40f, 72f), Point(30f, 90f))),
        polygon(listOf(Point(68f, 100f), Point(50f, CHIN_Y), Point(50f, 92f), Point(60f, 72f), Point(70f, 90f)))
    )

    private fun outline(points: List<Point>) = GuidePrimitive.Polyline(
        points = points,
        closed = true,
        role = GuideRole.SILHOUETTE
    )

    private fun polygon(points: List<Point>) = GuidePrimitive.Polyline(
        points = points,
        closed = true,
        role = GuideRole.CONSTRUCTION
    )
}
