package dev.komix.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorMode
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.BubbleResizeCorner
import dev.komix.core.model.PageViewport
import dev.komix.core.model.Panel
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import dev.komix.render.PageSceneCache
import dev.komix.render.SceneRenderView
import dev.komix.render.SceneRenderer
import kotlin.math.abs
import kotlin.math.min

private const val CANVAS_PADDING_DP = 24
private const val FRAME_MIN_PT = 8f
private const val PANEL_VIEW_ALPHA = 0.55f
private const val PANEL_VIEW_STROKE_DP = 1.5f
private const val FRAME_FILL_ALPHA = 0.18f
private const val FRAME_STROKE_DP = 2f
private const val PAGE_TAIL_HIT_RADIUS_PT = 14f
private const val SELECTION_DASH_ON = 6f
private const val SELECTION_DASH_OFF = 4f
private const val CORNER_HANDLE_HALF_DP = 4f
private const val CORNER_HANDLE_SIZE_DP = 8f

@Suppress("MagicNumber") // Editor chrome colour token.
private val EditorBackground = Color(0xFFD9D2C6)

@Suppress("MagicNumber")
private val ScenePaper = Color(0xFFF7F4EE)

@Suppress("MagicNumber") // Construction-blue accent token.
private val FrameColor = Color(0xFF2B6CB0)

@Suppress("MagicNumber") // Page selection accent token.
private val PageSelectionColor = Color(0xFFB02B6C)

@Composable
fun PageEditor(editor: EditorStateHolder, modifier: Modifier = Modifier) {
    val page = editor.page
    val canvasDescription = stringResource(R.string.editor_canvas)
    val onViewportTransform = remember(editor) {
        { focus: Offset, zoom: Float, pan: Offset ->
            val point = dev.komix.core.model.Point(focus.x, focus.y)
            val delta = dev.komix.core.model.Point(pan.x, pan.y)
            when (editor.mode) {
                EditorMode.PAGE_LAYOUT -> editor.viewports.transformPage(point, zoom, delta)
                EditorMode.PANEL_FOCUS -> editor.viewports.transformScene(point, zoom, delta)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pageViewportGestures(onViewportTransform)
            .background(if (editor.mode == EditorMode.PANEL_FOCUS) ScenePaper else EditorBackground)
    ) {
        val density = LocalDensity.current
        val paddingPx = with(density) { CANVAS_PADDING_DP.dp.toPx() }
        val active = editor.activePanel

        when (editor.mode) {
            EditorMode.PAGE_LAYOUT -> {
                LaunchedEffect(constraints.maxWidth, constraints.maxHeight, page.spec, paddingPx) {
                    editor.viewports.fitPage(
                        spec = page.spec,
                        widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f),
                        heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f),
                        paddingPx = paddingPx
                    )
                }
                val viewport = editor.viewports.pageViewport ?: return@BoxWithConstraints
                PageCanvas(
                    editor = editor,
                    page = page,
                    viewport = viewport,
                    canvasDescription = canvasDescription
                )
            }

            EditorMode.PANEL_FOCUS -> {
                if (active == null) return@BoxWithConstraints
                LaunchedEffect(
                    active.id,
                    constraints.maxWidth,
                    constraints.maxHeight,
                    active.frame,
                    paddingPx,
                    editor.viewports.sceneViewport == null
                ) {
                    editor.viewports.fitScene(
                        panel = active,
                        widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f),
                        heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f),
                        paddingPx = paddingPx
                    )
                }
                val viewport = editor.viewports.sceneViewport ?: return@BoxWithConstraints
                SceneCanvas(
                    editor = editor,
                    panel = active,
                    viewport = viewport,
                    canvasDescription = canvasDescription
                )
            }
        }
    }
}

@Composable
private fun PageCanvas(
    editor: EditorStateHolder,
    page: dev.komix.core.model.ComicPage,
    viewport: PageViewport,
    canvasDescription: String
) {
    var previewPanel by remember(page.id) { mutableStateOf<Panel?>(null) }
    val displayPage = previewPanel?.let { preview ->
        page.mapPanel(preview.id) { preview }
    } ?: page

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag(EditorTestTags.PAGE_CANVAS)
                .semantics { contentDescription = canvasDescription }
        ) {
            val view = PageRenderView(
                scale = viewport.scale,
                offsetX = viewport.offsetX,
                offsetY = viewport.offsetY,
                showGuides = editor.showGuides,
                activePanelId = editor.activePanelId,
                traceMode = editor.traceMode
            )
            if (previewPanel != null) {
                PageRenderer.draw(
                    canvas = drawContext.canvas.nativeCanvas,
                    page = displayPage,
                    view = view
                )
            } else {
                PageSceneCache.draw(
                    canvas = drawContext.canvas.nativeCanvas,
                    page = displayPage,
                    view = view
                )
            }
        }
        PageLayoutOverlay(
            editor = editor,
            page = displayPage,
            viewport = viewport,
            onPreview = { previewPanel = it },
            onCommit = { preview ->
                val original = editor.page.panel(preview.id) ?: preview
                editor.panels.updateFrame(original, preview.frame)
                previewPanel = null
            }
        )
        if (editor.selectedTool == dev.komix.app.editor.EditorTool.SELECT) {
            PageBubbleInputSurface(editor = editor, viewport = viewport)
        }
    }
}

