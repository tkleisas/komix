package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.komix.core.model.PageSpec
import dev.komix.core.model.PageViewport
import dev.komix.core.model.Panel
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt

/** Page and scene viewports for the editor. Navigation is not document state. */
class EditorViewportState {
    var pageViewport: PageViewport? by mutableStateOf(null)
        private set

    var sceneViewport: PageViewport? by mutableStateOf(null)
        private set

    private var pageFitScale = 1f
    private var sceneFitScale = 1f
    private var pageFitViewport: PageViewport? = null
    private var sceneFitViewport: PageViewport? = null
    private var pageWidthPx = 1f
    private var pageHeightPx = 1f
    private var sceneWidthPx = 1f
    private var sceneHeightPx = 1f

    fun fitPage(spec: PageSpec, widthPx: Float, heightPx: Float, paddingPx: Float) {
        val fitted = PageViewport.fit(spec, widthPx, heightPx, paddingPx)
        pageFitScale = fitted.scale
        pageFitViewport = fitted
        pageWidthPx = widthPx
        pageHeightPx = heightPx
        pageViewport = fitted
    }

    fun transformPage(focus: Point, zoomFactor: Float, pan: Point) {
        val current = pageViewport ?: return
        pageViewport = current.zoomAndPan(
            focus = focus,
            zoomFactor = zoomFactor,
            pan = pan,
            minScale = pageFitScale,
            maxScale = pageFitScale * MAX_ZOOM
        )
    }

    fun fitScene(panel: Panel, widthPx: Float, heightPx: Float, paddingPx: Float) {
        val content = sceneContentBounds(panel)
        val fitted = PageViewport.fit(
            spec = PageSpec(content.width, content.height),
            containerWidthPx = widthPx,
            containerHeightPx = heightPx,
            paddingPx = paddingPx
        )
        sceneFitScale = fitted.scale
        val viewport = PageViewport(
            scale = fitted.scale,
            offsetX = fitted.offsetX - content.x * fitted.scale,
            offsetY = fitted.offsetY - content.y * fitted.scale
        )
        sceneFitViewport = viewport
        sceneWidthPx = widthPx
        sceneHeightPx = heightPx
        sceneViewport = viewport
    }

    fun transformScene(focus: Point, zoomFactor: Float, pan: Point) {
        val current = sceneViewport ?: return
        sceneViewport = current.zoomAndPan(
            focus = focus,
            zoomFactor = zoomFactor,
            pan = pan,
            minScale = sceneFitScale,
            maxScale = sceneFitScale * MAX_ZOOM
        )
    }

    fun clearScene() {
        sceneViewport = null
        sceneFitViewport = null
        sceneFitScale = 1f
    }

    fun zoomIn(mode: EditorMode) = zoom(mode, ZOOM_STEP)

    fun zoomOut(mode: EditorMode) = zoom(mode, 1f / ZOOM_STEP)

    fun resetZoom(mode: EditorMode) {
        when (mode) {
            EditorMode.PAGE_LAYOUT -> pageViewport = pageFitViewport
            EditorMode.PANEL_FOCUS -> sceneViewport = sceneFitViewport
        }
    }

    fun zoomRatio(mode: EditorMode): Float = when (mode) {
        EditorMode.PAGE_LAYOUT -> (pageViewport?.scale ?: pageFitScale) / pageFitScale
        EditorMode.PANEL_FOCUS -> (sceneViewport?.scale ?: sceneFitScale) / sceneFitScale
    }

    fun canZoomIn(mode: EditorMode): Boolean = zoomRatio(mode) < MAX_ZOOM - ZOOM_EPSILON

    fun canZoomOut(mode: EditorMode): Boolean = zoomRatio(mode) > 1f + ZOOM_EPSILON

    private fun zoom(mode: EditorMode, factor: Float) {
        when (mode) {
            EditorMode.PAGE_LAYOUT -> transformPage(
                focus = Point(pageWidthPx / 2f, pageHeightPx / 2f),
                zoomFactor = factor,
                pan = Point.Zero
            )

            EditorMode.PANEL_FOCUS -> transformScene(
                focus = Point(sceneWidthPx / 2f, sceneHeightPx / 2f),
                zoomFactor = factor,
                pan = Point.Zero
            )
        }
    }

    private fun sceneContentBounds(panel: Panel): RectPt {
        var bounds = RectPt(0f, 0f, panel.frame.width, panel.frame.height)
        panel.scene.layers.forEach { layer ->
            layer.items.forEach { item -> bounds = bounds.union(item.bounds) }
        }
        return bounds
    }

    private companion object {
        const val MAX_ZOOM = 8f
        const val ZOOM_STEP = 1.25f
        const val ZOOM_EPSILON = 0.01f
    }
}
