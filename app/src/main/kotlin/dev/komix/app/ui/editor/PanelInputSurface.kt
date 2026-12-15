package dev.komix.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.ink.authoring.compose.InProgressStrokes
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.editor.EditorTool
import dev.komix.app.editor.fillBucket
import dev.komix.app.ink.InkAdapter
import dev.komix.core.model.BubbleResizeCorner
import dev.komix.core.model.PageViewport
import dev.komix.core.model.Panel
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt

@Composable
internal fun PanelInputSurface(
    editor: EditorStateHolder,
    panel: Panel,
    sceneViewport: PageViewport,
    modifier: Modifier = Modifier
) {
    key(editor.selectedTool) {
        when (editor.selectedTool) {
            EditorTool.PEN -> PenInputSurface(editor, panel, sceneViewport, modifier)
            EditorTool.ERASER -> EraserInputSurface(editor, panel, sceneViewport, modifier)
            EditorTool.LASSO -> LassoInputSurface(editor, panel, sceneViewport, modifier)
            EditorTool.BUCKET -> BucketInputSurface(editor, sceneViewport, modifier)
            EditorTool.LASSO_FILL -> LassoFillInputSurface(editor, sceneViewport, modifier)
            EditorTool.EYEDROPPER -> EyedropperInputSurface(editor, sceneViewport, modifier)
            EditorTool.SELECT -> SelectInputSurface(editor, sceneViewport, modifier)
        }
    }
}

