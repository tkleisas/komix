package dev.komix.app.editor

import dev.komix.app.ink.InkAdapter
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.ComicPage
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.NewInkStroke
import dev.komix.core.model.PageEdit
import dev.komix.core.model.PanelId
import java.time.Instant

/** Inserts finished pen strokes as individual undoable scene items. */
class InkAuthoringController(
    private val page: () -> ComicPage,
    private val nextItemId: () -> ItemId,
    private val commit: (PageEdit) -> Unit
) {
    fun add(panelId: PanelId, strokes: List<NewInkStroke>) {
        if (strokes.isEmpty()) return
        val currentPage = page()
        val panel = requireNotNull(currentPage.panel(panelId)) { "Unknown panel $panelId" }
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK)) {
            "Panel $panelId has no ink layer"
        }
        val firstZ = (layer.items.maxOfOrNull { it.z } ?: -1) + 1
        strokes.forEachIndexed { index, newStroke ->
            val ink = InkStroke(
                id = nextItemId(),
                z = firstZ + index,
                bounds = InkAdapter.boundsOf(newStroke),
                input = newStroke.input,
                brush = newStroke.brush,
                createdAt = Instant.now()
            )
            commit(
                AddSceneItem(
                    pageId = currentPage.id,
                    panelId = panelId,
                    layerId = layer.id,
                    item = ink
                )
            )
        }
    }
}
