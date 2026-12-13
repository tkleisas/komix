@file:Suppress("MagicNumber")

package dev.komix.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.CameraEasing
import dev.komix.core.model.CameraKeyframe
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ComicPage
import dev.komix.core.model.Panel
import dev.komix.core.model.RectPt
import dev.komix.core.model.shiftedFocus
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import kotlin.math.min

private const val MAX_TRAVEL_MS = 3_000
private const val MAX_HOLD_MS = 5_000
private const val DEFAULT_TRAVEL_MS = 850
private const val DEFAULT_HOLD_MS = 1_400
private const val PANEL_PADDING_PT = 12f
private const val PREVIEW_HEIGHT_DP = 110
private const val PREVIEW_BACKGROUND = 0xFF202020.toInt()
private const val KEYFRAME_SELECTED_ALPHA = 0.12f
private const val SAFE_AREA_FRACTION = 0.05f
private const val SAFE_AREA_STROKE_DP = 1.5f
private const val WIDTH_1080P = 1920
private const val HEIGHT_1080P = 1080
private const val WIDTH_1440P = 2560
private const val HEIGHT_1440P = 1440
private const val FPS_30 = 30
private const val FPS_60 = 60
private val PreviewSafeArea = Color(0xFFFFC107)

@Composable
fun TourDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    val pages = editor.project.pages
    var draft by remember { mutableStateOf(editor.cameraTour) }
    var selected by remember { mutableIntStateOf(0) }
    var previewMs by remember { mutableFloatStateOf(0f) }
    var addPageIndex by remember { mutableIntStateOf(0) }
    var addPanelIndex by remember { mutableIntStateOf(0) }
    var safeArea by remember { mutableStateOf(true) }
    val selectedIndex = selected.coerceIn(0, draft.keyframes.lastIndex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.tour_title), style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TourPreview(
                            pages = pages,
                            tour = draft,
                            timeMs = previewMs.toInt(),
                            safeArea = safeArea,
                            onFocusDrag = { dx, dy ->
                                val page = pages.getOrNull(draft.keyframes[selectedIndex].pageIndex)
                                    ?: pages.first()
                                val shifted = draft.keyframes[selectedIndex]
                                    .shiftedFocus(dx, dy, pageRect(page))
                                draft = draft.copy(
                                    keyframes = draft.keyframes.toMutableList().also {
                                        it[selectedIndex] = shifted
                                    }
                                )
                            }
                        )
                        Text(
                            text = stringResource(R.string.tour_drag_hint),
                            style = MaterialTheme.typography.bodySmall
                        )
                        FilterChip(
                            selected = safeArea,
                            onClick = { safeArea = !safeArea },
                            label = { Text(stringResource(R.string.tour_safe_area)) },
                            modifier = Modifier.testTag(EditorTestTags.TOUR_SAFE_AREA)
                        )
                        Text(
                            stringResource(
                                R.string.tour_time,
                                previewMs / 1000f,
                                draft.durationMs / 1000f
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = previewMs.coerceIn(0f, draft.durationMs.toFloat().coerceAtLeast(1f)),
                            onValueChange = { previewMs = it },
                            valueRange = 0f..draft.durationMs.toFloat().coerceAtLeast(1f)
                        )
                        Text(stringResource(R.string.tour_keyframes))
                        KeyframePicker(
                            keyframes = draft.keyframes,
                            selected = selectedIndex,
                            onSelect = { selected = it }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutputControls(tour = draft, onChange = { draft = it })
                        KeyframeEditor(
                            keyframe = draft.keyframes[selectedIndex],
                            onEdit = { edited ->
                                draft = draft.copy(
                                    keyframes = draft.keyframes.toMutableList().also {
                                        it[selectedIndex] = edited
                                    }
                                )
                            },
                            onMoveUp = {
                                draft = draft.copy(
                                    keyframes = draft.keyframes.swap(selectedIndex, selectedIndex - 1)
                                )
                                selected = selectedIndex - 1
                            },
                            onMoveDown = {
                                draft = draft.copy(
                                    keyframes = draft.keyframes.swap(selectedIndex, selectedIndex + 1)
                                )
                                selected = selectedIndex + 1
                            },
                            onDelete = {
                                if (draft.keyframes.size > 1) {
                                    draft = draft.copy(
                                        keyframes = draft.keyframes.filterIndexed { index, _ ->
                                            index != selectedIndex
                                        }
                                    )
                                    selected = (selectedIndex - 1).coerceAtLeast(0)
                                }
                            },
                            canMoveUp = selectedIndex > 0,
                            canMoveDown = selectedIndex < draft.keyframes.lastIndex
                        )
                        AddKeyframeControls(
                            pages = pages,
                            pageIndex = addPageIndex,
                            panelIndex = addPanelIndex,
                            onPage = {
                                addPageIndex = it
                                addPanelIndex = 0
                            },
                            onPanel = { addPanelIndex = it },
                            onAddPage = {
                                val page = pages.getOrNull(addPageIndex) ?: pages.first()
                                draft = draft.withKeyframe(
                                    CameraKeyframe(
                                        focus = pageRect(page),
                                        travelMs = DEFAULT_TRAVEL_MS,
                                        holdMs = DEFAULT_HOLD_MS,
                                        pageIndex = addPageIndex,
                                        label = "Page ${addPageIndex + 1}"
                                    )
                                )
                                selected = draft.keyframes.lastIndex
                            },
                            onAddPanel = {
                                val page = pages.getOrNull(addPageIndex) ?: pages.first()
                                val panel = page.panels.sortedBy { it.readingOrder }.getOrNull(addPanelIndex)
                                if (panel != null) {
                                    draft = draft.withKeyframe(
                                        CameraKeyframe(
                                            focus = panelFocus(panel, page),
                                            travelMs = DEFAULT_TRAVEL_MS,
                                            holdMs = DEFAULT_HOLD_MS,
                                            pageIndex = addPageIndex,
                                            label = "Page ${addPageIndex + 1} · panel ${addPanelIndex + 1}"
                                        )
                                    )
                                    selected = draft.keyframes.lastIndex
                                }
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            draft = CameraTour.autoForPages(pages)
                            selected = 0
                            previewMs = 0f
                        },
                        modifier = Modifier.testTag(EditorTestTags.TOUR_RESET)
                    ) {
                        Text(stringResource(R.string.tour_reset))
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                    TextButton(
                        onClick = {
                            editor.setCameraTour(draft)
                            onDismiss()
                        },
                        modifier = Modifier.testTag(EditorTestTags.TOUR_SAVE)
                    ) {
                        Text(stringResource(R.string.tour_save))
                    }
                }
            }
        }
    }
}

