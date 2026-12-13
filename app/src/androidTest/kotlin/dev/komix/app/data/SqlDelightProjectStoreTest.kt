package dev.komix.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SqlDelightProjectStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "komix-test-${System.nanoTime()}.db"

    @After
    fun cleanUp() {
        SqlDelightProjectStore.close(databaseName)
        context.deleteDatabase(databaseName)
    }

    @Test
    fun projectRoundTripsAndOverwrites() {
        val project = SampleDocument.createProject()

        SqlDelightProjectStore.save(context, project, databaseName)

        assertEquals(project, SqlDelightProjectStore.load(context, databaseName))
        val renamed = project.copy(title = "Renamed project")
        SqlDelightProjectStore.save(context, renamed, databaseName)
        assertEquals(renamed, SqlDelightProjectStore.load(context, databaseName))
    }

    @Test
    fun projectSurvivesDatabaseReopen() {
        val project = SampleDocument.createProject()
        SqlDelightProjectStore.save(context, project, databaseName)
        SqlDelightProjectStore.close(databaseName)

        assertEquals(project, SqlDelightProjectStore.load(context, databaseName))
    }

    @Test
    fun missingDocumentReturnsNull() {
        assertEquals(null, SqlDelightProjectStore.load(context, databaseName))
    }
}
