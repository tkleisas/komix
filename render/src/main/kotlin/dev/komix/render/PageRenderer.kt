package dev.komix.render

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import dev.komix.core.model.BorderStyle
import dev.komix.core.model.ComicPage
import dev.komix.core.model.PageBackground
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.RectPt
import dev.komix.core.model.SceneBackground
import dev.komix.core.model.SceneView

/** Page-scale viewport and editor/export options for a render pass. */
data class PageRenderView(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val showGuides: Boolean = false,
    val activePanelId: PanelId? = null,
    val traceMode: Boolean = false,
    val outlineText: Boolean = false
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
    private const val DOUBLE_BORDER_INSET_FACTOR = 2f
    private const val DOUBLE_BORDER_WIDTH_FACTOR = 0.6f
    private const val SCENE_WHITE = 0xFFFFFFFF.toInt()
    private const val TRACE_INK_ALPHA = 0.28f

    fun draw(canvas: Canvas, page: ComicPage, view: PageRenderView) {
        canvas.save()
        canvas.translate(view.offsetX, view.offsetY)
        canvas.scale(view.scale, view.scale)
        drawPageBackground(canvas, page)
        page.panels.sortedBy { it.z }.forEach { panel ->
            drawPanel(
                canvas = canvas,
                panel = panel,
                view = view,
                active = panel.id == view.activePanelId
            )
        }
        drawPageLayers(canvas, page, view)
        canvas.restore()
    }

    private fun drawPageLayers(canvas: Canvas, page: ComicPage, view: PageRenderView) {
        if (page.pageLayers.isEmpty()) return
        canvas.save()
        canvas.clipRect(0f, 0f, page.spec.widthPt, page.spec.heightPt)
        ScenePainter.drawLayers(
            canvas = canvas,
            scene = PanelScene(
                background = SceneBackground.Transparent,
                view = SceneView(),
                layers = page.pageLayers
            ),
            options = ScenePainter.ScenePaintOptions(
                inkScale = view.scale,
                showGuides = view.showGuides,
                outlineText = view.outlineText
            )
        )
        canvas.restore()
    }

    private fun drawPageBackground(canvas: Canvas, page: ComicPage) {
        val background = page.background
        val color = when (background) {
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
        if (background is PageBackground.Paper) {
            PaperTexturePainter.draw(canvas, page.spec, background)
        }
    }

    private fun drawPanel(canvas: Canvas, panel: Panel, view: PageRenderView, active: Boolean) {
        val content = panel.frame.inset(panel.border.insetPt) ?: panel.frame
        canvas.save()
        canvas.clipRect(content.x, content.y, content.right, content.bottom)
        drawSceneBackground(canvas, panel, content)

        canvas.save()
        canvas.translate(panel.frame.x, panel.frame.y)
        canvas.scale(panel.scene.view.scale, panel.scene.view.scale)
        canvas.translate(-panel.scene.view.originXpt, -panel.scene.view.originYpt)
        ScenePainter.drawLayers(
            canvas = canvas,
            scene = panel.scene,
            options = ScenePainter.ScenePaintOptions(
                inkScale = view.scale * panel.scene.view.scale,
                showGuides = view.showGuides,
                inkAlpha = if (view.traceMode) TRACE_INK_ALPHA else 1f,
                tonePattern = TonePatternTransform.fromPanel(panel),
                outlineText = view.outlineText
            )
        )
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