@Composable
private fun PageBubbleInputSurface(editor: EditorStateHolder, viewport: PageViewport) {
    var previewDelta by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag(EditorTestTags.PAGE_SELECT_SURFACE)
            .pointerInput(viewport) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pageStart = down.position.toPagePoint(viewport)
                    down.consume()
                    val resizeCorner = editor.selectedBubbleItem()
                        ?.takeIf { editor.selectedBubble?.panelId == null }
                        ?.let { pageCornerAt(it.bounds, pageStart, PAGE_TAIL_HIT_RADIUS_PT) }
                    val tailDrag = resizeCorner == null &&
                        editor.isNearSelectedTail(pageStart, PAGE_TAIL_HIT_RADIUS_PT)
                    if (resizeCorner == null && !tailDrag &&
                        editor.selectedBubbleItem()?.bounds?.contains(pageStart) != true
                    ) {
                        editor.selectBubbleAtPage(pageStart)
                    }
                    val moving = resizeCorner == null && !tailDrag &&
                        editor.selectedBubbleItem()?.bounds?.contains(pageStart) == true
                    if (resizeCorner != null || tailDrag || moving) {
                        var total = Offset.Zero
                        var lastPage = pageStart
                        drag(down.id) { change ->
                            total += change.positionChange()
                            lastPage = change.position.toPagePoint(viewport)
                            previewDelta = total
                            change.consume()
                        }
                        when {
                            resizeCorner != null -> editor.resizeSelectedBubble(
                                resizeCorner,
                                total.x / viewport.scale,
                                total.y / viewport.scale
                            )

                            tailDrag -> editor.moveSelectedBubbleTail(lastPage)

                            else -> editor.moveSelectedBubble(
                                total.x / viewport.scale,
                                total.y / viewport.scale
                            )
                        }
                    }
                    previewDelta = Offset.Zero
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val selection = editor.selectedBubble
            if (selection?.panelId != null) return@Canvas
            val bubble = editor.selectedBubbleItem() ?: return@Canvas
            val bounds = bubble.bounds
            val left = viewport.offsetX + bounds.x * viewport.scale + previewDelta.x
            val top = viewport.offsetY + bounds.y * viewport.scale + previewDelta.y
            val size = androidx.compose.ui.geometry.Size(
                bounds.width * viewport.scale,
                bounds.height * viewport.scale
            )
            drawRect(
                color = PageSelectionColor.copy(alpha = 0.08f),
                topLeft = Offset(left, top),
                size = size
            )
            drawRect(
                color = PageSelectionColor,
                topLeft = Offset(left, top),
                size = size,
                style = Stroke(
                    width = 2f * density,
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                        floatArrayOf(SELECTION_DASH_ON * density, SELECTION_DASH_OFF * density)
                    )
                )
            )
            bubble.tail?.let { tail ->
                val anchor = Offset(
                    viewport.offsetX + tail.anchor.x * viewport.scale + previewDelta.x,
                    viewport.offsetY + tail.anchor.y * viewport.scale + previewDelta.y
                )
                drawCircle(PageSelectionColor, radius = 6f * density, center = anchor)
                drawCircle(Color.White, radius = 3f * density, center = anchor)
            }
            listOf(
                Offset(left, top),
                Offset(left + size.width, top),
                Offset(left, top + size.height),
                Offset(left + size.width, top + size.height)
            ).forEach { corner ->
                drawRect(
                    color = PageSelectionColor,
                    topLeft = corner - Offset(CORNER_HANDLE_HALF_DP * density, CORNER_HANDLE_HALF_DP * density),
                    size = androidx.compose.ui.geometry.Size(
                        CORNER_HANDLE_SIZE_DP * density,
                        CORNER_HANDLE_SIZE_DP * density
                    )
                )
            }
        }
    }
}

