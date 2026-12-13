package dev.komix.core.model

enum class BubbleKind {
    SPEECH,
    THOUGHT,
    WHISPER,
    BURST,
    CAPTION
}

enum class BubbleTailStyle {
    NONE,
    TRIANGLE,
    CURVED,
    CLOUD_CHAIN
}

data class BubbleTail(
    val anchor: Point,
    val baseWidthPt: Float = 18f,
    val curve: Float = 0f,
    val style: BubbleTailStyle = BubbleTailStyle.TRIANGLE
) {
    init {
        require(baseWidthPt > 0f) { "Bubble tail base width must be positive" }
        require(curve.isFinite()) { "Bubble tail curve must be finite" }
    }
}

data class BubbleStyle(
    val fillArgb: Int = 0xFFFFFFFF.toInt(),
    val outlineArgb: Int = 0xFF111111.toInt(),
    val outlineWidthPt: Float = 2f,
    val textColorArgb: Int = 0xFF111111.toInt(),
    val dashedOutline: Boolean = false,
    val fontId: String = DEFAULT_FONT_ID
) {
    init {
        require(outlineWidthPt > 0f) { "Bubble outline width must be positive" }
        require(fontId.isNotBlank()) { "Bubble font id must not be blank" }
    }

    companion object {
        const val DEFAULT_FONT_ID: String = "comic-neue"
    }
}

data class TextRun(val text: String, val bold: Boolean = false, val italic: Boolean = false, val colorArgb: Int? = null)

/** A panel-scoped speech bubble, caption, or sound-effect balloon. */
data class BubbleBlock(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = false,
    val kind: BubbleKind = BubbleKind.SPEECH,
    val text: String = "",
    val textSizePt: Float = 18f,
    val style: BubbleStyle = BubbleStyle(),
    val tail: BubbleTail? = null,
    val runs: List<TextRun> = emptyList()
) : SceneItem {
    init {
        require(z >= 0) { "Bubble z-index must not be negative, was $z" }
        require(textSizePt > 0f) { "Bubble text size must be positive" }
    }
}
