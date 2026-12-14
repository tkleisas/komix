package dev.komix.render

import android.graphics.Canvas
import android.graphics.Matrix
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.ColorFill
import dev.komix.core.model.InkStroke
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PanelScene
import dev.komix.core.model.ReferenceImageBlock
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.SceneItem
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.ToneFill
import kotlin.math.roundToInt

/** Draws scene layers/items. The caller has already applied the scene transform. */
object ScenePainter {
    private const val ALPHA_MAX = 255f

    fun drawLayers(canvas: Canvas, scene: PanelScene, options: ScenePaintOptions) {
        val context = LayerContext(
            inkScale = options.inkScale,
            showGuides = options.showGuides,
            inkAlpha = options.inkAlpha,
            inkRenderer = CanvasStrokeRenderer.create(),
            tonePattern = options.tonePattern,
            outlineText = options.outlineText
        )
        scene.layers
            .sortedWith(
                compareBy(
                    { if (options.showGuides && it.kind == LayerKind.GUIDES) 1 else 0 },
                    { it.z }
                )
            )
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
                displayList = ScaffoldRenderCache.displayList(item),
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

            is BubbleBlock -> BubblePainter.draw(canvas, item, context.outlineText)

            is ReferenceImageBlock -> ReferenceImagePainter.draw(canvas, item)
        }
    }

    data class ScenePaintOptions(
        val inkScale: Float,
        val showGuides: Boolean = false,
        val inkAlpha: Float = 1f,
        val tonePattern: TonePatternTransform = TonePatternTransform(),
        val outlineText: Boolean = false
    )

    private data class LayerContext(
        val inkScale: Float,
        val showGuides: Boolean,
        val inkAlpha: Float,
        val inkRenderer: CanvasStrokeRenderer,
        val tonePattern: TonePatternTransform,
        val outlineText: Boolean
    )
}
