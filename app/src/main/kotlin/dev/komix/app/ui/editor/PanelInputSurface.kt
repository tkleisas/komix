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
import dev.komix.core.model.Panel
import dev.komix.core.model.Point
import dev.komix.core.model.SceneView

@Composable
internal fun ActivePanelInput(
    editor: EditorStateHolder,
    panel: Panel,
    worldScale: Float,
    modifier: Modifier = Modifier
) {
    when (editor.selectedTool) {
        EditorTool.PEN -> PenInputSurface(editor, panel, worldScale, modifier)
        EditorTool.ERASER -> EraserInputSurface(editor, panel, worldScale, modifier)
    }
}

@Composable
private fun PenInputSurface(editor: EditorStateHolder, panel: Panel, worldScale: Float, modifier: Modifier) {
    val pointerToScene = remember(worldScale) {
        Matrix().apply { scale(1f / worldScale, 1f / worldScale) }
    }
    val identity = remember { Matrix() }
    val brush = remember { InkAdapter.brush() }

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
private fun EraserInputSurface(editor: EditorStateHolder, panel: Panel, worldScale: Float, modifier: Modifier) {
    Box(
        modifier = modifier
            .testTag(EditorTestTags.ERASER_SURFACE)
            .pointerInput(panel.id, panel.scene.view, worldScale) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val points = mutableListOf(down.position.toScenePoint(panel.scene.view, worldScale))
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
                                points += change.position.toScenePoint(panel.scene.view, worldScale)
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

private fun Offset.toScenePoint(view: SceneView, worldScale: Float): Point = Point(
    x = view.originXpt + x / worldScale,
    y = view.originYpt + y / worldScale
)
