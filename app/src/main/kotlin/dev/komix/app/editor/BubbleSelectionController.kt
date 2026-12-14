package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleResizeCorner
import dev.komix.core.model.ComicPage
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageEdit
import dev.komix.core.model.Panel
import dev.komix.core.model.Point
import dev.komix.core.model.TextRun
import dev.komix.core.model.UpdatePageSceneItem
import dev.komix.core.model.UpdatePanel

/** Bubble selection and text, tail, bounds, and movement mutations. */
class BubbleSelectionController(
    private val page: () -> ComicPage,
    private val activePanel: () -> Panel?,
    private val commit: (PageEdit) -> Unit,
    private val clearOtherSelection: () -> Unit
) {
    var selected: EditorStateHolder.BubbleSelection? by mutableStateOf(null)

    fun selectAtScene(scenePoint: Point) {
        val panel = activePanel() ?: return
        val layer = panel.scene.layerOfKind(LayerKind.LETTERING)
        val bubble = layer?.items
            ?.filterIsInstance<BubbleBlock>()
            ?.sortedByDescending { it.z }
            ?.firstOrNull { it.bounds.contains(scenePoint) }
        clearOtherSelection()
        selected = bubble?.let {
            EditorStateHolder.BubbleSelection(itemId = it.id, layerId = layer.id, panelId = panel.id)
        }
    }

    fun selectAtPage(pagePoint: Point) {
        val bubble = page().pageLayers
            .sortedByDescending { it.z }
            .firstNotNullOfOrNull { layer ->
                layer.items
                    .filterIsInstance<BubbleBlock>()
                    .sortedByDescending { it.z }
                    .firstOrNull { it.bounds.contains(pagePoint) }
                    ?.let { it to layer.id }
            }
        clearOtherSelection()
        selected = bubble?.let {
            EditorStateHolder.BubbleSelection(it.first.id, it.second, panelId = null)
        }
    }

    fun item(): BubbleBlock? {
        val selection = selected ?: return null
        val layer = if (selection.panelId != null) {
            page().panel(selection.panelId)?.scene?.layer(selection.layerId)
        } else {
            page().pageLayer(selection.layerId)
        }
        return layer?.item(selection.itemId) as? BubbleBlock
    }

    fun tailPoint(): Point? = item()?.tail?.anchor

    fun isNearTail(point: Point, radiusPt: Float): Boolean {
        val anchor = tailPoint() ?: return false
        val dx = point.x - anchor.x
        val dy = point.y - anchor.y
        return dx * dx + dy * dy <= radiusPt * radiusPt
    }

    fun resize(corner: BubbleResizeCorner, dx: Float, dy: Float) {
        val selection = selected
        val bubble = item()
        val noChange = dx == 0f && dy == 0f
        if (selection == null || bubble == null || noChange) return
        update(selection, bubble, bubble.resized(corner, dx, dy))
    }

    fun updateText(text: String, bold: Boolean, italic: Boolean) {
        val selection = selected
        val bubble = item()
        if (selection == null || bubble == null) return
        val runs = if (text.isBlank()) {
            emptyList()
        } else {
            listOf(TextRun(text = text, bold = bold, italic = italic))
        }
        if (bubble.text == text && bubble.runs == runs) return
        update(selection, bubble, bubble.copy(text = text, runs = runs))
    }

    fun move(dx: Float, dy: Float) {
        val selection = selected
        val bubble = item()
        val noChange = dx == 0f && dy == 0f
        if (selection == null || bubble == null || noChange) return
        val moved = bubble.copy(
            bounds = bubble.bounds.translated(dx, dy),
            tail = bubble.tail?.let {
                it.copy(anchor = it.anchor.copy(x = it.anchor.x + dx, y = it.anchor.y + dy))
            }
        )
        update(selection, bubble, moved)
    }

    fun moveTail(anchor: Point) {
        val selection = selected
        val bubble = item()
        if (selection == null || bubble == null || bubble.tail?.anchor == anchor) return
        update(selection, bubble, bubble.copy(tail = bubble.tail?.copy(anchor = anchor)))
    }

    private fun update(selection: EditorStateHolder.BubbleSelection, old: BubbleBlock, new: BubbleBlock) {
        if (selection.panelId != null) {
            val panel = page().panel(selection.panelId) ?: return
            val layer = panel.scene.layer(selection.layerId) ?: return
            val updatedPanel = panel.withLayerItems(
                layer.id,
                layer.items.map { if (it.id == old.id) new else it }
            )
            commit(UpdatePanel(page().id, panel, updatedPanel))
        } else {
            commit(UpdatePageSceneItem(page().id, selection.layerId, old, new))
        }
    }
}
