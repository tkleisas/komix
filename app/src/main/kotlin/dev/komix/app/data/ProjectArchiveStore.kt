package dev.komix.app.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import dev.komix.app.BuildConfig
import dev.komix.core.data.ProjectArchive
import dev.komix.core.model.ComicProject
import java.io.File
import java.io.FileOutputStream

/** `.komix` export/import plus periodic local rotating backups. */
object ProjectArchiveStore {
    private const val BACKUP_DIR = "backups"
    private const val MAX_BACKUPS = 5
    private const val BACKUP_INTERVAL_MS = 2 * 60 * 1000L

    fun encode(project: ComicProject): ByteArray = ProjectArchive.encode(project, appVersion = BuildConfig.VERSION_NAME)

    fun write(resolver: ContentResolver, uri: Uri, project: ComicProject) {
        val output = requireNotNull(resolver.openOutputStream(uri)) {
            "Could not open the archive destination"
        }
        output.use { it.write(encode(project)) }
    }

    fun read(resolver: ContentResolver, uri: Uri): ComicProject {
        val bytes = requireNotNull(resolver.openInputStream(uri)) {
            "Could not open the archive"
        }.use { it.readBytes() }
        return ProjectArchive.decode(bytes)
    }

    fun backupIfDue(context: Context, project: ComicProject, now: Long = System.currentTimeMillis()): File? {
        val directory = File(context.filesDir, BACKUP_DIR).apply { mkdirs() }
        val latest = directory.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".komix") }
            ?.maxByOrNull { it.lastModified() }
        if (latest != null && now - latest.lastModified() < BACKUP_INTERVAL_MS) {
            return null
        }
        val target = File(directory, "komix-$now.komix")
        val temporary = File(directory, "${target.name}.tmp")
        FileOutputStream(temporary).use { output ->
            output.write(encode(project))
            output.flush()
            output.fd.sync()
        }
        check(temporary.renameTo(target)) { "Could not commit backup" }
        prune(directory)
        return target
    }

    fun latest(context: Context): ComicProject? {
        val latest = backupFiles(context).firstOrNull() ?: return null
        return runCatching { ProjectArchive.decode(latest.readBytes()) }.getOrNull()
    }

    fun backupFiles(context: Context): List<File> = File(context.filesDir, BACKUP_DIR)
        .listFiles()
        .orEmpty()
        .filter { it.isFile && it.name.endsWith(".komix") }
        .sortedByDescending { it.lastModified() }

    private fun prune(directory: File) {
        directory.listFiles()
            .orEmpty()
            .filter { it.isFile && it.name.endsWith(".komix") }
            .sortedByDescending { it.lastModified() }
            .drop(MAX_BACKUPS)
            .forEach { it.delete() }
    }
}
