package dev.komix.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.komix.app.data.ProjectFileStore
import dev.komix.app.data.SampleDocument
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
        ProjectFileStore.load(context) ?: SampleDocument.createProject()
    }
    val editor = remember { EditorStateHolder(initialProject) }

    LaunchedEffect(editor.project) {
        delay(AUTOSAVE_DEBOUNCE_MS)
        withContext(Dispatchers.IO) {
            runCatching { ProjectFileStore.save(context, editor.project) }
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
        onOpenSettings = { showSettings = true }
    )

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onOrientationChange = { lock ->
                scope.launch { settingsRepository.setOrientationLock(lock) }
            },
            onDismiss = { showSettings = false }
        )
    }
}
