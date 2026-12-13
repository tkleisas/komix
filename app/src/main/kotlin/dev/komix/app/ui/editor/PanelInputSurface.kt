package dev.komix.app.ui.editor

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.ink.authoring.compose.InProgressStrokes
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.editor.EditorTool
import dev.komix.app.ink.InkAdapter
import dev.komix.core.model.PageViewport
import dev.komix.core.model.Panel
import dev.komix.core.model.Point

@Composable
internal fun PanelInputSurface(
    editor: EditorStateHolder,
    panel: Panel,
    sceneViewport: PageViewport,
    modifier: Modifier = Modifier
) {
    when (editor.selectedTool) {
        EditorTool.PEN -> PenInputSurface(editor, panel, sceneViewport, modifier)
        EditorTool.ERASER -> EraserInputSurface(editor, panel, sceneViewport, modifier)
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
                                if (!cancelled) editor.eraseInk(panel.id, points)
                                finished = true
                            }
                        }
                    }
                }
            }
    )
}

private fun Offset.toScenePoint(viewport: PageViewport): Point = Point(
    x = (x - viewport.offsetX) / viewport.scale,
    y = (y - viewport.offsetY) / viewport.scale
)
