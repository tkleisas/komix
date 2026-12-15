package dev.komix.render

import android.graphics.Color
import dev.komix.core.model.ColorFill
import dev.komix.core.model.FillShape
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.Panel
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import dev.komix.core.model.ToneFill
import dev.komix.core.model.contains

/** Result of tapping an existing fill with the bucket tool. */
data class FillHit(val layerId: LayerId, val itemId: ItemId, val colorArgb: Int)

/** Finds the topmost visible fill under a scene point for later recolouring. */
object FillHitTester {
    private const val MASK_ALPHA_THRESHOLD = 16

    @Suppress("CyclomaticComplexMethod", "NestedBlockDepth")
    fun findFill(panel: Panel, scenePoint: Point): FillHit? {
        val layers = panel.scene.layers
            .filter { it.visible && (it.kind == LayerKind.COLOUR || it.kind == LayerKind.TONE) }
            .sortedByDescending { it.z }
        for (layer in layers) {
            for (item in layer.items.sortedByDescending { it.z }) {
                val colorArgb = when (item) {
                    is ColorFill -> if (item.hitTest(scenePoint)) item.colorArgb else null
                    is ToneFill -> if (item.hitTest(scenePoint)) item.tone.foregroundArgb else null
                    else -> null
                }
                if (colorArgb != null) {
                    return FillHit(layer.id, item.id, colorArgb)
                }
            }
        }
        return null
    }

    private fun ColorFill.hitTest(point: Point): Boolean = shape.hitTest(bounds, expandPt, point)

    private fun ToneFill.hitTest(point: Point): Boolean = shape.hitTest(bounds, expandPt, point)

    private fun FillShape.hitTest(bounds: RectPt, expandPt: Float, point: Point): Boolean {
        if (expandPt > 0f) {
            if (!bounds.expanded(expandPt).contains(point)) return false
        }
        return when (this) {
            FillShape.Bounds -> true
            is FillShape.Mask -> maskContains(this, bounds, point)
            is FillShape.Polygon -> contains(point, bounds)
        }
    }

    @Suppress("ReturnCount")
    private fun maskContains(shape: FillShape.Mask, bounds: RectPt, point: Point): Boolean {
        if (!bounds.contains(point)) return false
        val bitmap = FillMaskCache.bitmap(shape.pngBase64) ?: return false
        val x = ((point.x - bounds.x) / bounds.width * bitmap.width)
            .toInt()
            .coerceIn(0, bitmap.width - 1)
        val y = ((point.y - bounds.y) / bounds.height * bitmap.height)
            .toInt()
            .coerceIn(0, bitmap.height - 1)
        return Color.alpha(bitmap.getPixel(x, y)) > MASK_ALPHA_THRESHOLD
    }
}
