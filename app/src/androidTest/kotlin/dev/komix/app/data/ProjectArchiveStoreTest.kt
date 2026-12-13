package dev.komix.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectArchiveStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val backupDir = File(context.filesDir, "backups")

    @Before
    fun cleanBefore() {
        backupDir.deleteRecursively()
    }

    @After
    fun cleanAfter() {
        backupDir.deleteRecursively()
    }

    @Test
    fun backupsAreRotatedAndReadable() {
        val project = SampleDocument.createProject()
        val now = System.currentTimeMillis() + 10_000L

        val first = requireNotNull(ProjectArchiveStore.backupIfDue(context, project, now))
        first.setLastModified(now)
        assertNull(ProjectArchiveStore.backupIfDue(context, project, now + 60_000L))
        assertNotNull(ProjectArchiveStore.backupIfDue(context, project, now + 180_000L))

        assertEquals(2, ProjectArchiveStore.backupFiles(context).size)
        assertEquals(project, ProjectArchiveStore.latest(context))
    }

    @Test
    fun backupCountIsBounded() {
        val project = SampleDocument.createProject()
        val start = System.currentTimeMillis() + 10_000L

        repeat(7) { index ->
            ProjectArchiveStore.backupIfDue(
                context = context,
                project = project,
                now = start + index * 180_000L
            )
        }

        assertEquals(5, ProjectArchiveStore.backupFiles(context).size)
        assertTrue(ProjectArchiveStore.latest(context) != null)
    }
}
