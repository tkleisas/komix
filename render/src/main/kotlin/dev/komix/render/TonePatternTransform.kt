package dev.komix.render

import dev.komix.core.model.Panel

/**
 * Maps page-space tone cells into the coordinate space a scene is drawn in.
 * [scale] converts page points to scene points; [offsetX]/[offsetY] are the
 * scene coordinates of page origin (0,0).
 */
data class TonePatternTransform(val scale: Float = 1f, val offsetX: Float = 0f, val offsetY: Float = 0f) {
    init {
        require(scale.isFinite() && scale > 0f) { "Tone pattern scale must be positive" }
        require(offsetX.isFinite() && offsetY.isFinite()) { "Tone pattern offset must be finite" }
    }

    companion object {
        fun fromPanel(panel: Panel): TonePatternTransform {
            val view = panel.scene.view
            return TonePatternTransform(
                scale = 1f / view.scale,
                offsetX = view.originXpt - panel.frame.x / view.scale,
                offsetY = view.originYpt - panel.frame.y / view.scale
            )
        }
    }
}
