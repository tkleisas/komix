package dev.komix.render

import android.graphics.Canvas
import android.graphics.Matrix
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.ColorFill
import dev.komix.core.model.InkStroke
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PanelScene
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.SceneItem
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.ToneFill
import dev.komix.scaffold.ScaffoldEngine
import kotlin.math.roundToInt

/** Draws scene layers/items. The caller has already applied the scene transform. */
object ScenePainter {
    private const val ALPHA_MAX = 255f

    fun drawLayers(
        canvas: Canvas,
        scene: PanelScene,
        inkScale: Float,
        showGuides: Boolean,
        inkAlpha: Float = 1f,
        tonePattern: TonePatternTransform = TonePatternTransform()
    ) {
        val context = LayerContext(
            inkScale = inkScale,
            showGuides = showGuides,
            inkAlpha = inkAlpha,
            inkRenderer = CanvasStrokeRenderer.create(),
            tonePattern = tonePattern
        )
        scene.layers
            .sortedWith(compareBy({ if (showGuides && it.kind == LayerKind.GUIDES) 1 else 0 }, { it.z }))
            .forEach { layer -> drawLayer(canvas, layer, context) }
    }

    private fun drawLayer(canvas: Canvas, layer: SceneLayer, context: LayerContext) {
        val guidesVisible = layer.kind != LayerKind.GUIDES || context.showGuides
        val layerAlpha = if (layer.kind == LayerKind.INK) context.inkAlpha else 1f
        val opacity = (layer.opacity * layerAlpha).coerceIn(0f, 1f)
        if (!layer.visible || !guidesVisible || opacity <= 0f) return

        canvas.save()
        if (opacity < 1f) {
            canvas.saveLayerAlpha(null, (opacity * ALPHA_MAX).roundToInt())
        }
        layer.items.sortedBy { it.z }.forEach { item ->
            drawItem(canvas, item, context)
        }
        if (opacity < 1f) {
            canvas.restore()
        }
        canvas.restore()
    }

    private fun drawItem(canvas: Canvas, item: SceneItem, context: LayerContext) {
        when (item) {
            is ScaffoldBlock -> ScaffoldPainter.draw(
                canvas = canvas,
                displayList = ScaffoldEngine.build(item),
                style = item.style
            )

            is InkStroke -> {
                val stroke = InkStrokeDecoder.decode(item) ?: return
                val matrix = Matrix().apply { setScale(context.inkScale, context.inkScale) }
                canvas.save()
                context.inkRenderer.draw(canvas, stroke, matrix)
                canvas.restore()
            }

            is ColorFill -> FillPainter.drawColor(canvas, item)

            is ToneFill -> FillPainter.drawTone(canvas, item, context.tonePattern)

            is BubbleBlock -> BubblePainter.draw(canvas, item)
        }
    }

    private data class LayerContext(
        val inkScale: Float,
        val showGuides: Boolean,
        val inkAlpha: Float,
        val inkRenderer: CanvasStrokeRenderer,
        val tonePattern: TonePatternTransform
    )
}
