package dev.komix.app.data

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dev.komix.app.db.KomixDatabase
import dev.komix.core.data.ProjectCodec
import dev.komix.core.model.ComicProject

/**
 * SQLDelight-backed source of truth for the working document. The payload is
 * the versioned project JSON; SQLite supplies transactional durability, WAL,
 * and atomic replacement without reimplementing the portable archive format.
 */
object SqlDelightProjectStore {
    const val DATABASE_NAME = "komix.db"
    private const val DOCUMENT_ID = "current"

    private val databases = mutableMapOf<String, DatabaseHandle>()

    @Suppress("ReturnCount") // Open failure, missing row, schema mismatch, and decode failure.
    fun load(context: Context, databaseName: String = DATABASE_NAME): ComicProject? {
        val database = runCatching { handle(context, databaseName).database }.getOrNull()
            ?: return null
        val document = runCatching {
            database.projectDocumentQueries
                .selectProject(DOCUMENT_ID)
                .executeAsOneOrNull()
        }.getOrNull() ?: return null
        if (document.schema_version.toInt() != ProjectCodec.SCHEMA_VERSION) return null
        return runCatching {
            ProjectCodec.decode(document.payload).normalized()
        }.getOrNull()
    }

    fun save(context: Context, project: ComicProject, databaseName: String = DATABASE_NAME) {
        val database = handle(context, databaseName).database
        val payload = ProjectCodec.encode(project)
        database.transaction {
            database.projectDocumentQueries.upsertProject(
                id = DOCUMENT_ID,
                schema_version = ProjectCodec.SCHEMA_VERSION.toLong(),
                payload = payload,
                updated_at = System.currentTimeMillis()
            )
        }
    }

    fun close(databaseName: String = DATABASE_NAME) {
        synchronized(databases) {
            databases.remove(databaseName)?.driver?.close()
        }
    }

    private fun handle(context: Context, name: String): DatabaseHandle = synchronized(databases) {
        databases.getOrPut(name) {
            val driver = AndroidSqliteDriver(
                schema = KomixDatabase.Schema,
                context = context.applicationContext,
                name = name
            )
            DatabaseHandle(KomixDatabase(driver), driver)
        }
    }

    private data class DatabaseHandle(val database: KomixDatabase, val driver: SqlDriver)
}