@Composable
private fun TourPreview(
    pages: List<ComicPage>,
    tour: CameraTour,
    timeMs: Int,
    safeArea: Boolean,
    onFocusDrag: (Float, Float) -> Unit
) {
    val frame = tour.frameAt(timeMs)
    val page = pages.getOrNull(frame.pageIndex) ?: pages.first()
    val previewDescription = stringResource(R.string.tour_preview_description)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(PREVIEW_HEIGHT_DP.dp)
            .background(Color(PREVIEW_BACKGROUND))
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val focus = frame.focus
        val scale = min(widthPx / focus.width, heightPx / focus.height).coerceAtLeast(0.001f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(PREVIEW_HEIGHT_DP.dp)
                .testTag(EditorTestTags.TOUR_PREVIEW)
                .semantics { contentDescription = previewDescription }
                .pointerInput(tour, timeMs, scale) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onFocusDrag(-drag.x / scale, -drag.y / scale)
                    }
                }
        ) {
            val offsetX = (widthPx - focus.width * scale) / 2f - focus.x * scale
            val offsetY = (heightPx - focus.height * scale) / 2f - focus.y * scale
            PageRenderer.draw(
                canvas = drawContext.canvas.nativeCanvas,
                page = page,
                view = PageRenderView(
                    scale = scale,
                    offsetX = offsetX,
                    offsetY = offsetY,
                    showGuides = false
                )
            )
            if (safeArea) {
                val inset = min(widthPx, heightPx) * SAFE_AREA_FRACTION
                drawRect(
                    color = PreviewSafeArea,
                    topLeft = Offset(inset, inset),
                    size = Size(widthPx - inset * 2, heightPx - inset * 2),
                    style = Stroke(
                        width = SAFE_AREA_STROKE_DP * density,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(6f * density, 4f * density)
                        )
                    )
                )
            }
        }
    }
}

@Composable
private fun OutputControls(tour: CameraTour, onChange: (CameraTour) -> Unit) {
    Text(stringResource(R.string.tour_output))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
            selected = tour.widthPx == WIDTH_1080P,
            onClick = { onChange(tour.copy(widthPx = WIDTH_1080P, heightPx = HEIGHT_1080P)) },
            label = { Text(stringResource(R.string.tour_1080p)) },
            modifier = Modifier.testTag(EditorTestTags.TOUR_1080P)
        )
        FilterChip(
            selected = tour.widthPx == WIDTH_1440P,
            onClick = { onChange(tour.copy(widthPx = WIDTH_1440P, heightPx = HEIGHT_1440P)) },
            label = { Text(stringResource(R.string.tour_1440p)) },
            modifier = Modifier.testTag(EditorTestTags.TOUR_1440P)
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
            selected = tour.fps == FPS_30,
            onClick = { onChange(tour.copy(fps = FPS_30)) },
            label = { Text(stringResource(R.string.tour_fps_30)) },
            modifier = Modifier.testTag(EditorTestTags.TOUR_FPS_30)
        )
        FilterChip(
            selected = tour.fps == FPS_60,
            onClick = { onChange(tour.copy(fps = FPS_60)) },
            label = { Text(stringResource(R.string.tour_fps_60)) },
            modifier = Modifier.testTag(EditorTestTags.TOUR_FPS_60)
        )
    }
}

