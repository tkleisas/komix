package dev.komix.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectFileStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val fileName = "test-project-${System.nanoTime()}.json"

    @After
    fun cleanUp() {
        context.filesDir.listFiles()
            ?.filter { it.name.startsWith(fileName) || it.name.startsWith("$fileName.corrupt-") }
            ?.forEach { it.delete() }
    }

    @Test
    fun projectSurvivesSaveAndLoad() {
        val project = SampleDocument.createProject()

        ProjectFileStore.save(context, project, fileName)
        val loaded = ProjectFileStore.load(context, fileName)

        assertEquals(project, loaded)
    }

    @Test
    fun corruptFileIsBackedUpAndReportedAsMissing() {
        val file = File(context.filesDir, fileName)
        file.writeText("{ broken")

        assertNull(ProjectFileStore.load(context, fileName))
        val backups = context.filesDir.listFiles()
            .orEmpty()
            .filter { it.name.startsWith("$fileName.corrupt-") }
        assertEquals(1, backups.size)
    }

    @Test
    fun interruptedSaveIsRecoveredFromTheTemporaryFile() {
        val project = SampleDocument.createProject()
        ProjectFileStore.save(context, project, fileName)
        val destination = File(context.filesDir, fileName)
        val temporary = File(context.filesDir, "$fileName.tmp")
        assertTrue(destination.renameTo(temporary))

        val loaded = ProjectFileStore.load(context, fileName)

        assertEquals(project, loaded)
        assertTrue(destination.exists())
        assertFalse(temporary.exists())
    }

    @Test
    fun corruptMainFileFallsBackToTheTemporaryFile() {
        val project = SampleDocument.createProject()
        ProjectFileStore.save(context, project, fileName)
        val destination = File(context.filesDir, fileName)
        val temporary = File(context.filesDir, "$fileName.tmp")
        assertTrue(destination.renameTo(temporary))
        destination.writeText("{ broken")

        val loaded = ProjectFileStore.load(context, fileName)

        assertEquals(project, loaded)
        val backups = context.filesDir.listFiles()
            .orEmpty()
            .filter { it.name.startsWith("$fileName.corrupt-") }
        assertEquals(1, backups.size)
    }

    @Test
    fun invalidTemporaryFileIsIgnored() {
        File(context.filesDir, "$fileName.tmp").writeText("{ broken")

        assertNull(ProjectFileStore.load(context, fileName))
    }
}
