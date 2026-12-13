package dev.komix.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64

/** Decodes and caches base64 PNG fill masks. */
internal object FillMaskCache {
    private const val MAX_ENTRIES = 8
    private val cache = LinkedHashMap<String, Bitmap>()

    fun bitmap(encoded: String): Bitmap? = cache[encoded] ?: decode(encoded)?.also { bitmap ->
        if (cache.size >= MAX_ENTRIES) {
            cache.remove(cache.keys.first())
        }
        cache[encoded] = bitmap
    }

    private fun decode(encoded: String): Bitmap? {
        val bytes = runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull() ?: return null
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
}
