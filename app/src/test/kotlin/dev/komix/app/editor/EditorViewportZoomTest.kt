package dev.komix.app.editor

import dev.komix.app.data.SampleDocument
import dev.komix.core.model.PageSpec
import dev.komix.core.model.Point
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class EditorViewportZoomTest {
    @Test
    fun `page zoom in out reset keeps the viewport centre anchored`() {
        val viewports = EditorViewportState()
        viewports.fitPage(PageSpec(200f, 200f), widthPx = 400f, heightPx = 400f, paddingPx = 0f)
        val fitted = requireNotNull(viewports.pageViewport)
        val centre = Point(200f, 200f)
        val before = fitted.screenToPage(centre)

        viewports.zoomIn(EditorMode.PAGE_LAYOUT)

        assertTrue(viewports.zoomRatio(EditorMode.PAGE_LAYOUT) > 1.2f)
        val zoomed = requireNotNull(viewports.pageViewport)
        val after = zoomed.screenToPage(centre)
        assertEquals(before.x, after.x, 0.01f)
        assertEquals(before.y, after.y, 0.01f)

        viewports.zoomOut(EditorMode.PAGE_LAYOUT)
        assertEquals(1f, viewports.zoomRatio(EditorMode.PAGE_LAYOUT), 0.001f)
        viewports.zoomIn(EditorMode.PAGE_LAYOUT)
        viewports.resetZoom(EditorMode.PAGE_LAYOUT)
        assertEquals(fitted, viewports.pageViewport)
    }

    @Test
    fun `scene zoom clamps at fit and maximum detail`() {
        val panel = SampleDocument.create().panels.first()
        val viewports = EditorViewportState()
        viewports.fitScene(panel, widthPx = 600f, heightPx = 500f, paddingPx = 0f)
        assertFalse(viewports.canZoomOut(EditorMode.PANEL_FOCUS))
        assertTrue(viewports.canZoomIn(EditorMode.PANEL_FOCUS))

        repeat(30) { viewports.zoomIn(EditorMode.PANEL_FOCUS) }
        assertEquals(8f, viewports.zoomRatio(EditorMode.PANEL_FOCUS), 0.001f)
        assertFalse(viewports.canZoomIn(EditorMode.PANEL_FOCUS))

        repeat(30) { viewports.zoomOut(EditorMode.PANEL_FOCUS) }
        assertEquals(1f, viewports.zoomRatio(EditorMode.PANEL_FOCUS), 0.001f)
        assertFalse(viewports.canZoomOut(EditorMode.PANEL_FOCUS))
    }
}
