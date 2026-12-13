package dev.komix.core.model

enum class PaperTexture {
    NONE,
    GRAIN,
    FIBER,
    CANVAS
}

sealed interface PageBackground {
    data class Paper(
        val colorArgb: Int = 0xFFFFFFFF.toInt(),
        val texture: PaperTexture = PaperTexture.NONE,
        val grainStrength: Float = 0f
    ) : PageBackground {
        init {
            require(grainStrength.isFinite() && grainStrength in 0f..MAX_GRAIN) {
                "Paper grain strength must be between 0 and $MAX_GRAIN"
            }
        }

        companion object {
            const val MAX_GRAIN: Float = 0.5f
        }
    }

    data object Transparent : PageBackground
}

data class ComicPage(
    val id: PageId,
    val projectId: ProjectId,
    val position: Int,
    val spec: PageSpec,
    val background: PageBackground = PageBackground.Paper(),
    val panels: List<Panel> = emptyList(),
    val pageLayers: List<SceneLayer> = emptyList(),
    val notes: String = ""
) {
    init {
        require(position >= 0) { "Page position must not be negative" }
        require(panels.map { it.id }.toSet().size == panels.size) {
            "Panel ids must be unique within a page"
        }
        require(panels.map { it.z }.toSet().size == panels.size) {
            "Panel z-indices must be unique within a page"
        }
        require(panels.map { it.readingOrder }.toSet().size == panels.size) {
            "Panel reading order must be unique within a page"
        }
        require(pageLayers.map { it.id }.toSet().size == pageLayers.size) {
            "Page layer ids must be unique within a page"
        }
        require(pageLayers.map { it.z }.toSet().size == pageLayers.size) {
            "Page layer z-indices must be unique within a page"
        }
    }

    fun panel(panelId: PanelId): Panel? = panels.firstOrNull { it.id == panelId }

    fun pageLayer(layerId: LayerId): SceneLayer? = pageLayers.firstOrNull { it.id == layerId }

    fun pageLayerOfKind(kind: LayerKind): SceneLayer? = pageLayers.firstOrNull { it.kind == kind }

    fun withPageLayer(layerId: LayerId, transform: (SceneLayer) -> SceneLayer): ComicPage {
        val index = pageLayers.indexOfFirst { it.id == layerId }
        require(index >= 0) { "Unknown page layer $layerId on page $id" }
        val updated = pageLayers.toMutableList()
        updated[index] = transform(updated[index])
        return copy(pageLayers = updated)
    }

    fun withPageLayerItems(layerId: LayerId, items: List<SceneItem>): ComicPage =
        withPageLayer(layerId) { it.copy(items = items) }

    fun mapPanel(panelId: PanelId, transform: (Panel) -> Panel): ComicPage {
        val index = panels.indexOfFirst { it.id == panelId }
        require(index >= 0) { "Unknown panel $panelId on page $id" }
        val updated = panels.toMutableList()
        updated[index] = transform(updated[index])
        return copy(panels = updated)
    }
}
