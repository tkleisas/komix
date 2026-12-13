package dev.komix.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorMode
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.editor.EditorTool
import kotlin.math.roundToInt

private const val DRAG_HANDLE_LINES = 3

@Composable
fun FloatingToolPalette(
    editor: EditorStateHolder,
    paletteX: Float,
    paletteY: Float,
    collapsed: Boolean,
    onPlacement: (Float, Float) -> Unit,
    onCollapsedChange: (Boolean) -> Unit,
    onOpenMannequin: () -> Unit,
    onOpenFill: () -> Unit,
    onOpenBubble: () -> Unit,
    onEditBubble: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxHeightDp = with(LocalDensity.current) { constraints.maxHeight.toDp() }
        var size by remember { mutableStateOf(IntSize.Zero) }
        var dragOffset by remember { mutableStateOf(Offset.Zero) }
        val availableX = (constraints.maxWidth - size.width).coerceAtLeast(0)
        val availableY = (constraints.maxHeight - size.height).coerceAtLeast(0)
        val x = (paletteX * availableX + dragOffset.x).coerceIn(0f, availableX.toFloat())
        val y = (paletteY * availableY + dragOffset.y).coerceIn(0f, availableY.toFloat())

        Surface(
            modifier = Modifier
                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .onGloballyPositioned { size = it.size }
                .testTag(EditorTestTags.TOOL_PALETTE),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp
        ) {
            if (collapsed) {
                CompactPalette(
                    editor = editor,
                    onExpand = { onCollapsedChange(false) },
                    dragModifier = Modifier.paletteDrag(
                        onDragEnd = {
                            val baseX = paletteX * availableX
                            val baseY = paletteY * availableY
                            val finalX = (baseX + dragOffset.x).coerceIn(0f, availableX.toFloat())
                            val finalY = (baseY + dragOffset.y).coerceIn(0f, availableY.toFloat())
                            onPlacement(
                                finalX / availableX.toFloat().coerceAtLeast(1f),
                                finalY / availableY.toFloat().coerceAtLeast(1f)
                            )
                            dragOffset = Offset.Zero
                        },
                        onDrag = { dragOffset += it }
                    )
                )
            } else {
                ExpandedPalette(
                    editor = editor,
                    onCollapse = { onCollapsedChange(true) },
                    onOpenMannequin = onOpenMannequin,
                    onOpenFill = onOpenFill,
                    onOpenBubble = onOpenBubble,
                    onEditBubble = onEditBubble,
                    maxHeight = maxHeightDp,
                    dragModifier = Modifier.paletteDrag(
                        onDragEnd = {
                            val baseX = paletteX * availableX
                            val baseY = paletteY * availableY
                            val finalX = (baseX + dragOffset.x).coerceIn(0f, availableX.toFloat())
                            val finalY = (baseY + dragOffset.y).coerceIn(0f, availableY.toFloat())
                            onPlacement(
                                finalX / availableX.toFloat().coerceAtLeast(1f),
                                finalY / availableY.toFloat().coerceAtLeast(1f)
                            )
                            dragOffset = Offset.Zero
                        },
                        onDrag = { dragOffset += it }
                    )
                )
            }
        }
    }
}

private fun EditorTool.labelRes(): Int = when (this) {
    EditorTool.PEN -> R.string.pen_tool
    EditorTool.ERASER -> R.string.eraser_tool
    EditorTool.LASSO -> R.string.lasso_tool
    EditorTool.BUCKET -> R.string.bucket_tool
    EditorTool.LASSO_FILL -> R.string.lasso_fill_tool
    EditorTool.EYEDROPPER -> R.string.eyedropper_tool
    EditorTool.SELECT -> R.string.select_tool
}

