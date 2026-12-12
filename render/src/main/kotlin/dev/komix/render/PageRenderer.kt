package dev.komix.render

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import dev.komix.core.model.BorderStyle
import dev.komix.core.model.ComicPage
import dev.komix.core.model.InkStroke
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageBackground
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.SceneBackground
import dev.komix.core.model.SceneItem
import dev.komix.scaffold.ScaffoldEngine
import kotlin.math.roundToInt

/** Page-scale viewport and editor/export options for a render pass. */
data class PageRenderView(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val showGuides: Boolean = false,
    val activePanelId: PanelId? = null
) {
    init {
        require(scale.isFinite() && scale > 0f) { "Page render scale must be positive" }
        require(offsetX.isFinite() && offsetY.isFinite()) { "Page render offset must be finite" }
    }
}

/**
 * The shared page compositor. The editor and every export call this; guides are
 * skipped when [PageRenderView.showGuides] is false and never belong to exported
 * content.
 */
object PageRenderer {
    private const val ACTIVE_PANEL_COLOR = 0xFF2B6CB0.toInt()
    private const val ACTIVE_PANEL_WIDTH_PT = 1.5f
    private const val ACTIVE_DASH_ON_PT = 6f
    private const val ACTIVE_DASH_OFF_PT = 4f
    private const val ALPHA_MAX = 255f
    private const val DOUBLE_BORDER_INSET_FACTOR = 2f
    private const val DOUBLE_BORDER_WIDTH_FACTOR = 0.6f
    private const val SCENE_WHITE = 0xFFFFFFFF.toInt()

    fun draw(canvas: Canvas, page: ComicPage, view: PageRenderView) {
        val inkRenderer = CanvasStrokeRenderer.create()
        canvas.save()
        canvas.translate(view.offsetX, view.offsetY)
        canvas.scale(view.scale, view.scale)
        drawPageBackground(canvas, page)
        page.panels.sortedBy { it.z }.forEach { panel ->
            drawPanel(
                canvas = canvas,
                panel = panel,
                view = view,
                active = panel.id == view.activePanelId,
                inkRenderer = inkRenderer
            )
        }
        canvas.restore()
    }

    private fun drawPageBackground(canvas: Canvas, page: ComicPage) {
        val color = when (val background = page.background) {
            is PageBackground.Paper -> background.colorArgb
            PageBackground.Transparent -> return
        }
        canvas.drawRect(
            0f,
            0f,
            page.spec.widthPt,
            page.spec.heightPt,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        )
    }

    private fun drawPanel(
        canvas: Canvas,
        panel: Panel,
        view: PageRenderView,
        active: Boolean,
        inkRenderer: CanvasStrokeRenderer
    ) {
        val content = panel.frame.inset(panel.border.insetPt) ?: panel.frame
        canvas.save()
        canvas.clipRect(content.x, content.y, content.right, content.bottom)
        drawSceneBackground(canvas, panel, content)

        canvas.save()
        canvas.translate(panel.frame.x, panel.frame.y)
        canvas.scale(panel.scene.view.scale, panel.scene.view.scale)
        canvas.translate(-panel.scene.view.originXpt, -panel.scene.view.originYpt)
        drawSceneLayers(canvas, panel, view, inkRenderer)
        canvas.restore()
        canvas.restore()

        drawPanelBorder(canvas, panel)
        if (active) {
            drawActivePanel(canvas, panel)
        }
    }

    private fun drawSceneBackground(canvas: Canvas, panel: Panel, content: RectPt) {
        val color = when (val background = panel.scene.background) {
            SceneBackground.White -> SCENE_WHITE
            is SceneBackground.Solid -> background.colorArgb
            SceneBackground.Transparent -> return
        }
        canvas.drawRect(
            content.x,
            content.y,
            content.right,
            content.bottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        )
    }

    private fun drawSceneLayers(canvas: Canvas, panel: Panel, view: PageRenderView, inkRenderer: CanvasStrokeRenderer) {
        panel.scene.layers.sortedBy { it.z }.forEach { layer ->
            if (!layer.visible) return@forEach
            if (layer.kind == LayerKind.GUIDES && !view.showGuides) return@forEach
            val opacity = layer.opacity.coerceIn(0f, 1f)
            if (opacity <= 0f) return@forEach

            canvas.save()
            if (opacity < 1f) {
                canvas.saveLayerAlpha(null, (opacity * ALPHA_MAX).roundToInt())
            }
            layer.items.sortedBy { it.z }.forEach { item ->
                drawItem(canvas, panel, item, view, inkRenderer)
            }
            if (opacity < 1f) {
                canvas.restore()
            }
            canvas.restore()
        }
    }

    private fun drawItem(
        canvas: Canvas,
        panel: Panel,
        item: SceneItem,
        view: PageRenderView,
        inkRenderer: CanvasStrokeRenderer
    ) {
        when (item) {
            is ScaffoldBlock -> ScaffoldPainter.draw(
                canvas = canvas,
                displayList = ScaffoldEngine.build(item),
                style = item.style
            )

            is InkStroke -> {
                val stroke = InkStrokeDecoder.decode(item) ?: return
                val scale = view.scale * panel.scene.view.scale
                val matrix = Matrix().apply { setScale(scale, scale) }
                canvas.save()
                inkRenderer.draw(canvas, stroke, matrix)
                canvas.restore()
            }
        }
    }

    private fun drawPanelBorder(canvas: Canvas, panel: Panel) {
        if (panel.border.style == BorderStyle.NONE) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = panel.border.colorArgb
            strokeWidth = panel.border.widthPt
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val frame = panel.frame
        canvas.drawRect(frame.x, frame.y, frame.right, frame.bottom, paint)
        if (panel.border.style == BorderStyle.DOUBLE) {
            val inset = panel.border.widthPt * DOUBLE_BORDER_INSET_FACTOR
            panel.frame.inset(inset)?.let { inner ->
                paint.strokeWidth = panel.border.widthPt * DOUBLE_BORDER_WIDTH_FACTOR
                canvas.drawRect(inner.x, inner.y, inner.right, inner.bottom, paint)
            }
        }
    }

    private fun drawActivePanel(canvas: Canvas, panel: Panel) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = ACTIVE_PANEL_COLOR
            strokeWidth = ACTIVE_PANEL_WIDTH_PT
            pathEffect = DashPathEffect(
                floatArrayOf(ACTIVE_DASH_ON_PT, ACTIVE_DASH_OFF_PT),
                0f
            )
        }
        val frame = panel.frame
        canvas.drawRect(frame.x, frame.y, frame.right, frame.bottom, paint)
    }
}