@Composable
private fun KeyframePicker(keyframes: List<CameraKeyframe>, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        keyframes.forEachIndexed { index, keyframe ->
            val label = keyframe.label.ifBlank { stringResource(R.string.tour_page, keyframe.pageIndex + 1) }
            Text(
                text = "$index · $label",
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.primary.copy(
                            alpha = if (index == selected) KEYFRAME_SELECTED_ALPHA else 0f
                        )
                    )
                    .clickable { onSelect(index) }
                    .testTag("${EditorTestTags.TOUR_KEYFRAME}-$index")
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun KeyframeEditor(
    keyframe: CameraKeyframe,
    onEdit: (CameraKeyframe) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean
) {
    Text(stringResource(R.string.tour_travel, keyframe.travelMs))
    Slider(
        value = keyframe.travelMs.toFloat(),
        onValueChange = { onEdit(keyframe.copy(travelMs = it.toInt())) },
        valueRange = 0f..MAX_TRAVEL_MS.toFloat()
    )
    Text(stringResource(R.string.tour_hold, keyframe.holdMs))
    Slider(
        value = keyframe.holdMs.toFloat(),
        onValueChange = { onEdit(keyframe.copy(holdMs = it.toInt())) },
        valueRange = 0f..MAX_HOLD_MS.toFloat()
    )
    Text(stringResource(R.string.tour_easing))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
            selected = keyframe.easing == CameraEasing.LINEAR,
            onClick = { onEdit(keyframe.copy(easing = CameraEasing.LINEAR)) },
            label = { Text(stringResource(R.string.tour_linear)) }
        )
        FilterChip(
            selected = keyframe.easing == CameraEasing.SMOOTH,
            onClick = { onEdit(keyframe.copy(easing = CameraEasing.SMOOTH)) },
            label = { Text(stringResource(R.string.tour_smooth)) }
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onMoveUp, enabled = canMoveUp) { Text(stringResource(R.string.tour_up)) }
        TextButton(onClick = onMoveDown, enabled = canMoveDown) { Text(stringResource(R.string.tour_down)) }
        TextButton(onClick = onDelete) { Text(stringResource(R.string.tour_delete)) }
    }
}

@Composable
private fun AddKeyframeControls(
    pages: List<ComicPage>,
    pageIndex: Int,
    panelIndex: Int,
    onPage: (Int) -> Unit,
    onPanel: (Int) -> Unit,
    onAddPage: () -> Unit,
    onAddPanel: () -> Unit
) {
    Text(stringResource(R.string.tour_add_scope))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        pages.forEachIndexed { index, _ ->
            FilterChip(
                selected = pageIndex == index,
                onClick = { onPage(index) },
                label = { Text(stringResource(R.string.tour_page, index + 1)) }
            )
        }
    }
    val panels = pages.getOrNull(pageIndex)?.panels?.sortedBy { it.readingOrder }.orEmpty()
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        panels.forEachIndexed { index, _ ->
            FilterChip(
                selected = panelIndex == index,
                onClick = { onPanel(index) },
                label = { Text(stringResource(R.string.tour_panel, index + 1)) }
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(
            onClick = onAddPage,
            modifier = Modifier.testTag(EditorTestTags.TOUR_ADD_PAGE)
        ) {
            Text(stringResource(R.string.tour_add_page))
        }
        TextButton(
            onClick = onAddPanel,
            enabled = panels.isNotEmpty(),
            modifier = Modifier.testTag(EditorTestTags.TOUR_ADD_PANEL)
        ) {
            Text(stringResource(R.string.tour_add_panel))
        }
    }
}

private fun CameraTour.withKeyframe(keyframe: CameraKeyframe): CameraTour = copy(keyframes = keyframes + keyframe)

private fun List<CameraKeyframe>.swap(first: Int, second: Int): List<CameraKeyframe> {
    if (first !in indices || second !in indices) return this
    val copy = toMutableList()
    val item = copy[first]
    copy[first] = copy[second]
    copy[second] = item
    return copy
}

private fun pageRect(page: ComicPage): RectPt = RectPt(0f, 0f, page.spec.widthPt, page.spec.heightPt)

private fun panelFocus(panel: Panel, page: ComicPage): RectPt {
    val pageBounds = pageRect(page)
    val expanded = panel.frame.expanded(PANEL_PADDING_PT)
    val width = expanded.width.coerceAtMost(pageBounds.width)
    val height = expanded.height.coerceAtMost(pageBounds.height)
    return RectPt(
        x = expanded.x.coerceIn(0f, pageBounds.right - width),
        y = expanded.y.coerceIn(0f, pageBounds.bottom - height),
        width = width,
        height = height
    )
}