private fun pageCornerAt(bounds: RectPt, point: Point, radius: Float): BubbleResizeCorner? {
    val corners = listOf(
        BubbleResizeCorner.TOP_LEFT to Point(bounds.x, bounds.y),
        BubbleResizeCorner.TOP_RIGHT to Point(bounds.right, bounds.y),
        BubbleResizeCorner.BOTTOM_LEFT to Point(bounds.x, bounds.bottom),
        BubbleResizeCorner.BOTTOM_RIGHT to Point(bounds.right, bounds.bottom)
    )
    return corners.firstOrNull { (_, corner) ->
        val dx = corner.x - point.x
        val dy = corner.y - point.y
        dx * dx + dy * dy <= radius * radius
    }?.first
}

private fun Offset.toPagePoint(viewport: PageViewport) = dev.komix.core.model.Point(
    x = (x - viewport.offsetX) / viewport.scale,
    y = (y - viewport.offsetY) / viewport.scale
)

@Composable
private fun SceneCanvas(editor: EditorStateHolder, panel: Panel, viewport: PageViewport, canvasDescription: String) {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag(EditorTestTags.SCENE_CANVAS)
                .semantics { contentDescription = canvasDescription }
        ) {
            drawRect(ScenePaper)
            SceneRenderer.draw(
                canvas = drawContext.canvas.nativeCanvas,
                scene = panel.scene,
                view = SceneRenderView(
                    scale = viewport.scale,
                    offsetX = viewport.offsetX,
                    offsetY = viewport.offsetY,
                    showGuides = editor.showGuides,
                    traceMode = editor.traceMode
                )
            )
        }

        if (!editor.framing) {
            PanelViewIndicator(panel = panel, viewport = viewport)
            PanelInputSurface(
                editor = editor,
                panel = panel,
                sceneViewport = viewport,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            FrameSelectionOverlay(
                viewport = viewport,
                onFrame = editor::frameScene
            )
        }
    }
}

@Composable
private fun PanelViewIndicator(panel: Panel, viewport: PageViewport) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val view = panel.scene.view
        val left = viewport.offsetX + view.originXpt * viewport.scale
        val top = viewport.offsetY + view.originYpt * viewport.scale
        val width = panel.frame.width / view.scale * viewport.scale
        val height = panel.frame.height / view.scale * viewport.scale
        drawRect(
            color = FrameColor.copy(alpha = PANEL_VIEW_ALPHA),
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(width, height),
            style = Stroke(width = PANEL_VIEW_STROKE_DP * density)
        )
    }
}

@Composable
private fun FrameSelectionOverlay(viewport: PageViewport, onFrame: (RectPt) -> Unit) {
    var start by remember { mutableStateOf<Offset?>(null) }
    var end by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag(EditorTestTags.FRAME_SURFACE)
            .pointerInput(viewport) {
                detectDragGestures(
                    onDragStart = { start = it },
                    onDragEnd = {
                        val a = start
                        val b = end
                        if (a != null && b != null) {
                            val rect = screenRectToScene(a, b, viewport)
                            if (rect.width >= FRAME_MIN_PT && rect.height >= FRAME_MIN_PT) {
                                onFrame(rect)
                            }
                        }
                        start = null
                        end = null
                    },
                    onDragCancel = {
                        start = null
                        end = null
                    }
                ) { change, _ ->
                    change.consume()
                    end = change.position
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val a = start
            val b = end
            if (a != null && b != null) {
                val left = min(a.x, b.x)
                val top = min(a.y, b.y)
                val width = abs(a.x - b.x)
                val height = abs(a.y - b.y)
                drawRect(
                    color = FrameColor.copy(alpha = FRAME_FILL_ALPHA),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(width, height)
                )
                drawRect(
                    color = FrameColor,
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(width, height),
                    style = Stroke(width = FRAME_STROKE_DP * density)
                )
            }
        }
    }
}

private fun screenRectToScene(a: Offset, b: Offset, viewport: PageViewport): RectPt {
    val left = min(a.x, b.x)
    val top = min(a.y, b.y)
    val right = maxOf(a.x, b.x)
    val bottom = maxOf(a.y, b.y)
    val sceneLeft = (left - viewport.offsetX) / viewport.scale
    val sceneTop = (top - viewport.offsetY) / viewport.scale
    val sceneRight = (right - viewport.offsetX) / viewport.scale
    val sceneBottom = (bottom - viewport.offsetY) / viewport.scale
    return RectPt(
        x = sceneLeft,
        y = sceneTop,
        width = (sceneRight - sceneLeft).coerceAtLeast(FRAME_MIN_PT),
        height = (sceneBottom - sceneTop).coerceAtLeast(FRAME_MIN_PT)
    )
}
