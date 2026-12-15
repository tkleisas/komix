package dev.komix.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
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
private val PALETTE_SCREEN_MARGIN = 16.dp
private val MIN_EXPANDED_WIDTH = 240.dp
private val VERTICAL_PALETTE_WIDTH = 168.dp
private val MAX_EXPANDED_WIDTH = 720.dp

@Composable
fun FloatingToolPalette(
    editor: EditorStateHolder,
    paletteX: Float,
    paletteY: Float,
    collapsed: Boolean,
    vertical: Boolean = false,
    onPlacement: (Float, Float) -> Unit,
    onCollapsedChange: (Boolean) -> Unit,
    onVerticalChange: (Boolean) -> Unit = {},
    onOpenMannequin: () -> Unit,
    onOpenReferenceImage: () -> Unit,
    onOpenReferenceEdit: () -> Unit,
    onOpenFill: () -> Unit,
    onOpenBubble: () -> Unit,
    onEditBubble: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenLayout: () -> Unit,
    onOpenPanelSettings: () -> Unit,
    onOpenSelectionTransform: () -> Unit,
    onOpenScaffoldEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxHeightDp = with(LocalDensity.current) { constraints.maxHeight.toDp() }
        val maxWidthDp = with(LocalDensity.current) { constraints.maxWidth.toDp() }
        val expandedWidth = if (vertical) {
            VERTICAL_PALETTE_WIDTH
        } else {
            (maxWidthDp - PALETTE_SCREEN_MARGIN)
                .coerceIn(MIN_EXPANDED_WIDTH, MAX_EXPANDED_WIDTH)
        }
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
                    onOpenInkLayers = onOpenLayers,
                    onOpenFill = onOpenFill,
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
                    onOpenReferenceImage = onOpenReferenceImage,
                    onOpenReferenceEdit = onOpenReferenceEdit,
                    onOpenFill = onOpenFill,
                    onOpenBubble = onOpenBubble,
                    onEditBubble = onEditBubble,
                    onOpenLayers = onOpenLayers,
                    onOpenLayout = onOpenLayout,
                    onOpenPanelSettings = onOpenPanelSettings,
                    onOpenSelectionTransform = onOpenSelectionTransform,
                    onOpenScaffoldEdit = onOpenScaffoldEdit,
                    vertical = vertical,
                    onVerticalChange = onVerticalChange,
                    width = expandedWidth,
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
private fun CompactPalette(
    editor: EditorStateHolder,
    onExpand: () -> Unit,
    onOpenInkLayers: () -> Unit,
    onOpenFill: () -> Unit,
    dragModifier: Modifier
) {
    val expandDescription = stringResource(R.string.palette_expand)
    val inkLayersDescription = stringResource(R.string.ink_layers)
    val fillColorDescription = stringResource(R.string.fill_colour_tool)
    Row(
        modifier = Modifier.heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DragHandle(dragModifier)
        Text(
            text = stringResource(editor.selectedTool.labelRes()),
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.width(4.dp))
        IconButton(
            onClick = onOpenInkLayers,
            modifier = Modifier
                .semantics { contentDescription = inkLayersDescription }
                .testTag(EditorTestTags.INK_LAYERS_MINI)
        ) {
            InkColorDot(editor.inkColorArgb)
        }
        IconButton(
            onClick = onOpenFill,
            modifier = Modifier
                .semantics { contentDescription = fillColorDescription }
                .testTag(EditorTestTags.FILL_COLOR_MINI)
        ) {
            InkColorDot(editor.fillColorArgb)
        }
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
    onOpenReferenceImage: () -> Unit,
    onOpenReferenceEdit: () -> Unit,
    onOpenFill: () -> Unit,
    onOpenBubble: () -> Unit,
    onEditBubble: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenLayout: () -> Unit,
    onOpenPanelSettings: () -> Unit,
    onOpenSelectionTransform: () -> Unit,
    onOpenScaffoldEdit: () -> Unit,
    width: androidx.compose.ui.unit.Dp,
    vertical: Boolean,
    onVerticalChange: (Boolean) -> Unit,
    maxHeight: androidx.compose.ui.unit.Dp,
    dragModifier: Modifier
) {
    Column(
        modifier = Modifier
            .width(width)
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DragHandle(dragModifier)
            if (!vertical) {
                Text(
                    text = stringResource(R.string.palette_title),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(editor.selectedTool.labelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
            Spacer(Modifier.weight(1f))
            val orientationDescription = stringResource(R.string.palette_orientation)
            IconButton(
                onClick = { onVerticalChange(!vertical) },
                modifier = Modifier
                    .semantics { contentDescription = orientationDescription }
                    .testTag(EditorTestTags.PALETTE_ORIENTATION)
            ) {
                Icon(
                    Icons.Outlined.SwapHoriz,
                    contentDescription = orientationDescription
                )
            }
            val collapseDescription = stringResource(R.string.palette_collapse)
            IconButton(
                onClick = onCollapse,
                modifier = Modifier
                    .semantics { contentDescription = collapseDescription }
                    .testTag(EditorTestTags.PALETTE_COLLAPSE)
            ) {
                Text("▴")
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = if (vertical) 1 else Int.MAX_VALUE,
            horizontalArrangement = if (vertical) Arrangement.Center else Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PaletteIcon(
                Icons.Outlined.Edit,
                R.string.pen_tool,
                {
                    editor.selectTool(EditorTool.PEN)
                },
                EditorTestTags.PEN_TOOL,
                editor.selectedTool == EditorTool.PEN
            )
            PaletteIcon(
                Icons.AutoMirrored.Outlined.Backspace,
                R.string.eraser_tool,
                {
                    editor.selectTool(EditorTool.ERASER)
                },
                EditorTestTags.ERASER_TOOL,
                editor.selectedTool == EditorTool.ERASER
            )
            PaletteIcon(
                Icons.Outlined.Gesture,
                R.string.lasso_tool,
                {
                    editor.selectTool(EditorTool.LASSO)
                },
                EditorTestTags.LASSO_TOOL,
                editor.selectedTool == EditorTool.LASSO
            )
            PaletteIcon(
                Icons.Outlined.TouchApp,
                R.string.select_tool,
                {
                    editor.selectTool(EditorTool.SELECT)
                },
                EditorTestTags.SELECT_TOOL,
                editor.selectedTool == EditorTool.SELECT
            )
            PaletteIcon(
                Icons.Outlined.FormatColorFill,
                R.string.bucket_tool,
                {
                    editor.selectTool(EditorTool.BUCKET)
                },
                "bucket-tool",
                editor.selectedTool == EditorTool.BUCKET
            )
            PaletteIcon(
                Icons.Outlined.Brush,
                R.string.lasso_fill_tool,
                {
                    editor.selectTool(EditorTool.LASSO_FILL)
                },
                "lasso-fill-tool",
                editor.selectedTool == EditorTool.LASSO_FILL
            )
            PaletteIcon(
                Icons.Outlined.Colorize,
                R.string.eyedropper_tool,
                {
                    editor.selectTool(EditorTool.EYEDROPPER)
                },
                "eyedropper-tool",
                editor.selectedTool == EditorTool.EYEDROPPER
            )
            PaletteIcon(Icons.Outlined.FormatPaint, R.string.fill_tool, onOpenFill, EditorTestTags.FILL_TOOL)
            PaletteIcon(
                Icons.Outlined.ChatBubbleOutline,
                R.string.bubble_tool,
                onOpenBubble,
                EditorTestTags.BUBBLE_TOOL
            )
            PaletteIcon(
                Icons.Outlined.AccessibilityNew,
                R.string.figure_tool,
                onOpenMannequin,
                EditorTestTags.MANNEQUIN_TOOL
            )
            PaletteIcon(
                Icons.Outlined.Image,
                R.string.reference_image_tool,
                onOpenReferenceImage,
                EditorTestTags.REFERENCE_IMPORT
            )
            if (editor.selectedReference != null) {
                PaletteIcon(
                    Icons.Outlined.Image,
                    R.string.reference_image_tool,
                    onOpenReferenceEdit,
                    EditorTestTags.REFERENCE_EDIT
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = if (vertical) 1 else Int.MAX_VALUE,
            horizontalArrangement = if (vertical) Arrangement.Center else Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PaletteIcon(
                Icons.Outlined.Description,
                R.string.page_layout,
                {
                    editor.selectMode(EditorMode.PAGE_LAYOUT)
                },
                EditorTestTags.PAGE_MODE,
                editor.mode == EditorMode.PAGE_LAYOUT
            )
            PaletteIcon(
                Icons.Outlined.CropSquare,
                R.string.panel_focus,
                {
                    editor.selectMode(EditorMode.PANEL_FOCUS)
                },
                EditorTestTags.PANEL_MODE,
                editor.mode == EditorMode.PANEL_FOCUS
            )
            if (editor.mode == EditorMode.PAGE_LAYOUT) {
                PaletteIcon(
                    Icons.Outlined.AddBox,
                    R.string.add_panel,
                    editor.panels::addPanel,
                    EditorTestTags.ADD_PANEL
                )
                PaletteIcon(
                    Icons.Outlined.Delete,
                    R.string.delete_panel,
                    editor.panels::deleteActivePanel,
                    EditorTestTags.DELETE_PANEL,
                    enabled =
                        editor.page.panels.size > 1
                )
            } else {
                PaletteIcon(
                    Icons.Outlined.CropFree,
                    R.string.frame_scene,
                    editor::toggleFraming,
                    EditorTestTags.FRAME_TOOL,
                    editor.framing
                )
            }
            PaletteIcon(
                Icons.Outlined.GridOn,
                R.string.guides,
                editor::toggleGuides,
                EditorTestTags.GUIDES,
                editor.showGuides
            )
            if (editor.selectedStrokeIds.isNotEmpty()) {
                PaletteIcon(
                    Icons.Outlined.Delete,
                    R.string.delete_selection,
                    editor.lasso::deleteSelection,
                    EditorTestTags.DELETE_SELECTION
                )
                PaletteIcon(
                    Icons.AutoMirrored.Outlined.RotateRight,
                    R.string.selection_transform,
                    onOpenSelectionTransform,
                    EditorTestTags.SELECTION_TRANSFORM
                )
            }
            if (editor.selectedBubble != null) {
                PaletteIcon(
                    Icons.Outlined.TextFields,
                    R.string.edit_bubble_text,
                    onEditBubble,
                    EditorTestTags.BUBBLE_TEXT_EDIT
                )
            }
            if (editor.selectedScaffold != null) {
                PaletteIcon(
                    Icons.Outlined.Architecture,
                    R.string.scaffold_edit,
                    onOpenScaffoldEdit,
                    EditorTestTags.SCAFFOLD_EDIT
                )
                PaletteIcon(
                    Icons.Outlined.Opacity,
                    R.string.dim_guide,
                    editor.constructionTransforms::toggleDim,
                    EditorTestTags.SCAFFOLD_DIM_PALETTE,
                    selected = dev.komix.app.editor.ConstructionTransformController.isDimmed(
                        editor.selectedScaffoldItem()
                    )
                )
                PaletteIcon(
                    Icons.Outlined.Delete,
                    R.string.scaffold_delete,
                    editor::deleteSelectedScaffold,
                    EditorTestTags.SCAFFOLD_DELETE_PALETTE
                )
            }
            PaletteIcon(
                Icons.Outlined.ContentCopy,
                R.string.clone_panel,
                editor.panels::cloneActivePanel,
                EditorTestTags.CLONE_PANEL
            )
            PaletteIcon(
                Icons.Outlined.Visibility,
                R.string.trace_mode,
                editor::toggleTraceMode,
                EditorTestTags.TRACE_TOOL,
                editor.traceMode
            )
            PaletteIcon(Icons.Outlined.Layers, R.string.ink_layers, onOpenLayers, EditorTestTags.PALETTE_LAYERS)
            PaletteIcon(
                Icons.AutoMirrored.Outlined.ViewList,
                R.string.panel_settings,
                onOpenPanelSettings,
                EditorTestTags.PANEL_SETTINGS
            )
            PaletteIcon(Icons.Outlined.Dashboard, R.string.layout_tool, onOpenLayout, EditorTestTags.LAYOUT_TOOL)
        }
    }
}

@Composable
private fun PaletteIcon(
    icon: ImageVector,
    labelRes: Int,
    onClick: () -> Unit,
    tag: String,
    selected: Boolean = false,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(44.dp)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                CircleShape
            )
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(labelRes),
            tint = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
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
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(Color(colorArgb))
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
    )
}
