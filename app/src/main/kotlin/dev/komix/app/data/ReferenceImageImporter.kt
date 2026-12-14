package dev.komix.app.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import dev.komix.render.ReferenceImagePainter
import java.io.ByteArrayOutputStream
import java.util.Base64

/** A validated source image and its downsampled editor preview. */
data class ImportedReference(val encodedImage: String, val mimeType: String, val preview: Bitmap)

object ReferenceImageImporter {
    private const val MAX_IMAGE_BYTES = 8 * 1024 * 1024
    private const val BUFFER_SIZE = 16 * 1024

    fun read(resolver: ContentResolver, uri: Uri): ImportedReference {
        val mimeType = resolver.getType(uri).orEmpty()
        require(mimeType.startsWith("image/")) { "The selected file is not an image" }
        val bytes = readBytes(resolver, uri)
        val encoded = Base64.getEncoder().encodeToString(bytes)
        return ImportedReference(encoded, mimeType, ReferenceImagePainter.decode(encoded))
    }

    private fun readBytes(resolver: ContentResolver, uri: Uri): ByteArray = requireNotNull(
        resolver.openInputStream(uri)
    ) {
        "Could not open the reference image"
    }.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        var count = input.read(buffer)
        while (count >= 0) {
            require(output.size() + count <= MAX_IMAGE_BYTES) { "Reference images are limited to 8 MiB" }
            output.write(buffer, 0, count)
            count = input.read(buffer)
        }
        output.toByteArray()
    }
}
