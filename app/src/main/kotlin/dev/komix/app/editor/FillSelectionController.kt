package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.PageEdit
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.Point
import dev.komix.core.model.SceneItem
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.ToneFill
import dev.komix.core.model.UpdatePanel
import dev.komix.render.FillHitTester

data class FillEditTarget(val panelId: PanelId, val layerId: LayerId, val itemId: ItemId, val colorArgb: Int)

/** Selects existing fills on bucket taps and applies undoable colour changes. */
class FillSelectionController(
    private val page: () -> ComicPage,
    private val commit: (PageEdit) -> Unit,
    private val onColorUsed: (Int) -> Unit
) {
    var editTarget: FillEditTarget? by mutableStateOf(null)
        private set

    fun selectAt(panel: Panel, scenePoint: Point): Boolean {
        val hit = FillHitTester.findFill(panel, scenePoint) ?: return false
        editTarget = FillEditTarget(panel.id, hit.layerId, hit.itemId, hit.colorArgb)
        return true
    }

    fun applyColor(colorArgb: Int) {
        val target = editTarget ?: return
        editTarget = null
        resolve(target)?.let { resolved ->
            val updated = recoloured(resolved.item, colorArgb)
            if (updated != null && updated != resolved.item) {
                commit(
                    UpdatePanel(
                        resolved.page.id,
                        resolved.panel,
                        resolved.panel.withLayerItems(
                            resolved.layer.id,
                            resolved.layer.items.map { if (it.id == updated.id) updated else it }
                        )
                    )
                )
                onColorUsed(colorArgb)
            }
        }
    }

    fun clear() {
        editTarget = null
    }

    @Suppress("ReturnCount") // Guard clauses resolve the immutable target cleanly.
    private fun resolve(target: FillEditTarget): ResolvedFill? {
        val currentPage = page()
        val panel = currentPage.panel(target.panelId) ?: return null
        val layer = panel.scene.layer(target.layerId) ?: return null
        val item = layer.item(target.itemId) ?: return null
        if (panel.locked || layer.locked) return null
        return ResolvedFill(currentPage, panel, layer, item)
    }

    private fun recoloured(item: SceneItem, colorArgb: Int): SceneItem? = when (item) {
        is ColorFill -> item.copy(colorArgb = colorArgb)
        is ToneFill -> item.copy(tone = item.tone.copy(foregroundArgb = colorArgb))
        else -> null
    }

    private data class ResolvedFill(val page: ComicPage, val panel: Panel, val layer: SceneLayer, val item: SceneItem)
}
