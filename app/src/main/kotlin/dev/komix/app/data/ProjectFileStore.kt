package dev.komix.app.data

import android.content.Context
import dev.komix.core.data.ProjectCodec
import dev.komix.core.model.ComicProject
import java.io.File
import java.io.FileOutputStream

/** Atomic local file store with stale-temporary crash recovery. */
object ProjectFileStore {
    const val FILE_NAME = "komix-project.json"

    @Suppress("ReturnCount") // Explicit branches for clean, recoverable, and missing saves.
    fun load(context: Context, fileName: String = FILE_NAME): ComicProject? {
        val destination = File(context.filesDir, fileName)
        val temporary = File(context.filesDir, "$fileName.tmp")
        if (destination.exists()) {
            val project = runCatching {
                ProjectCodec.decode(destination.readText()).normalized()
            }.getOrNull()
            if (project != null) {
                temporary.delete()
                return project
            }
        }

        val recovered = temporary
            .takeIf { it.exists() }
            ?.let { temp ->
                runCatching { ProjectCodec.decode(temp.readText()).normalized() }.getOrNull()
            }
        if (recovered != null) {
            if (destination.exists()) preserveCorrupt(context, fileName)
            if (!temporary.renameTo(destination)) {
                destination.writeBytes(temporary.readBytes())
                temporary.delete()
            }
            return recovered
        }

        if (destination.exists()) preserveCorrupt(context, fileName)
        return null
    }

    fun save(context: Context, project: ComicProject, fileName: String = FILE_NAME) {
        val destination = File(context.filesDir, fileName)
        val temporary = File(context.filesDir, "$fileName.tmp")
        val bytes = ProjectCodec.encode(project).toByteArray()
        FileOutputStream(temporary).use { output ->
            output.write(bytes)
            output.flush()
            output.fd.sync()
        }
        if (!temporary.renameTo(destination)) {
            destination.writeBytes(bytes)
            temporary.delete()
        }
    }

    private fun preserveCorrupt(context: Context, fileName: String) {
        val file = File(context.filesDir, fileName)
        val corrupt = File(context.filesDir, "$fileName.corrupt-${System.currentTimeMillis()}")
        runCatching { file.copyTo(corrupt, overwrite = true) }
    }
}
