package dev.komix.app.ui.editor

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.komix.app.R
import dev.komix.app.data.ReferenceImageImporter
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.editor.EditorTool
import dev.komix.app.editor.SaveState
import dev.komix.app.export.PageExporter
import dev.komix.app.export.PdfExportOptions
import dev.komix.app.export.ShareExporter
import dev.komix.app.export.VideoExporter
import dev.komix.app.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    editor: EditorStateHolder,
    settings: AppSettings,
    onPalettePlacement: (Float, Float) -> Unit,
    onPaletteCollapsed: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onPaletteVerticalChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showMannequin by remember { mutableStateOf(false) }
    var showBookLibrary by remember { mutableStateOf(false) }
    var showPageNavigator by remember { mutableStateOf(false) }
    var showReferenceEdit by remember { mutableStateOf(false) }
    var showFill by remember { mutableStateOf(false) }
    var showBubble by remember { mutableStateOf(false) }
    var showBubbleText by remember { mutableStateOf(false) }
    var showLayers by remember { mutableStateOf(false) }
    var showTour by remember { mutableStateOf(false) }
    var showLayout by remember { mutableStateOf(false) }
    var showPanelSettings by remember { mutableStateOf(false) }
    var showSelectionTransform by remember { mutableStateOf(false) }
    var showScaffoldEdit by remember { mutableStateOf(false) }
    var showPdfDialog by remember { mutableStateOf(false) }
    var focusMode by remember { mutableStateOf(false) }
    var videoProgress by remember { mutableStateOf<Int?>(null) }
    var pendingPngDpi by remember { mutableIntStateOf(PageExporter.DEFAULT_DPI) }
    var pendingPdfOptions by remember {
        mutableStateOf(PdfExportOptions(bleedPt = PRINT_BLEED_PT, cropMarks = true))
    }
    val pngDoneMessage = stringResource(R.string.export_png_done)
    val pdfDoneMessage = stringResource(R.string.export_pdf_done)
    val exportFailedMessage = stringResource(R.string.export_failed)
    val videoDoneMessage = stringResource(R.string.export_video_done)
    val videoFailedMessage = stringResource(R.string.export_video_failed)
    val shareTitle = stringResource(R.string.share)
    val shareFailedMessage = stringResource(R.string.export_failed)
    SystemBarsEffect(focusMode)

    val pngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val message = runCatching {
                    withContext(Dispatchers.IO) {
                        PageExporter.writePng(context.contentResolver, uri, editor.page, pendingPngDpi)
                    }
                }.fold(
                    onSuccess = { pngDoneMessage },
                    onFailure = { exportFailedMessage }
                )
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val message = runCatching {
                    withContext(Dispatchers.IO) {
                        PageExporter.writePdf(context.contentResolver, uri, editor.page, pendingPdfOptions)
                    }
                }.fold(
                    onSuccess = { pdfDoneMessage },
                    onFailure = { exportFailedMessage }
                )
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val referenceImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    runCatching { ReferenceImageImporter.read(context.contentResolver, uri) }
                }.getOrNull()
                if (imported != null) {
                    editor.referenceImages.add(imported)
                    showReferenceEdit = true
                } else {
                    snackbarHostState.showSnackbar(exportFailedMessage)
                }
            }
        }
    }

    val videoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("video/mp4")
    ) { uri ->
        if (uri != null) {
            val project = editor.project
            val tour = editor.cameraTour
            videoProgress = 0
            scope.launch {
                val message = runCatching {
                    withContext(Dispatchers.IO) {
                        VideoExporter.writeMp4(
                            resolver = context.contentResolver,
                            uri = uri,
                            project = project,
                            tour = tour,
                            onProgress = { done, total ->
                                videoProgress = (done * PERCENT_SCALE / total).coerceIn(0, PERCENT_SCALE)
                            }
                        )
                    }
                }.fold(
                    onSuccess = { videoDoneMessage },
                    onFailure = { videoFailedMessage }
                )
                videoProgress = null
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val sharePngAction: () -> Unit = {
        scope.launch {
            val intent = runCatching {
                withContext(Dispatchers.IO) { ShareExporter.sharePng(context, editor.page) }
            }.getOrNull()
            if (intent != null) {
                context.startActivity(Intent.createChooser(intent, shareTitle))
            } else {
                snackbarHostState.showSnackbar(shareFailedMessage)
            }
        }
    }
    val sharePdfAction: () -> Unit = {
        scope.launch {
            val intent = runCatching {
                withContext(Dispatchers.IO) { ShareExporter.sharePdf(context, editor.page) }
            }.getOrNull()
            if (intent != null) {
                context.startActivity(Intent.createChooser(intent, shareTitle))
            } else {
                snackbarHostState.showSnackbar(shareFailedMessage)
            }
        }
    }
    val shareVideoAction: () -> Unit = {
        val project = editor.project
        val tour = editor.cameraTour
        videoProgress = 0
        scope.launch {
            val intent = runCatching {
                withContext(Dispatchers.IO) {
                    val file = ShareExporter.prepareVideo(
                        context = context,
                        project = project,
                        tour = tour,
                        onProgress = { done, total ->
                            videoProgress = (done * PERCENT_SCALE / total)
                                .coerceIn(0, PERCENT_SCALE)
                        }
                    )
                    ShareExporter.shareFile(context, file, ShareExporter.VIDEO_MIME)
                }
            }.getOrNull()
            videoProgress = null
            if (intent != null) {
                context.startActivity(Intent.createChooser(intent, shareTitle))
            } else {
                snackbarHostState.showSnackbar(videoFailedMessage)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (!focusMode) {
                BoxWithConstraints {
                    val compact = maxWidth < 1000.dp
                    if (!compact) {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = locationLabel(editor),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(editor.saveState.labelRes()),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.testTag(EditorTestTags.SAVE_STATE)
                                    )
                                }
                            },
                            actions = {
                                TopTextAction(EditorTestTags.PAGE_NAVIGATOR, stringResource(R.string.pages)) {
                                    showPageNavigator = true
                                }
                                TopTextAction(EditorTestTags.BOOK_LIBRARY, stringResource(R.string.books)) {
                                    showBookLibrary = true
                                }
                                TopTextAction(
                                    EditorTestTags.UNDO,
                                    stringResource(R.string.undo),
                                    editor.canUndo,
                                    editor::undo
                                )
                                TopTextAction(
                                    EditorTestTags.REDO,
                                    stringResource(R.string.redo),
                                    editor.canRedo,
                                    editor::redo
                                )
                                TopTextAction(EditorTestTags.FOCUS_TOGGLE, stringResource(R.string.focus_mode)) {
                                    focusMode = true
                                }
                                TopTextAction(EditorTestTags.TOUR_TOOL, stringResource(R.string.tour_tool)) {
                                    showTour = true
                                }
                                ExportMenu(
                                    onExportPng = { dpi ->
                                        pendingPngDpi = dpi
                                        pngLauncher.launch("komix-page-$dpi-dpi.png")
                                    },
                                    onOpenPdfSettings = { showPdfDialog = true },
                                    onExportVideo = { videoLauncher.launch("komix-tour.mp4") },
                                    onSharePng = sharePngAction,
                                    onSharePdf = sharePdfAction,
                                    onShareVideo = shareVideoAction
                                )
                                TopTextAction(
                                    EditorTestTags.SETTINGS,
                                    stringResource(R.string.settings),
                                    onClick = onOpenSettings
                                )
                            }
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                                    Text(
                                        text = locationLabel(editor),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(editor.saveState.labelRes()),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.testTag(EditorTestTags.SAVE_STATE)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TopIconAction(
                                        Icons.Outlined.Description,
                                        R.string.pages,
                                        EditorTestTags.PAGE_NAVIGATOR
                                    ) {
                                        showPageNavigator = true
                                    }
                                    TopIconAction(
                                        Icons.Outlined.MenuBook,
                                        R.string.books,
                                        EditorTestTags.BOOK_LIBRARY
                                    ) {
                                        showBookLibrary = true
                                    }
                                    TopIconAction(
                                        Icons.Outlined.Undo,
                                        R.string.undo,
                                        EditorTestTags.UNDO,
                                        editor.canUndo,
                                        editor::undo
                                    )
                                    TopIconAction(
                                        Icons.Outlined.Redo,
                                        R.string.redo,
                                        EditorTestTags.REDO,
                                        editor.canRedo,
                                        editor::redo
                                    )
                                    TopIconAction(
                                        Icons.Outlined.CenterFocusStrong,
                                        R.string.focus_mode,
                                        EditorTestTags.FOCUS_TOGGLE
                                    ) {
                                        focusMode = true
                                    }
                                    TopIconAction(Icons.Outlined.Movie, R.string.tour_tool, EditorTestTags.TOUR_TOOL) {
                                        showTour = true
                                    }
                                    ExportMenu(
                                        compact = true,
                                        onExportPng = { dpi ->
                                            pendingPngDpi = dpi
                                            pngLauncher.launch("komix-page-$dpi-dpi.png")
                                        },
                                        onOpenPdfSettings = { showPdfDialog = true },
                                        onExportVideo = { videoLauncher.launch("komix-tour.mp4") },
                                        onSharePng = sharePngAction,
                                        onSharePdf = sharePdfAction,
                                        onShareVideo = shareVideoAction
                                    )
                                    TopIconAction(Icons.Outlined.Settings, R.string.settings, EditorTestTags.SETTINGS) {
                                        onOpenSettings()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!focusMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp
                ) {
                    PanelSelector(editor = editor, onOpenLayers = { showLayers = true })
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            PageEditor(editor = editor, modifier = Modifier.fillMaxSize())
            if (!focusMode) {
                FloatingToolPalette(
                    editor = editor,
                    paletteX = settings.paletteX,
                    paletteY = settings.paletteY,
                    collapsed = settings.paletteCollapsed,
                    vertical = settings.paletteVertical,
                    onPlacement = onPalettePlacement,
                    onCollapsedChange = onPaletteCollapsed,
                    onVerticalChange = onPaletteVerticalChange,
                    onOpenMannequin = { showMannequin = true },
                    onOpenReferenceImage = { referenceImageLauncher.launch(arrayOf("image/*")) },
                    onOpenReferenceEdit = { showReferenceEdit = true },
                    onOpenFill = { showFill = true },
                    onOpenBubble = { showBubble = true },
                    onEditBubble = { showBubbleText = true },
                    onOpenLayers = { showLayers = true },
                    onOpenLayout = { showLayout = true },
                    onOpenPanelSettings = { showPanelSettings = true },
                    onOpenSelectionTransform = { showSelectionTransform = true },
                    onOpenScaffoldEdit = { showScaffoldEdit = true }
                )
            } else {
                TextButton(
                    onClick = { focusMode = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .testTag(EditorTestTags.FOCUS_EXIT)
                ) {
                    Text(stringResource(R.string.exit_focus))
                }
            }
        }
    }

    if (showPageNavigator) {
        PageNavigatorDialog(editor = editor, onDismiss = { showPageNavigator = false })
    }

    if (showBookLibrary) {
        BookLibraryDialog(editor = editor, onDismiss = { showBookLibrary = false })
    }

    if (showReferenceEdit) {
        ReferenceImageDialog(editor = editor, onDismiss = { showReferenceEdit = false })
    }

    if (showMannequin) {
        MannequinDialog(
            customPoses = editor.project.settings.customPoses,
            actions = MannequinDialogActions(
                onAdd = { spec -> editor.panels.addGuide(spec) },
                onSavePose = editor::saveCustomPose,
                onRenamePose = editor::renameCustomPose,
                onDeletePose = editor::deleteCustomPose
            ),
            onDismiss = { showMannequin = false }
        )
    }

    if (showFill) {
        FillDialog(
            onFillColor = { color, expand, feather ->
                editor.panels.fillPanel(color, expand, feather)
            },
            onApplyTone = { tone, expand, feather ->
                editor.panels.tonePanel(tone, expand, feather)
            },
            onBucket = { color, expand, feather ->
                editor.setFillColor(color, expand, feather)
                editor.selectTool(EditorTool.BUCKET)
            },
            onLassoFill = { color, expand, feather ->
                editor.setFillColor(color, expand, feather)
                editor.selectTool(EditorTool.LASSO_FILL)
            },
            onDismiss = { showFill = false }
        )
    }

    if (showBubbleText) {
        val bubble = editor.selectedBubbleItem()
        if (bubble != null) {
            BubbleTextDialog(
                initialText = bubble.text,
                initialBold = bubble.runs.firstOrNull()?.bold ?: false,
                initialItalic = bubble.runs.firstOrNull()?.italic ?: false,
                onApply = { text, bold, italic ->
                    editor.updateSelectedBubbleText(text, bold, italic)
                },
                onDismiss = { showBubbleText = false }
            )
        }
    }

    if (showBubble) {
        BubbleDialog(
            onAdd = { kind, text, pageScoped, runs ->
                if (pageScoped) {
                    editor.addPageBubble(kind, text, runs)
                } else {
                    editor.panels.addBubble(kind, text, runs)
                }
            },
            onDismiss = { showBubble = false }
        )
    }

    if (showLayers) {
        InkLayersDialog(
            editor = editor,
            onTransformSelection = {
                showLayers = false
                showSelectionTransform = true
            },
            onDismiss = { showLayers = false }
        )
    }

    if (showTour) {
        TourDialog(editor = editor, onDismiss = { showTour = false })
    }

    if (showLayout) {
        LayoutDialog(editor = editor, onDismiss = { showLayout = false })
    }

    if (showPanelSettings) {
        PanelSettingsDialog(editor = editor, onDismiss = { showPanelSettings = false })
    }

    if (showSelectionTransform) {
        SelectionTransformDialog(
            editor = editor,
            onDismiss = { showSelectionTransform = false }
        )
    }

    if (showScaffoldEdit) {
        ScaffoldEditDialog(editor = editor, onDismiss = { showScaffoldEdit = false })
    }

    if (showPdfDialog) {
        PdfExportDialog(
            initial = pendingPdfOptions,
            onExport = { options ->
                pendingPdfOptions = options
                showPdfDialog = false
                pdfLauncher.launch("komix-page-print.pdf")
            },
            onDismiss = { showPdfDialog = false }
        )
    }

    videoProgress?.let { percent ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.export_video_title)) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(48.dp))
                    Text(stringResource(R.string.export_video_progress, percent))
                }
            },
            confirmButton = {}
        )
    }
}

