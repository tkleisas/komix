package dev.komix.core.model

/** A page-scoped, invertible document mutation. */
sealed interface PageEdit {
    val pageId: PageId
    fun apply(page: ComicPage): ComicPage
    fun inverse(): PageEdit
}

data class AddSceneItem(override val pageId: PageId, val panelId: PanelId, val layerId: LayerId, val item: SceneItem) :
    PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        val panel = requireNotNull(page.panel(panelId)) { "Unknown panel $panelId" }
        require(!panel.locked) { "Panel $panelId is locked" }
        val layer = requireNotNull(panel.scene.layer(layerId)) {
            "Unknown layer $layerId in panel $panelId"
        }
        require(!layer.locked) { "Layer $layerId is locked" }
        require(layer.item(item.id) == null) { "Item ${item.id} already exists" }
        require(layer.items.none { it.z == item.z }) {
            "Item z-index ${item.z} already exists in layer $layerId"
        }
        return page.mapPanel(panelId) { it.withLayerItems(layerId, layer.items + item) }
    }

    override fun inverse(): PageEdit = RemoveSceneItem(pageId, panelId, layerId, item)
}

data class AddPanel(override val pageId: PageId, val panel: Panel) : PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        require(page.panel(panel.id) == null) { "Panel ${panel.id} already exists" }
        return page.copy(panels = page.panels + panel)
    }

    override fun inverse(): PageEdit = RemovePanel(pageId, panel)
}

data class RemovePanel(override val pageId: PageId, val panel: Panel) : PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        require(page.panel(panel.id) != null) { "Panel ${panel.id} does not exist" }
        return page.copy(panels = page.panels.filterNot { it.id == panel.id })
    }

    override fun inverse(): PageEdit = AddPanel(pageId, panel)
}

data class UpdatePanel(override val pageId: PageId, val oldPanel: Panel, val newPanel: Panel) : PageEdit {
    init {
        require(oldPanel.id == newPanel.id) { "Panel id cannot change in UpdatePanel" }
    }

    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        require(page.panel(oldPanel.id) == oldPanel) {
            "UpdatePanel payload does not match the current panel"
        }
        return page.mapPanel(oldPanel.id) { newPanel }
    }

    override fun inverse(): PageEdit = UpdatePanel(pageId, newPanel, oldPanel)
}

data class RemoveSceneItem(
    override val pageId: PageId,
    val panelId: PanelId,
    val layerId: LayerId,
    val item: SceneItem
) : PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        val panel = requireNotNull(page.panel(panelId)) { "Unknown panel $panelId" }
        require(!panel.locked) { "Panel $panelId is locked" }
        val layer = requireNotNull(panel.scene.layer(layerId)) {
            "Unknown layer $layerId in panel $panelId"
        }
        require(!layer.locked) { "Layer $layerId is locked" }
        require(layer.item(item.id) != null) { "Item ${item.id} does not exist" }
        return page.mapPanel(panelId) {
            it.withLayerItems(layerId, layer.items.filterNot { existing -> existing.id == item.id })
        }
    }

    override fun inverse(): PageEdit = AddSceneItem(pageId, panelId, layerId, item)
}

data class CompositeEdit(override val pageId: PageId, val edits: List<PageEdit>) : PageEdit {
    init {
        require(edits.isNotEmpty()) { "Composite edit must contain at least one edit" }
        require(edits.all { it.pageId == pageId }) { "All edits must target the same page" }
    }

    override fun apply(page: ComicPage): ComicPage = edits.fold(page) { current, edit -> edit.apply(current) }

    override fun inverse(): PageEdit = CompositeEdit(pageId, edits.reversed().map { it.inverse() })
}

data class AddPageSceneItem(override val pageId: PageId, val layerId: LayerId, val item: SceneItem) : PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        val layer = requireNotNull(page.pageLayer(layerId)) {
            "Unknown page layer $layerId on page $pageId"
        }
        require(!layer.locked) { "Page layer $layerId is locked" }
        require(layer.item(item.id) == null) { "Item ${item.id} already exists" }
        require(layer.items.none { it.z == item.z }) {
            "Item z-index ${item.z} already exists in page layer $layerId"
        }
        return page.withPageLayerItems(layerId, layer.items + item)
    }

    override fun inverse(): PageEdit = RemovePageSceneItem(pageId, layerId, item)
}

data class RemovePageSceneItem(override val pageId: PageId, val layerId: LayerId, val item: SceneItem) : PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        val layer = requireNotNull(page.pageLayer(layerId)) {
            "Unknown page layer $layerId on page $pageId"
        }
        require(!layer.locked) { "Page layer $layerId is locked" }
        require(layer.item(item.id) != null) { "Item ${item.id} does not exist" }
        return page.withPageLayerItems(
            layerId,
            layer.items.filterNot { existing -> existing.id == item.id }
        )
    }

    override fun inverse(): PageEdit = AddPageSceneItem(pageId, layerId, item)
}

data class UpdatePageSceneItem(
    override val pageId: PageId,
    val layerId: LayerId,
    val oldItem: SceneItem,
    val newItem: SceneItem
) : PageEdit {
    init {
        require(oldItem.id == newItem.id) { "Page item id cannot change in UpdatePageSceneItem" }
    }

    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        val layer = requireNotNull(page.pageLayer(layerId)) {
            "Unknown page layer $layerId on page $pageId"
        }
        require(!layer.locked) { "Page layer $layerId is locked" }
        require(layer.item(oldItem.id) == oldItem) {
            "UpdatePageSceneItem payload does not match the current page item"
        }
        return page.withPageLayerItems(
            layerId,
            layer.items.map { if (it.id == oldItem.id) newItem else it }
        )
    }

    override fun inverse(): PageEdit = UpdatePageSceneItem(pageId, layerId, newItem, oldItem)
}

data class AddPageLayer(override val pageId: PageId, val layer: SceneLayer) : PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        require(page.pageLayer(layer.id) == null) { "Page layer ${layer.id} already exists" }
        require(page.pageLayers.none { it.z == layer.z }) {
            "Page layer z-index ${layer.z} already exists"
        }
        return page.copy(pageLayers = page.pageLayers + layer)
    }

    override fun inverse(): PageEdit = RemovePageLayer(pageId, layer)
}

data class RemovePageLayer(override val pageId: PageId, val layer: SceneLayer) : PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        require(page.pageLayer(layer.id) != null) { "Page layer ${layer.id} does not exist" }
        return page.copy(pageLayers = page.pageLayers.filterNot { it.id == layer.id })
    }

    override fun inverse(): PageEdit = AddPageLayer(pageId, layer)
}
