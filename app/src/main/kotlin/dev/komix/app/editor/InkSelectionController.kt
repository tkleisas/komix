package dev.komix.app.editor

import dev.komix.app.ink.InkAdapter
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.ComicPage
import dev.komix.core.model.CompositeEdit
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageEdit
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import dev.komix.core.model.RemoveSceneItem

/** Eraser and lasso mutations over the active panel's ink layer. */
class InkSelectionController(
    private val page: () -> ComicPage,
    private val activePanel: () -> Panel?,
    private val selectedIds: () -> Set<ItemId>,
    private val setSelection: (Set<ItemId>) -> Unit,
    private val nextItemId: () -> ItemId,
    private val commit: (PageEdit) -> Unit
) {
    @Suppress("ReturnCount") // Guard clauses keep the mutation path explicit.
    fun eraseInk(panelId: PanelId, points: List<Point>, radiusPt: Float = DEFAULT_ERASER_RADIUS_PT) {
        if (points.isEmpty()) return
        require(radiusPt.isFinite() && radiusPt >= 0f) {
            "Eraser radius must be finite and non-negative"
        }
        val currentPage = page()
        val panel = requireNotNull(currentPage.panel(panelId)) { "Unknown panel $panelId" }
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK)) {
            "Panel $panelId has no ink layer"
        }
        if (panel.locked || layer.locked) return
        val erased = layer.items.filterIsInstance<InkStroke>().filter { stroke ->
            !stroke.locked && points.any { point ->
                stroke.bounds.expanded(radiusPt).contains(point)
            }
        }
        if (erased.isEmpty()) return
        val edits = erased.map { RemoveSceneItem(currentPage.id, panelId, layer.id, it) }
        commit(if (edits.size == 1) edits.single() else CompositeEdit(currentPage.id, edits))
    }

    fun selectStrokesIn(panelId: PanelId, rect: RectPt) {
        val panel = page().panel(panelId) ?: return
        val layer = panel.scene.layerOfKind(LayerKind.INK) ?: return
        setSelection(
            layer.items
                .filterIsInstance<InkStroke>()
                .filter { it.bounds.intersects(rect) }
                .map { it.id }
                .toSet()
        )
    }

    @Suppress("ReturnCount") // Guard clauses keep the mutation path explicit.
    fun deleteSelection() {
        val currentPage = page()
        val panel = activePanel() ?: return
        val layer = panel.scene.layerOfKind(LayerKind.INK) ?: return
        val selected = selectedStrokes()
        if (selected.isEmpty()) return
        val edits = selected.map { RemoveSceneItem(currentPage.id, panel.id, layer.id, it) }
        commit(if (edits.size == 1) edits.single() else CompositeEdit(currentPage.id, edits))
        setSelection(emptySet())
    }

    @Suppress("ReturnCount") // Guard clauses keep the mutation path explicit.
    fun moveSelection(dx: Float, dy: Float) {
        if (dx == 0f && dy == 0f) return
        val currentPage = page()
        val panel = activePanel() ?: return
        val layer = panel.scene.layerOfKind(LayerKind.INK) ?: return
        val selected = selectedStrokes()
        if (selected.isEmpty()) return
        val edits = selected.flatMap { old ->
            val moved = InkAdapter.translate(old, dx, dy)
            listOf(
                RemoveSceneItem(currentPage.id, panel.id, layer.id, old),
                AddSceneItem(currentPage.id, panel.id, layer.id, moved)
            )
        }
        commit(CompositeEdit(currentPage.id, edits))
    }

    @Suppress("ReturnCount") // Guard clauses keep the mutation path explicit.
    fun rotateSelection(degrees: Float) {
        if (!degrees.isFinite() || degrees == 0f) return
        val currentPage = page()
        val panel = activePanel() ?: return
        val layer = panel.scene.layerOfKind(LayerKind.INK) ?: return
        if (panel.locked || layer.locked) return
        val selected = selectedStrokes()
        val pivot = selectionBounds()?.center ?: return
        val edits = selected.flatMap { old ->
            val rotated = InkAdapter.rotate(old, pivot, degrees)
            listOf(
                RemoveSceneItem(currentPage.id, panel.id, layer.id, old),
                AddSceneItem(currentPage.id, panel.id, layer.id, rotated)
            )
        }
        if (edits.isEmpty()) return
        commit(CompositeEdit(currentPage.id, edits))
    }

    /**
     * Moves the selected strokes into [targetPanel]'s ink layer, preserving
     * their page position. Returns the new item ids in the target panel.
     */
    @Suppress("ReturnCount", "CyclomaticComplexMethod") // Guard clauses keep the mutation path explicit.
    fun moveSelectionTo(targetPanel: Panel): Set<ItemId> {
        val currentPage = page()
        val sourcePanel = activePanel() ?: return emptySet()
        if (sourcePanel.id == targetPanel.id || sourcePanel.locked || targetPanel.locked) {
            return emptySet()
        }
        val sourceLayer = sourcePanel.scene.layerOfKind(LayerKind.INK) ?: return emptySet()
        val targetLayer = targetPanel.scene.layerOfKind(LayerKind.INK) ?: return emptySet()
        if (sourceLayer.locked || targetLayer.locked) return emptySet()
        val selected = selectedStrokes()
        if (selected.isEmpty()) return emptySet()

        val firstZ = (targetLayer.items.maxOfOrNull { it.z } ?: -1) + 1
        val movedIds = mutableSetOf<ItemId>()
        val edits = buildList {
            selected.forEachIndexed { index, old ->
                val mapped = InkAdapter.transform(old) { point ->
                    targetPanel.pageToScene(sourcePanel.sceneToPage(point))
                }.copy(id = nextItemId(), z = firstZ + index)
                movedIds += mapped.id
                add(RemoveSceneItem(currentPage.id, sourcePanel.id, sourceLayer.id, old))
                add(AddSceneItem(currentPage.id, targetPanel.id, targetLayer.id, mapped))
            }
        }
        commit(CompositeEdit(currentPage.id, edits))
        setSelection(movedIds)
        return movedIds
    }

    fun selectionBounds(): RectPt? = selectedStrokes()
        .map { it.bounds }
        .reduceOrNull { first, second -> first.union(second) }

    private fun selectedStrokes(): List<InkStroke> {
        val panel = activePanel()
        val layer = panel?.scene?.layerOfKind(LayerKind.INK)
        if (panel == null || layer == null) return emptyList()
        val ids = selectedIds()
        return layer.items.filterIsInstance<InkStroke>().filter { it.id in ids }
    }

    private companion object {
        const val DEFAULT_ERASER_RADIUS_PT = 10f
    }
}
