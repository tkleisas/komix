package dev.komix.render

import android.graphics.Canvas
import dev.komix.core.model.PanelScene

/** Viewport for editing one scene full-screen, independent of its page panel. */
data class SceneRenderView(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val showGuides: Boolean = false,
    val traceMode: Boolean = false
) {
    init {
        require(scale.isFinite() && scale > 0f) { "Scene render scale must be positive" }
        require(offsetX.isFinite() && offsetY.isFinite()) { "Scene render offset must be finite" }
    }
}

private const val TRACE_INK_ALPHA = 0.28f

/** Draws a scene canvas alone, used by full-screen panel focus. */
object SceneRenderer {
    fun draw(canvas: Canvas, scene: PanelScene, view: SceneRenderView) {
        canvas.save()
        canvas.translate(view.offsetX, view.offsetY)
        canvas.scale(view.scale, view.scale)
        ScenePainter.drawLayers(
            canvas = canvas,
            scene = scene,
            options = ScenePainter.ScenePaintOptions(
                inkScale = view.scale,
                showGuides = view.showGuides,
                inkAlpha = if (view.traceMode) TRACE_INK_ALPHA else 1f
            )
        )
        canvas.restore()
    }
}
