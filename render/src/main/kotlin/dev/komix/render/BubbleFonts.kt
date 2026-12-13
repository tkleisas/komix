package dev.komix.render

import android.graphics.Typeface

/** Registered bundled fonts, keyed by the project's stable font id. */
object BubbleFonts {
    private val fonts = mutableMapOf<String, Typeface>()

    fun register(fontId: String, typeface: Typeface) {
        if (fontId.isNotBlank()) fonts[fontId] = typeface
    }

    fun typeface(fontId: String): Typeface? = fonts[fontId]

    fun clear() {
        fonts.clear()
    }
}
