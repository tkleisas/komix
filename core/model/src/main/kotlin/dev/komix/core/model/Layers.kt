package dev.komix.core.model

/** The smallest editable object inside a panel scene. */
sealed interface SceneItem {
    val id: ItemId
    val z: Int
    val bounds: RectPt
    val locked: Boolean
}

enum class LayerKind {
    GUIDES,
    SKETCH,
    COLOUR,
    TONE,
    INK,
    LETTERING
}

enum class LayerBlendMode {
    NORMAL,
    MULTIPLY,
    SCREEN
}

data class SceneLayer(
    val id: LayerId,
    val name: String,
    val kind: LayerKind,
    val z: Int,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Float = 1f,
    val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    val exportable: Boolean = true,
    val items: List<SceneItem> = emptyList()
) {
    init {
        require(name.isNotBlank()) { "Layer name must not be blank" }
        require(z >= 0) { "Layer z-index must not be negative, was $z" }
        require(opacity.isFinite() && opacity in 0f..1f) {
            "Layer opacity must be between 0 and 1, was $opacity"
        }
        require(items.map { it.id }.toSet().size == items.size) {
            "Layer item ids must be unique"
        }
        require(items.map { it.z }.toSet().size == items.size) {
            "Layer item z-indices must be unique"
        }
    }

    fun item(itemId: ItemId): SceneItem? = items.firstOrNull { it.id == itemId }
}
