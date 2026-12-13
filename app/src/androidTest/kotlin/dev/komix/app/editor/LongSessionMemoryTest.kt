package dev.komix.app.editor

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.komix.app.data.ProjectFileStore
import dev.komix.app.data.SampleDocument
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.LayerKind
import java.io.File
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LongSessionMemoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fileName = "memory-session-${System.nanoTime()}.json"

    @After
    fun cleanUp() {
        File(context.filesDir, fileName).delete()
        context.filesDir.listFiles()
            ?.filter { it.name.startsWith(fileName) }
            ?.forEach { it.delete() }
    }

    @Test
    fun repeatedEditsAndSaveLoadCyclesStayBounded() {
        val editor = EditorStateHolder(SampleDocument.create())
        val runtime = Runtime.getRuntime()
        System.gc()
        val before = runtime.totalMemory() - runtime.freeMemory()

        repeat(300) { index ->
            editor.panels.addBubble(BubbleKind.SPEECH, "Line $index")
        }
        repeat(300) { editor.undo() }
        repeat(300) { editor.redo() }

        repeat(6) {
            ProjectFileStore.save(context, editor.project, fileName)
            ProjectFileStore.load(context, fileName)
        }

        System.gc()
        val after = runtime.totalMemory() - runtime.freeMemory()
        val growthMb = (after - before) / (1024.0 * 1024.0)
        assertTrue("Long-session heap growth was ${growthMb}MB", growthMb < 256.0)
        val bubbles = requireNotNull(editor.activePanel)
            .scene
            .layerOfKind(LayerKind.LETTERING)
            ?.items
            ?.filterIsInstance<BubbleBlock>()
            .orEmpty()
        assertTrue(bubbles.isNotEmpty())
    }
}