@Composable
private fun SelectInputSurface(editor: EditorStateHolder, sceneViewport: PageViewport, modifier: Modifier) {
    var previewDelta by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .testTag(EditorTestTags.SELECT_SURFACE)
            .pointerInput(sceneViewport) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val sceneStart = down.position.toScenePoint(sceneViewport)
                    down.consume()
                    val resizeCorner = editor.selectedBubbleItem()
                        ?.takeIf { editor.selectedBubble?.panelId != null }
                        ?.let { cornerAt(it.bounds, sceneStart, HANDLE_HIT_RADIUS_PT) }
                    val handle = if (resizeCorner !=
                        null
                    ) {
                        null
                    } else {
                        editor.selectedMannequinHandles().firstOrNull { (_, point) ->
                            val dx = point.x - sceneStart.x
                            val dy = point.y - sceneStart.y
                            dx * dx + dy * dy <= HANDLE_HIT_RADIUS_PT * HANDLE_HIT_RADIUS_PT
                        }
                    }
                    val construction = if (handle == null && resizeCorner == null &&
                        editor.selectedBubbleItem() == null
                    ) {
                        constructionGesture(editor, sceneStart)
                    } else {
                        null
                    }
                    if (construction != null) {
                        var total = Offset.Zero
                        var lastScene = sceneStart
                        drag(down.id) { change ->
                            total += change.positionChange()
                            lastScene = change.position.toScenePoint(sceneViewport)
                            previewDelta = if (construction.isMove) total else Offset.Zero
                            change.consume()
                        }
                        construction.apply(editor, lastScene)
                        previewDelta = Offset.Zero
                        return@awaitEachGesture
                    }
                    val noDirectDrag = handle == null && resizeCorner == null &&
                        !editor.isNearSelectedTail(sceneStart, TAIL_HIT_RADIUS_PT)
                    val tailDrag = !noDirectDrag &&
                        editor.isNearSelectedTail(sceneStart, TAIL_HIT_RADIUS_PT)
                    val bubbleContainsStart =
                        editor.selectedBubbleItem()?.bounds?.contains(sceneStart) == true
                    if (noDirectDrag && !bubbleContainsStart) {
                        editor.selectBubbleAtScene(sceneStart)
                    }
                    if (noDirectDrag && editor.selectedBubbleItem() == null) {
                        editor.selectScaffoldAtScene(sceneStart)
                    }
                    if (noDirectDrag && editor.selectedBubbleItem() == null && editor.selectedScaffold == null) {
                        editor.selectReferenceAtScene(sceneStart)
                    }
                    val moving = noDirectDrag &&
                        editor.selectedBubbleItem()?.bounds?.contains(sceneStart) == true
                    if (!noDirectDrag || moving) {
                        var total = Offset.Zero
                        var lastScene = sceneStart
                        drag(down.id) { change ->
                            total += change.positionChange()
                            lastScene = change.position.toScenePoint(sceneViewport)
                            previewDelta = total
                            change.consume()
                        }
                        when {
                            handle != null -> editor.dragSelectedMannequin(handle.first, lastScene)

                            tailDrag -> editor.moveSelectedBubbleTail(lastScene)

                            else -> editor.moveSelectedBubble(
                                total.x / sceneViewport.scale,
                                total.y / sceneViewport.scale
                            )
                        }
                    }
                    previewDelta = Offset.Zero
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bubble = editor.selectedBubbleItem()
            if (bubble != null && editor.selectedBubble?.panelId != null) {
                val bounds = bubble.bounds
                val left = sceneViewport.offsetX + bounds.x * sceneViewport.scale + previewDelta.x
                val top = sceneViewport.offsetY + bounds.y * sceneViewport.scale + previewDelta.y
                val size = Size(bounds.width * sceneViewport.scale, bounds.height * sceneViewport.scale)
                drawRect(
                    color = SelectionColor.copy(alpha = 0.08f),
                    topLeft = Offset(left, top),
                    size = size
                )
                drawRect(
                    color = SelectionColor,
                    topLeft = Offset(left, top),
                    size = size,
                    style = Stroke(
                        width = SELECTION_STROKE_PT * density,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(SELECTION_DASH_ON * density, SELECTION_DASH_OFF * density)
                        )
                    )
                )
                bubble.tail?.let { tail ->
                    val anchor = Offset(
                        sceneViewport.offsetX + tail.anchor.x * sceneViewport.scale + previewDelta.x,
                        sceneViewport.offsetY + tail.anchor.y * sceneViewport.scale + previewDelta.y
                    )
                    drawCircle(SelectionColor, radius = 6f * density, center = anchor)
                    drawCircle(
                        color = Color.White,
                        radius = 3f * density,
                        center = anchor
                    )
                }
            }
            editor.selectedMannequinHandles().forEach { (_, point) ->
                val centre = Offset(
                    sceneViewport.offsetX + point.x * sceneViewport.scale,
                    sceneViewport.offsetY + point.y * sceneViewport.scale
                )
                drawCircle(HandleColor, radius = 7f * density, center = centre)
                drawCircle(Color.White, radius = 3f * density, center = centre)
            }
            drawConstructionSelection(editor, sceneViewport, previewDelta)
        }
    }
}

@Composable
private fun BucketInputSurface(editor: EditorStateHolder, sceneViewport: PageViewport, modifier: Modifier) {
    TapSceneSurface(
        tag = EditorTestTags.BUCKET_SURFACE,
        sceneViewport = sceneViewport,
        modifier = modifier,
        onTap = editor::fillBucket
    )
}

@Composable
private fun EyedropperInputSurface(editor: EditorStateHolder, sceneViewport: PageViewport, modifier: Modifier) {
    TapSceneSurface(
        tag = EditorTestTags.EYEDROPPER_SURFACE,
        sceneViewport = sceneViewport,
        modifier = modifier,
        onTap = { editor.pickColor(it) }
    )
}

@Composable
private fun TapSceneSurface(tag: String, sceneViewport: PageViewport, modifier: Modifier, onTap: (Point) -> Unit) {
    Box(
        modifier = modifier
            .testTag(tag)
            .pointerInput(sceneViewport) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val scenePoint = down.position.toScenePoint(sceneViewport)
                    var cancelled = down.isConsumed
                    down.consume()
                    var finished = false
                    while (!finished) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            finished = true
                        } else {
                            cancelled = cancelled || change.isConsumed
                            change.consume()
                            if (!change.pressed) {
                                if (!cancelled) onTap(scenePoint)
                                finished = true
                            }
                        }
                    }
                }
            }
    )
}

