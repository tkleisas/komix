package dev.komix.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.Point
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import kotlin.math.roundToInt

private const val CANVAS_PADDING_DP = 24

@Suppress("MagicNumber") // Editor chrome colour token.
private val EditorBackground = Color(0xFFD9D2C6)

@Composable
fun PageEditor(editor: EditorStateHolder, modifier: Modifier = Modifier) {
    val page = editor.page
    val canvasDescription = stringResource(R.string.editor_canvas)
    val onViewportTransform = remember(editor) {
        { focus: Offset, zoom: Float, pan: Offset ->
            editor.transformViewport(
                focus = Point(focus.x, focus.y),
                zoomFactor = zoom,
                pan = Point(pan.x, pan.y)
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pageViewportGestures(onViewportTransform)
            .background(EditorBackground)
    ) {
        val density = LocalDensity.current
        val paddingPx = with(density) { CANVAS_PADDING_DP.dp.toPx() }
        LaunchedEffect(constraints.maxWidth, constraints.maxHeight, page.spec, paddingPx) {
            editor.fitViewport(
                spec = page.spec,
                widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f),
                heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f),
                paddingPx = paddingPx
            )
        }
        val viewport = editor.viewport ?: return@BoxWithConstraints

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag(EditorTestTags.PAGE_CANVAS)
                .semantics { contentDescription = canvasDescription }
        ) {
            PageRenderer.draw(
                canvas = drawContext.canvas.nativeCanvas,
                page = page,
                view = PageRenderView(
                    scale = viewport.scale,
                    offsetX = viewport.offsetX,
                    offsetY = viewport.offsetY,
                    showGuides = editor.showGuides,
                    activePanelId = editor.activePanelId
                )
            )
        }

        val active = editor.activePanel
        if (active != null) {
            val panelLeftPx = viewport.offsetX + active.frame.x * viewport.scale
            val panelTopPx = viewport.offsetY + active.frame.y * viewport.scale
            val panelWidthPx = active.frame.width * viewport.scale
            val panelHeightPx = active.frame.height * viewport.scale
            val worldScale = viewport.scale * active.scene.view.scale

            key(active.id) {
                ActivePanelInput(
                    editor = editor,
                    panel = active,
                    worldScale = worldScale,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = panelLeftPx.roundToInt(),
                                y = panelTopPx.roundToInt()
                            )
                        }
                        .requiredSize(
                            width = with(density) { panelWidthPx.toDp() },
                            height = with(density) { panelHeightPx.toDp() }
                        )
                        .clipToBounds()
                )
            }
        }
    }
}
