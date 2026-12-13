package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeometryTest {
    @Test
    fun `rect contains its edges and center`() {
        val rect = RectPt(10f, 20f, 100f, 50f)

        assertTrue(rect.contains(Point(10f, 20f)))
        assertTrue(rect.contains(Point(110f, 70f)))
        assertTrue(rect.contains(rect.center))
        assertFalse(rect.contains(Point(9.9f, 20f)))
    }

    @Test
    fun `rect translates and unions`() {
        val first = RectPt(0f, 0f, 10f, 10f)
        val second = RectPt(20f, 5f, 10f, 10f)

        assertEquals(RectPt(5f, 7f, 10f, 10f), first.translated(5f, 7f))
        assertEquals(RectPt(0f, 0f, 30f, 15f), first.union(second))
    }

    @Test
    fun `inset collapses to null instead of an invalid rect`() {
        val rect = RectPt(0f, 0f, 10f, 10f)

        assertEquals(RectPt(2f, 2f, 6f, 6f), rect.inset(2f))
        assertNull(rect.inset(5f))
    }

    @Test
    fun `invalid rects are rejected`() {
        assertFailsWith<IllegalArgumentException> { RectPt(0f, 0f, 0f, 10f) }
        assertFailsWith<IllegalArgumentException> { RectPt(0f, 0f, 10f, -1f) }
        assertFailsWith<IllegalArgumentException> { Point(Float.NaN, 0f) }
    }

    @Test
    fun `viewport fit centers the page and round-trips points`() {
        val spec = PageSpec(100f, 200f)
        val viewport = PageViewport.fit(spec, containerWidthPx = 300f, containerHeightPx = 400f)

        assertEquals(2f, viewport.scale)
        assertEquals(50f, viewport.offsetX)
        assertEquals(0f, viewport.offsetY)

        val pagePoint = Point(25f, 80f)
        val screen = viewport.pageToScreen(pagePoint)
        assertEquals(pagePoint, viewport.screenToPage(screen))
    }

    @Test
    fun `panel scene view maps to the frame and back`() {
        val panel = testPage().panel(panelId)
        assertNotNull(panel)

        val sceneOrigin = Point(5f, 6f)
        assertEquals(Point(10f, 20f), panel.sceneToPage(sceneOrigin))
        assertEquals(Point(20f, 40f), panel.sceneToPage(Point(10f, 16f)))
        assertEquals(sceneOrigin, panel.pageToScene(panel.sceneToPage(sceneOrigin)))
        assertEquals(RectPt(5f, 6f, 100f, 75f), panel.visibleSceneBounds())
    }

    @Test
    fun `viewport zoom keeps the focal page point fixed`() {
        val viewport = PageViewport(scale = 2f, offsetX = 50f, offsetY = 20f)
        val focus = Point(160f, 140f)
        val pagePoint = viewport.screenToPage(focus)

        val transformed = viewport.zoomAndPan(
            focus = focus,
            zoomFactor = 1.5f,
            pan = Point.Zero,
            minScale = 1f,
            maxScale = 8f
        )

        assertEquals(3f, transformed.scale)
        assertEquals(pagePoint, transformed.screenToPage(focus))
    }

    @Test
    fun `viewport pan applies once and zoom is clamped`() {
        val viewport = PageViewport(scale = 2f, offsetX = 50f, offsetY = 20f)

        val panned = viewport.zoomAndPan(
            focus = Point(100f, 100f),
            zoomFactor = 1f,
            pan = Point(15f, -10f),
            minScale = 1f,
            maxScale = 8f
        )
        val zoomedOut = viewport.zoomAndPan(
            focus = Point(100f, 100f),
            zoomFactor = 0.1f,
            pan = Point.Zero,
            minScale = 1f,
            maxScale = 8f
        )

        assertEquals(PageViewport(scale = 2f, offsetX = 65f, offsetY = 10f), panned)
        assertEquals(1f, zoomedOut.scale)
    }

    @Test
    fun `viewport transform rejects invalid values`() {
        val viewport = PageViewport(scale = 2f, offsetX = 0f, offsetY = 0f)

        assertFailsWith<IllegalArgumentException> {
            viewport.zoomAndPan(Point.Zero, Float.NaN, Point.Zero, 1f, 8f)
        }
        assertFailsWith<IllegalArgumentException> {
            viewport.zoomAndPan(Point.Zero, 1f, Point.Zero, 8f, 1f)
        }
    }

    @Test
    fun `page viewport rejects invalid containers`() {
        assertFailsWith<IllegalArgumentException> {
            PageViewport.fit(PageSpec.A4Portrait, containerWidthPx = 0f, containerHeightPx = 10f)
        }
        assertFailsWith<IllegalArgumentException> {
            PageViewport(scale = 0f, offsetX = 0f, offsetY = 0f)
        }
    }
}