@Composable
private fun LassoFillInputSurface(editor: EditorStateHolder, sceneViewport: PageViewport, modifier: Modifier) {
    var path by remember { mutableStateOf<List<Offset>>(emptyList()) }
    Box(
        modifier = modifier
            .testTag(EditorTestTags.LASSO_FILL_SURFACE)
            .pointerInput(sceneViewport) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    path = listOf(down.position)
                    drag(down.id) { change ->
                        path = path + change.position
                        change.consume()
                    }
                    if (path.size > 2 && editor.selectedTool == EditorTool.LASSO_FILL) {
                        editor.panels.fillPolygon(
                            points = path.map { it.toScenePoint(sceneViewport) },
                            colorArgb = editor.fillColorArgb,
                            expandPt = editor.fillExpandPt,
                            featherPt = editor.fillFeatherPt
                        )
                    }
                    path = emptyList()
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (path.size > 1) {
                val lasso = androidx.compose.ui.graphics.Path()
                lasso.moveTo(path.first().x, path.first().y)
                path.drop(1).forEach { lasso.lineTo(it.x, it.y) }
                drawPath(
                    path = lasso,
                    color = LassoColor.copy(alpha = 0.8f),
                    style = Stroke(width = LASSO_STROKE_PT * density)
                )
            }
        }
    }
}

@Composable
private fun PenInputSurface(editor: EditorStateHolder, panel: Panel, sceneViewport: PageViewport, modifier: Modifier) {
    val pointerToScene = remember(sceneViewport) {
        Matrix().apply {
            values[Matrix.ScaleX] = 1f / sceneViewport.scale
            values[Matrix.ScaleY] = 1f / sceneViewport.scale
            values[Matrix.TranslateX] = -sceneViewport.offsetX / sceneViewport.scale
            values[Matrix.TranslateY] = -sceneViewport.offsetY / sceneViewport.scale
        }
    }
    val identity = remember { Matrix() }
    val brush = remember(editor.inkColorArgb, editor.inkSizePt) {
        InkAdapter.brush(editor.inkColorArgb, editor.inkSizePt)
    }

    Box(modifier = modifier.testTag(EditorTestTags.INK_SURFACE)) {
        InProgressStrokes(
            defaultBrush = brush,
            nextBrush = { brush },
            pointerEventToWorldTransform = pointerToScene,
            strokeToWorldTransform = identity,
            onStrokesFinished = { strokes ->
                editor.addInk(
                    panelId = panel.id,
                    strokes = strokes.map(InkAdapter::toNewInkStroke)
                )
            }
        )
    }
}

@Composable
private fun EraserInputSurface(
    editor: EditorStateHolder,
    panel: Panel,
    sceneViewport: PageViewport,
    modifier: Modifier
) {
    Box(
        modifier = modifier
            .testTag(EditorTestTags.ERASER_SURFACE)
            .pointerInput(panel.id, sceneViewport) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val points = mutableListOf(down.position.toScenePoint(sceneViewport))
                    var cancelled = down.isConsumed
                    down.consume()

                    var finished = false
                    while (!finished) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            finished = true
                        } else {
                            cancelled = cancelled || change.isConsumed
                            if (!cancelled) {
                                points += change.position.toScenePoint(sceneViewport)
                            }
                            change.consume()
                            if (!change.pressed) {
                                if (!cancelled) editor.lasso.eraseInk(panel.id, points)
                                finished = true
                            }
                        }
                    }
                }
            }
    )
}

