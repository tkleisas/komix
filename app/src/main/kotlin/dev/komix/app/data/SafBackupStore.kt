package dev.komix.app.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import dev.komix.core.data.ProjectArchive
import dev.komix.core.model.ComicProject

/**
 * Rotating backups written into a user-selected Storage Access Framework tree.
 * The app keeps persistable read/write permission for the tree.
 */
object SafBackupStore {
    private const val BACKUP_INTERVAL_MS = 2 * 60 * 1000L
    private const val MIME_TYPE = "application/zip"

    @Suppress("ReturnCount") // Due/not-due/write branches are explicit.
    fun backupIfDue(
        resolver: ContentResolver,
        treeUri: Uri,
        project: ComicProject,
        now: Long = System.currentTimeMillis()
    ): BackupEntry? {
        val latest = BackupRotation.newest(list(resolver, treeUri)) ?: return write(
            resolver,
            treeUri,
            project,
            now
        )
        if (now - latest.lastModified < BACKUP_INTERVAL_MS) return null
        return write(resolver, treeUri, project, now)
    }

    fun write(
        resolver: ContentResolver,
        treeUri: Uri,
        project: ComicProject,
        now: Long = System.currentTimeMillis()
    ): BackupEntry {
        val root = documentUri(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
        val name = "komix-$now.komix.zip"
        val created = requireNotNull(
            DocumentsContract.createDocument(resolver, root, MIME_TYPE, name)
        ) { "Could not create a backup document" }
        val output = requireNotNull(resolver.openOutputStream(created)) {
            "Could not open the backup document"
        }
        output.use {
            it.write(ProjectArchiveStore.encode(project))
            it.flush()
        }
        val documentId = DocumentsContract.getDocumentId(created)
        prune(resolver, treeUri)
        return BackupEntry(name, now, documentId)
    }

    fun latest(resolver: ContentResolver, treeUri: Uri): ComicProject? {
        val entries = list(resolver, treeUri)
            .filter { BackupRotation.isBackupName(it.name) }
            .sortedByDescending { it.lastModified }
        for (entry in entries) {
            val uri = documentUri(treeUri, entry.documentId)
            val project = runCatching {
                val bytes = requireNotNull(resolver.openInputStream(uri)) {
                    "Could not open ${entry.name}"
                }.use { it.readBytes() }
                ProjectArchive.decode(bytes)
            }.getOrNull()
            if (project != null) return project
        }
        return null
    }

    @Suppress(
        "CyclomaticComplexMethod",
        "NestedBlockDepth",
        "LoopWithTooManyJumpStatements"
    ) // Cursor rows are validated field by field.
    fun list(resolver: ContentResolver, treeUri: Uri): List<BackupEntry> {
        val treeId = DocumentsContract.getTreeDocumentId(treeUri)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val entries = mutableListOf<BackupEntry>()
        resolver.query(children, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(1) ?: continue
                if (!BackupRotation.isBackupName(name)) continue
                val documentId = cursor.getString(0) ?: continue
                val modified = cursor.getLong(2).takeIf { it > 0L }
                    ?: timestampOf(name)
                entries += BackupEntry(name, modified, documentId)
            }
        }
        return entries
    }

    private fun prune(resolver: ContentResolver, treeUri: Uri) {
        BackupRotation.stale(list(resolver, treeUri)).forEach { entry ->
            runCatching {
                DocumentsContract.deleteDocument(resolver, documentUri(treeUri, entry.documentId))
            }
        }
    }

    private fun documentUri(treeUri: Uri, documentId: String): Uri =
        DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)

    private fun timestampOf(name: String): Long = name
        .removePrefix("komix-")
        .removeSuffix(".komix.zip")
        .removeSuffix(".komix")
        .toLongOrNull()
        ?: 0L
}
