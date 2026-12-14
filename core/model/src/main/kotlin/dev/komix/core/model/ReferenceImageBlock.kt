package dev.komix.core.model

/** A raster reference image kept on a non-exporting guide layer. */
data class ReferenceImageBlock(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = false,
    val encodedImage: String,
    val mimeType: String,
    val opacity: Float = DEFAULT_OPACITY,
    val rotationDegrees: Float = 0f,
    val flipX: Boolean = false,
    val flipY: Boolean = false
) : SceneItem {
    init {
        require(z >= 0) { "Reference image z-index must not be negative" }
        require(encodedImage.isNotBlank()) { "Reference image data must not be blank" }
        require(mimeType.startsWith("image/")) { "Reference image MIME type must be an image" }
        require(opacity.isFinite() && opacity in 0f..1f) { "Reference image opacity must be between 0 and 1" }
        require(rotationDegrees.isFinite()) { "Reference image rotation must be finite" }
    }

    companion object {
        const val DEFAULT_OPACITY = 0.35f
    }
}
