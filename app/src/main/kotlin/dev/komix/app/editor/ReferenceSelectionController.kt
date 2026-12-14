package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageEdit
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.Point
import dev.komix.core.model.ReferenceImageBlock
import dev.komix.core.model.RemoveSceneItem

/** Selection, opacity, and deletion for reference images. */
class ReferenceSelectionController(
    private val page: () -> ComicPage,
    private val activePanel: () -> Panel?,
    private val images: () -> ReferenceImageController,
    private val commit: (PageEdit) -> Unit,
    private val clearOtherSelection: () -> Unit
) {
    var selected: ReferenceSelection? by mutableStateOf(null)

    fun selectAtScene(scenePoint: Point) {
        val panel = activePanel() ?: return
        val layer = panel.scene.layerOfKind(LayerKind.GUIDES)
        val image = layer?.items
            ?.filterIsInstance<ReferenceImageBlock>()
            ?.sortedByDescending { it.z }
            ?.firstOrNull { it.bounds.contains(scenePoint) }
        clearOtherSelection()
        selected = image?.let { ReferenceSelection(it.id, layer.id, panel.id) }
    }

    fun item(): ReferenceImageBlock? {
        val selection = selected ?: return null
        val layer = page().panel(selection.panelId)?.scene?.layer(selection.layerId)
        return layer?.item(selection.itemId) as? ReferenceImageBlock
    }

    fun setOpacity(opacity: Float) {
        val image = item() ?: return
        images().update(image, image.copy(opacity = opacity))
    }

    fun delete() {
        val selection = selected ?: return
        val image = item() ?: return
        commit(RemoveSceneItem(page().id, selection.panelId, selection.layerId, image))
        selected = null
    }
}

data class ReferenceSelection(val itemId: ItemId, val layerId: LayerId, val panelId: PanelId)
