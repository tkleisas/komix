package dev.komix.app.ui.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.editor.EditorTool
import dev.komix.app.export.PageExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(editor: EditorStateHolder) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val pngDoneMessage = stringResource(R.string.export_png_done)
    val pdfDoneMessage = stringResource(R.string.export_pdf_done)
    val exportFailedMessage = stringResource(R.string.export_failed)

    val pngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val message = runCatching {
                    withContext(Dispatchers.IO) {
                        PageExporter.writePng(context.contentResolver, uri, editor.page)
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
                        PageExporter.writePdf(context.contentResolver, uri, editor.page)
                    }
                }.fold(
                    onSuccess = { pdfDoneMessage },
                    onFailure = { exportFailedMessage }
                )
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.editor_title)) },
                actions = {
                    TextButton(
                        onClick = editor::undo,
                        enabled = editor.canUndo,
                        modifier = Modifier.testTag(EditorTestTags.UNDO)
                    ) {
                        Text(stringResource(R.string.undo))
                    }
                    TextButton(
                        onClick = editor::redo,
                        enabled = editor.canRedo,
                        modifier = Modifier.testTag(EditorTestTags.REDO)
                    ) {
                        Text(stringResource(R.string.redo))
                    }
                    TextButton(
                        onClick = editor::toggleGuides,
                        modifier = Modifier.testTag(EditorTestTags.GUIDES)
                    ) {
                        Text(
                            stringResource(
                                if (editor.showGuides) R.string.hide_guides else R.string.show_guides
                            )
                        )
                    }
                    ExportMenu(
                        onExportPng = { pngLauncher.launch("komix-page.png") },
                        onExportPdf = { pdfLauncher.launch("komix-page.pdf") }
                    )
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                Column {
                    ToolSelector(editor = editor)
                    PanelSelector(editor = editor)
                }
            }
        }
    ) { innerPadding ->
        PageEditor(
            editor = editor,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
private fun ExportMenu(onExportPng: () -> Unit, onExportPdf: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(R.string.export))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_png)) },
                onClick = {
                    expanded = false
                    onExportPng()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_pdf)) },
                onClick = {
                    expanded = false
                    onExportPdf()
                }
            )
        }
    }
}

@Composable
private fun ToolSelector(editor: EditorStateHolder) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
    }
}

@Composable
private fun PanelSelector(editor: EditorStateHolder) {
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
    }
}
