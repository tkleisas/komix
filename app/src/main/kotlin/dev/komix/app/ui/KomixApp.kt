package dev.komix.app.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.komix.app.R
import dev.komix.app.data.ProjectArchiveStore
import dev.komix.app.data.ProjectFileStore
import dev.komix.app.data.SafBackupStore
import dev.komix.app.data.SampleDocument
import dev.komix.app.data.SqlDelightProjectStore
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.settings.AppSettings
import dev.komix.app.settings.SettingsRepository
import dev.komix.app.ui.editor.EditorScreen
import dev.komix.app.ui.settings.SettingsDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val AUTOSAVE_DEBOUNCE_MS = 500L

@Composable
fun KomixApp(settingsRepository: SettingsRepository) {
    val context = LocalContext.current
    val settings by settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings()
    )
    val scope = rememberCoroutineScope()
    var showSettings by remember { mutableStateOf(false) }

    val initialProject = remember {
        SqlDelightProjectStore.load(context)
            ?: ProjectFileStore.load(context)?.also { legacy ->
                runCatching { SqlDelightProjectStore.save(context, legacy) }
            }
            ?: SampleDocument.createProject()
    }
    val editor = remember { EditorStateHolder(initialProject) }
    val archiveExportedMessage = stringResource(R.string.archive_exported)
    val archiveImportedMessage = stringResource(R.string.archive_imported)
    val archiveFailedMessage = stringResource(R.string.archive_failed)
    val backupRestoredMessage = stringResource(R.string.backup_restored)
    val backupFailedMessage = stringResource(R.string.backup_failed)
    val backupFolderSavedMessage = stringResource(R.string.backup_folder_saved)
    val backupFolderFailedMessage = stringResource(R.string.backup_folder_failed)

    val exportArchive = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val success = runCatching {
                    withContext(Dispatchers.IO) {
                        ProjectArchiveStore.write(context.contentResolver, uri, editor.project)
                    }
                }.isSuccess
                Toast.makeText(
                    context,
                    if (success) archiveExportedMessage else archiveFailedMessage,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val exportBookArchive = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val success = runCatching {
                    withContext(Dispatchers.IO) {
                        ProjectArchiveStore.write(context.contentResolver, uri, editor.projectForActiveBook())
                    }
                }.isSuccess
                Toast.makeText(
                    context,
                    if (success) archiveExportedMessage else archiveFailedMessage,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importArchive = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val restored = withContext(Dispatchers.IO) {
                    runCatching {
                        ProjectArchiveStore.read(context.contentResolver, uri)
                    }.getOrNull()
                }
                if (restored != null) {
                    editor.restoreProject(restored)
                    withContext(Dispatchers.IO) {
                        SqlDelightProjectStore.save(context, restored)
                        ProjectFileStore.save(context, restored)
                    }
                    Toast.makeText(
                        context,
                        archiveImportedMessage,
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        archiveFailedMessage,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val chooseBackupFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            scope.launch {
                settingsRepository.setBackupTreeUri(uri.toString())
                val success = withContext(Dispatchers.IO) {
                    runCatching {
                        SafBackupStore.write(context.contentResolver, uri, editor.project)
                    }.isSuccess
                }
                Toast.makeText(
                    context,
                    if (success) backupFolderSavedMessage else backupFolderFailedMessage,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(editor.project, settings.backupTreeUri) {
        delay(AUTOSAVE_DEBOUNCE_MS)
        val revision = editor.project
        editor.markSaving()
        val success = withContext(Dispatchers.IO) {
            runCatching {
                SqlDelightProjectStore.save(context, revision)
                ProjectFileStore.save(context, revision)
                ProjectArchiveStore.backupIfDue(context, revision)
                settings.backupTreeUri?.let { raw ->
                    SafBackupStore.backupIfDue(
                        context.contentResolver,
                        Uri.parse(raw),
                        revision
                    )
                }
            }.isSuccess
        }
        if (editor.project === revision) {
            if (success) editor.markSaved() else editor.markSaveFailed()
        }
    }

    EditorScreen(
        editor = editor,
        settings = settings,
        onPalettePlacement = { x, y ->
            scope.launch { settingsRepository.setPalettePlacement(x, y) }
        },
        onPaletteCollapsed = { collapsed ->
            scope.launch { settingsRepository.setPaletteCollapsed(collapsed) }
        },
        onPaletteVerticalChange = { vertical ->
            scope.launch { settingsRepository.setPaletteVertical(vertical) }
        },
        onOpenSettings = { showSettings = true }
    )

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            pageBackground = editor.page.background,
            onOrientationChange = { lock ->
                scope.launch { settingsRepository.setOrientationLock(lock) }
            },
            onPaperChange = editor::setPagePaper,
            onExportArchive = { exportArchive.launch("komix-project.komix") },
            onExportBookArchive = { exportBookArchive.launch("${editor.activeBook.title}.komix") },
            onImportArchive = {
                importArchive.launch(arrayOf("application/zip", "application/octet-stream"))
            },
            onRestoreLatestBackup = {
                scope.launch {
                    val restored = withContext(Dispatchers.IO) {
                        val safProject = settings.backupTreeUri?.let { raw ->
                            runCatching {
                                SafBackupStore.latest(context.contentResolver, Uri.parse(raw))
                            }.getOrNull()
                        }
                        safProject ?: ProjectArchiveStore.latest(context)
                    }
                    if (restored != null) {
                        editor.restoreProject(restored)
                        withContext(Dispatchers.IO) {
                            SqlDelightProjectStore.save(context, restored)
                            ProjectFileStore.save(context, restored)
                        }
                        Toast.makeText(
                            context,
                            backupRestoredMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            backupFailedMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            backupFolderSelected = settings.backupTreeUri != null,
            onChooseBackupFolder = {
                chooseBackupFolder.launch(
                    settings.backupTreeUri?.let(Uri::parse)
                )
            },
            onClearBackupFolder = {
                settings.backupTreeUri?.let { raw ->
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(
                            Uri.parse(raw),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                    }
                }
                scope.launch { settingsRepository.setBackupTreeUri(null) }
            },
            onDismiss = { showSettings = false }
        )
    }
}
