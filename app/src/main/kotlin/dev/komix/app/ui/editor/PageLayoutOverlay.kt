package dev.komix.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.ComicPage
import dev.komix.core.model.PageViewport
import dev.komix.core.model.Panel
import dev.komix.core.model.RectPt
import kotlin.math.roundToInt

private const val MIN_PANEL_WIDTH_PT = 80f
private const val MIN_PANEL_HEIGHT_PT = 60f
private const val PANEL_HANDLE_SIZE_DP = 28

@Suppress("MagicNumber") // Construction-blue accent token.
private val PanelHandleColor = Color(0xFF2B6CB0).copy(alpha = 0.75f)

@Composable
internal fun PageLayoutOverlay(
    editor: EditorStateHolder,
    page: ComicPage,
    viewport: PageViewport,
    onPreview: (Panel?) -> Unit,
    onCommit: (Panel) -> Unit
) {
    val density = LocalDensity.current
    Box(modifier = Modifier.fillMaxSize()) {
        page.panels.sortedBy { it.z }.forEach { panel ->
            val left = viewport.offsetX + panel.frame.x * viewport.scale
            val top = viewport.offsetY + panel.frame.y * viewport.scale
            val width = panel.frame.width * viewport.scale
            val height = panel.frame.height * viewport.scale
            PanelMoveBox(
                editor = editor,
                panel = panel,
                page = page,
                viewport = viewport,
                onPreview = onPreview,
                onCommit = onCommit,
                modifier = Modifier
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                    .requiredSize(
                        width = with(density) { width.toDp() },
                        height = with(density) { height.toDp() }
                    )
                    .testTag(EditorTestTags.panelOverlay(panel.id.value))
            )
        }
    }
}

@Composable
private fun PanelMoveBox(
    editor: EditorStateHolder,
    panel: Panel,
    page: ComicPage,
    viewport: PageViewport,
    onPreview: (Panel?) -> Unit,
    onCommit: (Panel) -> Unit,
    modifier: Modifier
) {
    val currentPanel by rememberUpdatedState(panel)
    var dragFrame by remember(panel.id) { mutableStateOf<RectPt?>(null) }

    Box(
        modifier = modifier
            .pointerInput(panel.id, viewport, page.spec) {
                detectDragGestures(
                    onDragStart = {
                        editor.selectPanel(panel.id)
                        dragFrame = currentPanel.frame
                    },
                    onDragEnd = {
                        val frame = dragFrame
                        if (frame != null) {
                            onCommit(currentPanel.copy(frame = frame))
                        }
                        dragFrame = null
                        onPreview(null)
                    },
                    onDragCancel = {
                        dragFrame = null
                        onPreview(null)
                    }
                ) { change, amount ->
                    change.consume()
                    val current = dragFrame ?: currentPanel.frame
                    val moved = clampPanelFrame(
                        current.translated(
                            amount.x / viewport.scale,
                            amount.y / viewport.scale
                        ),
                        page
                    )
                    dragFrame = moved
                    onPreview(currentPanel.copy(frame = moved))
                }
            }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(PANEL_HANDLE_SIZE_DP.dp)
                .clip(CircleShape)
                .background(PanelHandleColor)
                .testTag(EditorTestTags.panelResize(panel.id.value))
                .pointerInput(panel.id, viewport, page.spec) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        editor.selectPanel(panel.id)
                        down.consume()
                        val start = currentPanel
                        var total = Offset.Zero
                        drag(down.id) { change ->
                            total += change.positionChange()
                            change.consume()
                            onPreview(
                                start.copy(
                                    frame = resizedFrame(
                                        start.frame,
                                        total,
                                        viewport,
                                        page
                                    )
                                )
                            )
                        }
                        onCommit(
                            start.copy(
                                frame = resizedFrame(start.frame, total, viewport, page)
                            )
                        )
                        onPreview(null)
                    }
                }
        )
    }
}

private fun resizedFrame(frame: RectPt, total: Offset, viewport: PageViewport, page: ComicPage): RectPt =
    clampPanelFrame(
        frame.copy(
            width = frame.width + total.x / viewport.scale,
            height = frame.height + total.y / viewport.scale
        ),
        page
    )

private fun clampPanelFrame(frame: RectPt, page: ComicPage): RectPt {
    val width = frame.width.coerceIn(MIN_PANEL_WIDTH_PT, page.spec.widthPt)
    val height = frame.height.coerceIn(MIN_PANEL_HEIGHT_PT, page.spec.heightPt)
    return RectPt(
        x = frame.x.coerceIn(0f, page.spec.widthPt - width),
        y = frame.y.coerceIn(0f, page.spec.heightPt - height),
        width = width,
        height = height
    )
}