@Composable
private fun LassoInputSurface(
    editor: EditorStateHolder,
    panel: Panel,
    sceneViewport: PageViewport,
    modifier: Modifier
) {
    var path by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val selection = editor.selectionBounds

    Box(
        modifier = modifier
            .testTag(EditorTestTags.LASSO_SURFACE)
            .pointerInput(panel.id, sceneViewport, selection) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val sceneStart = down.position.toScenePoint(sceneViewport)
                    down.consume()
                    if (selection?.contains(sceneStart) == true) {
                        var total = Offset.Zero
                        drag(down.id) { change ->
                            total += change.positionChange()
                            change.consume()
                        }
                        editor.lasso.moveSelection(
                            dx = total.x / sceneViewport.scale,
                            dy = total.y / sceneViewport.scale
                        )
                    } else {
                        path = listOf(down.position)
                        drag(down.id) { change ->
                            path = path + change.position
                            change.consume()
                        }
                        if (path.size > 2) {
                            screenPathBounds(path, sceneViewport)?.let { rect ->
                                if (rect.width > MIN_LASSO_PT && rect.height > MIN_LASSO_PT) {
                                    editor.lasso.selectStrokesIn(panel.id, rect)
                                }
                            }
                        }
                        path = emptyList()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (path.size > 1) {
                val lasso = androidx.compose.ui.graphics.Path()
                lasso.moveTo(path.first().x, path.first().y)
                path.drop(1).forEach { lasso.lineTo(it.x, it.y) }
                drawPath(
                    path = lasso,
                    color = LassoColor.copy(alpha = 0.8f),
                    style = Stroke(width = LASSO_STROKE_PT * density)
                )
            }
            selection?.let { rect ->
                val left = sceneViewport.offsetX + rect.x * sceneViewport.scale
                val top = sceneViewport.offsetY + rect.y * sceneViewport.scale
                drawRect(
                    color = LassoColor.copy(alpha = 0.12f),
                    topLeft = Offset(left, top),
                    size = Size(
                        rect.width * sceneViewport.scale,
                        rect.height * sceneViewport.scale
                    )
                )
                drawRect(
                    color = LassoColor,
                    topLeft = Offset(left, top),
                    size = Size(
                        rect.width * sceneViewport.scale,
                        rect.height * sceneViewport.scale
                    ),
                    style = Stroke(width = SELECTION_STROKE_PT * density)
                )
            }
        }
    }
}

private fun cornerAt(bounds: RectPt, point: Point, radius: Float): BubbleResizeCorner? {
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

private fun screenPathBounds(path: List<Offset>, viewport: PageViewport): RectPt? {
    if (path.isEmpty()) return null
    val minX = path.minOf { it.x }
    val minY = path.minOf { it.y }
    val maxX = path.maxOf { it.x }
    val maxY = path.maxOf { it.y }
    val left = (minX - viewport.offsetX) / viewport.scale
    val top = (minY - viewport.offsetY) / viewport.scale
    val right = (maxX - viewport.offsetX) / viewport.scale
    val bottom = (maxY - viewport.offsetY) / viewport.scale
    return RectPt(
        left,
        top,
        (right - left).coerceAtLeast(MIN_LASSO_EXTENT_PT),
        (bottom - top).coerceAtLeast(MIN_LASSO_EXTENT_PT)
    )
}

private fun Offset.toScenePoint(viewport: PageViewport): Point = Point(
    x = (x - viewport.offsetX) / viewport.scale,
    y = (y - viewport.offsetY) / viewport.scale
)

private const val TAIL_HIT_RADIUS_PT = 14f
private const val HANDLE_HIT_RADIUS_PT = 16f
private const val SELECTION_DASH_ON = 6f
private const val SELECTION_DASH_OFF = 4f
private const val MIN_LASSO_PT = 4f
private const val MIN_LASSO_EXTENT_PT = 0.1f
private const val LASSO_STROKE_PT = 2f
private const val SELECTION_STROKE_PT = 1.5f

@Suppress("MagicNumber") // Construction-blue accent token.
private val LassoColor = Color(0xFF2B6CB0)

@Suppress("MagicNumber") // Selection accent token.
private val SelectionColor = Color(0xFFB02B6C)

@Suppress("MagicNumber") // Joint handle accent token.
private val HandleColor = Color(0xFF2B8C6C)
