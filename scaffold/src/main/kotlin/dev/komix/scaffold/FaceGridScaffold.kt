package dev.komix.scaffold

import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldSpec

/** A standalone face-proportion grid that can sit over an existing drawing. */
object FaceGridScaffold {
    @Suppress("MagicNumber") // Canonical construction coordinates.
    fun build(spec: ScaffoldSpec.FaceGrid): ScaffoldDisplayList = buildList {
        add(GuidePrimitive.Line(Point(50f, 4f), Point(50f, 112f)))
        add(GuidePrimitive.Line(Point(10f, 30f), Point(90f, 30f)))
        add(GuidePrimitive.Line(Point(10f, 52f), Point(90f, 52f)))
        add(GuidePrimitive.Line(Point(10f, 60f), Point(90f, 60f)))
        add(GuidePrimitive.Line(Point(35f, 86f), Point(65f, 86f)))
        add(GuidePrimitive.Line(Point(38f, 100f), Point(62f, 100f)))
        add(
            GuidePrimitive.Polyline(
                points = listOf(
                    Point(7f, 58f),
                    Point(20f, 100f),
                    Point(50f, 112f),
                    Point(80f, 100f),
                    Point(93f, 58f)
                ),
                role = GuideRole.SILHOUETTE
            )
        )

        if (spec.showEyeColumns) {
            listOf(5f, 23f, 41f, 59f, 77f, 95f).forEach { x ->
                add(
                    GuidePrimitive.Line(
                        start = Point(x, 52f),
                        end = Point(x, 72f),
                        role = GuideRole.MEASUREMENT
                    )
                )
            }
        }

        if (spec.showEarLines) {
            add(GuidePrimitive.Ellipse(Point(7f, 68f), 3.5f, 16f, role = GuideRole.LANDMARK))
            add(GuidePrimitive.Ellipse(Point(93f, 68f), 3.5f, 16f, role = GuideRole.LANDMARK))
        }
    }.let(::ScaffoldDisplayList)
}
