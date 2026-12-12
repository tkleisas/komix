package dev.komix.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.komix.app.data.ProjectFileStore
import dev.komix.app.data.SampleDocument
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.ui.editor.EditorScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val AUTOSAVE_DEBOUNCE_MS = 500L

@Composable
fun KomixApp() {
    val context = LocalContext.current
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

    EditorScreen(editor = editor)
}
