package dev.komix.app.editor

import dev.komix.app.data.ImportedReference
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.Panel
import dev.komix.core.model.RectPt
import dev.komix.core.model.ReferenceImageBlock
import dev.komix.core.model.UpdatePanel
import dev.komix.render.ReferenceImagePainter
import kotlin.math.min

/** Reference-image insertion and mutations on the active panel's guide layer. */
class ReferenceImageController(
    private val page: () -> ComicPage,
    private val activePanel: () -> Panel?,
    private val commit: (dev.komix.core.model.PageEdit) -> Unit,
    private val onAdded: (ReferenceImageBlock) -> Unit
) {
    private var nextImageId = 0

    fun add(imported: ImportedReference) {
        val panel = activePanel() ?: return
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.GUIDES)) {
            "Panel ${panel.id} has no reference layer"
        }
        val width = imported.preview.width.toFloat()
        val height = imported.preview.height.toFloat()
        val scale = min(
            min(panel.frame.width * MAX_FRACTION / width, panel.frame.height * MAX_FRACTION / height),
            1f
        )
        val displayWidth = width * scale
        val displayHeight = height * scale
        val id = nextUniqueId(layer.items.map { it.id })
        val image = ReferenceImageBlock(
            id = id,
            z = (layer.items.maxOfOrNull { it.z } ?: -1) + 1,
            bounds = RectPt(
                x = panel.frame.width / 2f - displayWidth / 2f,
                y = panel.frame.height / 2f - displayHeight / 2f,
                width = displayWidth,
                height = displayHeight
            ),
            encodedImage = imported.encodedImage,
            mimeType = imported.mimeType
        )
        ReferenceImagePainter.register(id.value, imported.preview)
        commit(AddSceneItem(page().id, panel.id, layer.id, image))
        onAdded(image)
    }

    fun update(old: ReferenceImageBlock, new: ReferenceImageBlock) {
        val panel = activePanel()
        val layer = panel?.scene?.layerOfKind(LayerKind.GUIDES)
        if (old == new || panel == null || layer == null) return
        commit(
            UpdatePanel(
                page().id,
                panel,
                panel.withLayerItems(
                    layer.id,
                    layer.items.map { if (it.id == old.id) new else it }
                )
            )
        )
    }

    private fun nextUniqueId(existing: List<ItemId>): ItemId {
        var candidate: ItemId
        do {
            candidate = ItemId("reference-${nextImageId++}")
        } while (candidate in existing)
        return candidate
    }

    private companion object {
        const val MAX_FRACTION = 0.8f
    }
}
