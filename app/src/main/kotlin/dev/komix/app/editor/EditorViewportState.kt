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

    fun fitPage(spec: PageSpec, widthPx: Float, heightPx: Float, paddingPx: Float) {
        val fitted = PageViewport.fit(spec, widthPx, heightPx, paddingPx)
        pageFitScale = fitted.scale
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
        sceneViewport = PageViewport(
            scale = fitted.scale,
            offsetX = fitted.offsetX - content.x * fitted.scale,
            offsetY = fitted.offsetY - content.y * fitted.scale
        )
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
    }
}
