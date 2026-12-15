package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FillTest {
    @Test
    fun `polygon bounds enclose all points`() {
        val shape = FillShape.Polygon(
            listOf(Point(10f, 20f), Point(40f, 5f), Point(25f, 60f))
        )

        assertEquals(RectPt(10f, 5f, 30f, 55f), shape.bounds())
    }

    @Test
    fun `fill shapes hit test points inside their geometry`() {
        val bounds = RectPt(10f, 5f, 30f, 55f)
        val polygon = FillShape.Polygon(
            listOf(Point(10f, 20f), Point(40f, 5f), Point(25f, 60f))
        )

        assertEquals(true, FillShape.Bounds.contains(Point(20f, 20f), bounds))
        assertEquals(false, FillShape.Bounds.contains(Point(5f, 20f), bounds))
        assertEquals(true, polygon.contains(Point(24f, 24f), bounds))
        assertEquals(false, polygon.contains(Point(12f, 55f), bounds))
        assertEquals(true, FillShape.Mask("mask").contains(Point(20f, 20f), bounds))
    }

    @Test
    fun `polygon requires three points`() {
        assertFailsWith<IllegalArgumentException> {
            FillShape.Polygon(listOf(Point(1f, 1f), Point(2f, 2f)))
        }
    }

    @Test
    fun `flat colour fill keeps its colour and blend`() {
        val fill = ColorFill(
            id = ItemId("colour"),
            z = 0,
            bounds = RectPt(0f, 0f, 100f, 80f),
            colorArgb = 0xFFCC2222.toInt(),
            opacity = 0.8f,
            blendMode = FillBlendMode.MULTIPLY
        )

        assertEquals(0xFFCC2222.toInt(), fill.colorArgb)
        assertEquals(0.8f, fill.opacity)
        assertEquals(FillBlendMode.MULTIPLY, fill.blendMode)
    }

    @Test
    fun `fill opacity is bounded`() {
        assertFailsWith<IllegalArgumentException> {
            ColorFill(
                id = ItemId("colour"),
                z = 0,
                bounds = RectPt(0f, 0f, 10f, 10f),
                colorArgb = 0,
                opacity = 1.2f
            )
        }
        assertFailsWith<IllegalArgumentException> {
            ToneFill(
                id = ItemId("tone"),
                z = 0,
                bounds = RectPt(0f, 0f, 10f, 10f),
                opacity = -0.1f
            )
        }
    }

    @Test
    fun `fill edge controls are bounded`() {
        assertFailsWith<IllegalArgumentException> {
            ColorFill(
                id = ItemId("colour"),
                z = 0,
                bounds = RectPt(0f, 0f, 10f, 10f),
                colorArgb = 0,
                expandPt = 30f
            )
        }
        assertFailsWith<IllegalArgumentException> {
            ToneFill(
                id = ItemId("tone"),
                z = 0,
                bounds = RectPt(0f, 0f, 10f, 10f),
                featherPt = -1f
            )
        }
    }

    @Test
    fun `tone coverage is bounded and dot gain is validated`() {
        assertFailsWith<IllegalArgumentException> { ToneSpec(coverage = 1.5f) }
        assertFailsWith<IllegalArgumentException> { ToneSpec(dotGain = 2f) }
        assertEquals(0.35f, ToneSpec(coverage = 0.35f).coverage)
    }
}
