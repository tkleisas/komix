package dev.komix.app.data

import android.content.Context
import dev.komix.core.data.ProjectCodec
import dev.komix.core.model.ComicProject
import java.io.File
import java.io.FileOutputStream

/** Atomic local file store for the walking-skeleton project. */
object ProjectFileStore {
    const val FILE_NAME = "komix-project.json"

    fun load(context: Context, fileName: String = FILE_NAME): ComicProject? {
        val file = File(context.filesDir, fileName)
        if (!file.exists()) return null
        return runCatching { ProjectCodec.decode(file.readText()).normalized() }.getOrElse {
            val corrupt = File(context.filesDir, "$fileName.corrupt-${System.currentTimeMillis()}")
            runCatching { file.copyTo(corrupt, overwrite = true) }
            null
        }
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
}
