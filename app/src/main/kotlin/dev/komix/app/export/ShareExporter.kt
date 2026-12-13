package dev.komix.app.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import java.io.File
import java.io.FileOutputStream

/** Prepares exported files in cache storage and builds share intents. */
object ShareExporter {
    const val PNG_MIME = "image/png"
    const val PDF_MIME = "application/pdf"
    const val VIDEO_MIME = "video/mp4"
    private const val SHARE_DIR = "share"
    private const val MAX_AGE_MS = 24L * 60L * 60L * 1000L

    fun preparePng(context: Context, page: ComicPage): File {
        val file = shareFile(context, "komix-page", "png")
        FileOutputStream(file).use { PageExporter.writePng(page, it) }
        return file
    }

    fun preparePdf(context: Context, page: ComicPage): File {
        val file = shareFile(context, "komix-page", "pdf")
        FileOutputStream(file).use { it.write(PageExporter.renderPdf(page)) }
        return file
    }

    suspend fun prepareVideo(
        context: Context,
        project: ComicProject,
        tour: CameraTour,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): File {
        val file = shareFile(context, "komix-tour", "mp4")
        FileOutputStream(file).use { output ->
            VideoExporter.encode(output.fd, project, tour, onProgress)
        }
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "Komix export", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun sharePng(context: Context, page: ComicPage): Intent = shareFile(context, preparePng(context, page), PNG_MIME)

    fun sharePdf(context: Context, page: ComicPage): Intent = shareFile(context, preparePdf(context, page), PDF_MIME)

    private fun shareFile(context: Context, prefix: String, extension: String): File {
        val directory = File(context.cacheDir, SHARE_DIR).apply { mkdirs() }
        cleanup(directory)
        return File(directory, "$prefix-${System.currentTimeMillis()}.$extension")
    }

    private fun cleanup(directory: File) {
        val cutoff = System.currentTimeMillis() - MAX_AGE_MS
        directory.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
    }
}