private fun locationLabel(editor: EditorStateHolder): String {
    val story = editor.activeStory
    val pageIndex = story?.pageIds?.indexOf(editor.activePageId)?.plus(1) ?: 1
    return "${editor.activeBook.title} · ${story?.title.orEmpty()} · Page $pageIndex"
}

@Composable
private fun SystemBarsEffect(focusMode: Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    val window = context.findActivity()?.window
    LaunchedEffect(focusMode, window, view) {
        if (window == null) return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (focusMode) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

private const val PERCENT_SCALE = 100
private const val SIX_HUNDRED_DPI = 600
private const val PRINT_BLEED_PT = 9f

@Composable
private fun TopTextAction(tag: String, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.testTag(tag)) {
        Text(label, maxLines = 1)
    }
}

@Composable
private fun TopIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    labelRes: Int,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.testTag(tag)) {
        Icon(icon, contentDescription = stringResource(labelRes))
    }
}

@Composable
private fun ExportMenu(
    compact: Boolean = false,
    onExportPng: (Int) -> Unit,
    onOpenPdfSettings: () -> Unit,
    onExportVideo: () -> Unit,
    onSharePng: () -> Unit,
    onSharePdf: () -> Unit,
    onShareVideo: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        if (compact) {
            IconButton(
                onClick = { expanded = true },
                modifier = Modifier.testTag(EditorTestTags.EXPORT_MENU)
            ) {
                Icon(
                    Icons.Outlined.IosShare,
                    contentDescription = stringResource(R.string.export),
                    tint = LocalContentColor.current
                )
            }
        } else {
            TextButton(
                onClick = { expanded = true },
                modifier = Modifier.testTag(EditorTestTags.EXPORT_MENU)
            ) {
                Text(stringResource(R.string.export), maxLines = 1)
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_png_300)) },
                onClick = {
                    expanded = false
                    onExportPng(PageExporter.DEFAULT_DPI)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_png_600)) },
                onClick = {
                    expanded = false
                    onExportPng(SIX_HUNDRED_DPI)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_pdf_print)) },
                onClick = {
                    expanded = false
                    onOpenPdfSettings()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_video)) },
                onClick = {
                    expanded = false
                    onExportVideo()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share_png)) },
                onClick = {
                    expanded = false
                    onSharePng()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share_pdf)) },
                onClick = {
                    expanded = false
                    onSharePdf()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share_video)) },
                onClick = {
                    expanded = false
                    onShareVideo()
                }
            )
        }
    }
}

@Composable
private fun PanelSelector(editor: EditorStateHolder, onOpenLayers: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag(EditorTestTags.PANEL_SELECTOR),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        editor.page.panels.sortedBy { it.readingOrder }.forEachIndexed { index, panel ->
            FilterChip(
                selected = editor.activePanelId == panel.id,
                onClick = { editor.selectPanel(panel.id) },
                label = { Text(stringResource(R.string.panel_label, index + 1)) },
                modifier = Modifier.testTag(EditorTestTags.panelChip(panel.id.value))
            )
        }
        TextButton(
            onClick = onOpenLayers,
            modifier = Modifier.testTag(EditorTestTags.LAYERS)
        ) {
            Text(stringResource(R.string.layers))
        }
    }
}

private fun SaveState.labelRes(): Int = when (this) {
    SaveState.SAVED -> R.string.save_saved
    SaveState.UNSAVED -> R.string.save_unsaved
    SaveState.SAVING -> R.string.save_saving
    SaveState.FAILED -> R.string.save_failed
}