@Composable
private fun Modifier.paletteDrag(onDragEnd: () -> Unit, onDrag: (Offset) -> Unit): Modifier {
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDrag by rememberUpdatedState(onDrag)
    return pointerInput(Unit) {
        detectDragGestures(
            onDragCancel = { currentOnDragEnd() },
            onDragEnd = { currentOnDragEnd() }
        ) { change, amount ->
            change.consume()
            currentOnDrag(amount)
        }
    }
}

@Composable
private fun CompactPalette(editor: EditorStateHolder, onExpand: () -> Unit, dragModifier: Modifier) {
    val expandDescription = stringResource(R.string.palette_expand)
    Row(
        modifier = Modifier.heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DragHandle(dragModifier)
        Text(
            text = stringResource(editor.selectedTool.labelRes()),
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.width(8.dp))
        InkColorDot(editor.inkColorArgb)
        TextButton(
            onClick = onExpand,
            modifier = Modifier
                .semantics { contentDescription = expandDescription }
                .testTag(EditorTestTags.PALETTE_EXPAND)
        ) {
            Text("▾")
        }
    }
}

@Composable
private fun ExpandedPalette(
    editor: EditorStateHolder,
    onCollapse: () -> Unit,
    onOpenMannequin: () -> Unit,
    onOpenFill: () -> Unit,
    onOpenBubble: () -> Unit,
    onEditBubble: () -> Unit,
    maxHeight: androidx.compose.ui.unit.Dp,
    dragModifier: Modifier
) {
    Column(
        modifier = Modifier
            .width(336.dp)
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DragHandle(dragModifier)
            Text(stringResource(R.string.palette_title), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = editor::toggleTraceMode,
                modifier = Modifier.testTag(EditorTestTags.TRACE_TOOL)
            ) {
                Text(
                    text = stringResource(R.string.trace_mode),
                    color = if (editor.traceMode) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            TextButton(onClick = editor.panels::cloneActivePanel) {
                Text(stringResource(R.string.clone_panel))
            }
            TextButton(
                onClick = onCollapse,
                modifier = Modifier.testTag(EditorTestTags.PALETTE_COLLAPSE)
            ) {
                Text("▴")
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = editor.selectedTool == EditorTool.PEN,
                onClick = { editor.selectTool(EditorTool.PEN) },
                label = { Text(stringResource(R.string.pen_tool)) },
                modifier = Modifier.testTag(EditorTestTags.PEN_TOOL)
            )
            FilterChip(
                selected = editor.selectedTool == EditorTool.ERASER,
                onClick = { editor.selectTool(EditorTool.ERASER) },
                label = { Text(stringResource(R.string.eraser_tool)) },
                modifier = Modifier.testTag(EditorTestTags.ERASER_TOOL)
            )
            FilterChip(
                selected = editor.selectedTool == EditorTool.LASSO,
                onClick = { editor.selectTool(EditorTool.LASSO) },
                label = { Text(stringResource(R.string.lasso_tool)) },
                modifier = Modifier.testTag(EditorTestTags.LASSO_TOOL)
            )
            FilterChip(
                selected = editor.selectedTool == EditorTool.BUCKET,
                onClick = { editor.selectTool(EditorTool.BUCKET) },
                label = { Text(stringResource(R.string.bucket_tool)) }
            )
            FilterChip(
                selected = editor.selectedTool == EditorTool.LASSO_FILL,
                onClick = { editor.selectTool(EditorTool.LASSO_FILL) },
                label = { Text(stringResource(R.string.lasso_fill_tool)) }
            )
            FilterChip(
                selected = editor.selectedTool == EditorTool.EYEDROPPER,
                onClick = { editor.selectTool(EditorTool.EYEDROPPER) },
                label = { Text(stringResource(R.string.eyedropper_tool)) }
            )
            FilterChip(
                selected = editor.selectedTool == EditorTool.SELECT,
                onClick = { editor.selectTool(EditorTool.SELECT) },
                label = { Text(stringResource(R.string.select_tool)) },
                modifier = Modifier.testTag(EditorTestTags.SELECT_TOOL)
            )
            TextButton(
                onClick = onOpenMannequin,
                modifier = Modifier.testTag(EditorTestTags.MANNEQUIN_TOOL)
            ) {
                Text(stringResource(R.string.figure_tool))
            }
            TextButton(
                onClick = onOpenFill,
                modifier = Modifier.testTag(EditorTestTags.FILL_TOOL)
            ) {
                Text(stringResource(R.string.fill_tool))
            }
            TextButton(
                onClick = onOpenBubble,
                modifier = Modifier.testTag(EditorTestTags.BUBBLE_TOOL)
            ) {
                Text(stringResource(R.string.bubble_tool))
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = editor.mode == EditorMode.PAGE_LAYOUT,
                onClick = { editor.selectMode(EditorMode.PAGE_LAYOUT) },
                label = { Text(stringResource(R.string.page_layout)) },
                modifier = Modifier.testTag(EditorTestTags.PAGE_MODE)
            )
            FilterChip(
                selected = editor.mode == EditorMode.PANEL_FOCUS,
                onClick = { editor.selectMode(EditorMode.PANEL_FOCUS) },
                label = { Text(stringResource(R.string.panel_focus)) },
                modifier = Modifier.testTag(EditorTestTags.PANEL_MODE)
            )
            if (editor.selectedBubble != null) {
                TextButton(
                    onClick = onEditBubble,
                    modifier = Modifier.testTag(EditorTestTags.BUBBLE_TEXT_EDIT)
                ) {
                    Text(stringResource(R.string.edit_bubble_text))
                }
            }
            if (editor.mode == EditorMode.PAGE_LAYOUT) {
                TextButton(
                    onClick = editor.panels::addPanel,
                    modifier = Modifier.testTag(EditorTestTags.ADD_PANEL)
                ) {
                    Text(stringResource(R.string.add_panel))
                }
                TextButton(
                    onClick = editor.panels::deleteActivePanel,
                    enabled = editor.page.panels.size > 1,
                    modifier = Modifier.testTag(EditorTestTags.DELETE_PANEL)
                ) {
                    Text(stringResource(R.string.delete_panel))
                }
            } else if (editor.selectedStrokeIds.isNotEmpty()) {
                TextButton(
                    onClick = editor.lasso::deleteSelection,
                    modifier = Modifier.testTag(EditorTestTags.DELETE_SELECTION)
                ) {
                    Text(stringResource(R.string.delete_selection))
                }
                FilterChip(
                    selected = editor.showGuides,
                    onClick = editor::toggleGuides,
                    label = { Text(stringResource(R.string.guides)) },
                    modifier = Modifier.testTag(EditorTestTags.GUIDES)
                )
            } else {
                FilterChip(
                    selected = editor.framing,
                    onClick = { editor.toggleFraming() },
                    label = { Text(stringResource(R.string.frame_scene)) },
                    modifier = Modifier.testTag(EditorTestTags.FRAME_TOOL)
                )
                FilterChip(
                    selected = editor.showGuides,
                    onClick = editor::toggleGuides,
                    label = { Text(stringResource(R.string.guides)) },
                    modifier = Modifier.testTag(EditorTestTags.GUIDES)
                )
            }
        }
    }
}

@Composable
private fun DragHandle(modifier: Modifier) {
    val moveDescription = stringResource(R.string.palette_move)
    Box(
        modifier = modifier
            .size(40.dp)
            .testTag(EditorTestTags.PALETTE_DRAG)
            .semantics { contentDescription = moveDescription },
        contentAlignment = Alignment.Center
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(DRAG_HANDLE_LINES) {
                Box(
                    modifier = Modifier
                        .size(width = 14.dp, height = 2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }
}

@Composable
private fun InkColorDot(colorArgb: Int) {
    val description = stringResource(R.string.ink_colour)
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(Color(colorArgb))
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .semantics { contentDescription = description }
    )
}
