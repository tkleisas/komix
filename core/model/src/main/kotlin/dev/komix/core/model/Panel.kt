package dev.komix.core.model

enum class BorderStyle {
    NONE,
    LINE,
    DOUBLE
}

data class PanelBorder(
    val style: BorderStyle = BorderStyle.LINE,
    val widthPt: Float = 2.5f,
    val colorArgb: Int = 0xFF111111.toInt(),
    val insetPt: Float = 0f
) {
    init {
        require(widthPt.isFinite() && widthPt > 0f) { "Border width must be positive" }
        require(insetPt.isFinite() && insetPt >= 0f) { "Border inset must not be negative" }
    }
}

sealed interface SceneBackground {
    data object White : SceneBackground
    data class Solid(val colorArgb: Int) : SceneBackground
    data object Transparent : SceneBackground
}

/** Per-panel camera: scene points are mapped into the panel frame. */
data class SceneView(val originXpt: Float = 0f, val originYpt: Float = 0f, val scale: Float = 1f) {
    init {
        require(originXpt.isFinite() && originYpt.isFinite()) {
            "Scene view origin must be finite"
        }
        require(scale.isFinite() && scale > 0f) { "Scene view scale must be positive" }
    }
}

data class PanelScene(
    val background: SceneBackground = SceneBackground.White,
    val view: SceneView = SceneView(),
    val layers: List<SceneLayer> = emptyList()
) {
    init {
        require(layers.map { it.id }.toSet().size == layers.size) {
            "Scene layer ids must be unique"
        }
        require(layers.map { it.z }.toSet().size == layers.size) {
            "Scene layer z-indices must be unique"
        }
    }

    fun layer(layerId: LayerId): SceneLayer? = layers.firstOrNull { it.id == layerId }

    fun layerOfKind(kind: LayerKind): SceneLayer? = layers.firstOrNull { it.kind == kind }
}

data class Panel(
    val id: PanelId,
    val frame: RectPt,
    val z: Int,
    val readingOrder: Int,
    val border: PanelBorder = PanelBorder(),
    val scene: PanelScene = PanelScene(),
    val locked: Boolean = false
) {
    init {
        require(z >= 0) { "Panel z-index must not be negative, was $z" }
        require(readingOrder >= 0) { "Panel reading order must not be negative" }
    }

    fun sceneToPage(scenePoint: Point): Point = Point(
        x = frame.x + (scenePoint.x - scene.view.originXpt) * scene.view.scale,
        y = frame.y + (scenePoint.y - scene.view.originYpt) * scene.view.scale
    )

    fun pageToScene(pagePoint: Point): Point = Point(
        x = scene.view.originXpt + (pagePoint.x - frame.x) / scene.view.scale,
        y = scene.view.originYpt + (pagePoint.y - frame.y) / scene.view.scale
    )

    /** The scene-space rectangle currently visible through this panel frame. */
    fun visibleSceneBounds(): RectPt = RectPt(
        x = scene.view.originXpt,
        y = scene.view.originYpt,
        width = frame.width / scene.view.scale,
        height = frame.height / scene.view.scale
    )

    fun withLayerItems(layerId: LayerId, items: List<SceneItem>): Panel {
        val index = scene.layers.indexOfFirst { it.id == layerId }
        require(index >= 0) { "Unknown layer $layerId in panel $id" }
        val updated = scene.layers.toMutableList()
        updated[index] = updated[index].copy(items = items)
        return copy(scene = scene.copy(layers = updated))
    }

    fun withLayer(layerId: LayerId, transform: (SceneLayer) -> SceneLayer): Panel {
        val index = scene.layers.indexOfFirst { it.id == layerId }
        require(index >= 0) { "Unknown layer $layerId in panel $id" }
        val updated = scene.layers.toMutableList()
        updated[index] = transform(updated[index])
        return copy(scene = scene.copy(layers = updated))
    }
}
