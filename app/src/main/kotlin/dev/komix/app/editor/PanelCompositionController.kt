package dev.komix.app.editor

import dev.komix.core.model.AddPanel
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.ComicPage
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageEdit
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.RectPt
import dev.komix.core.model.RemovePanel
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldStyle
import dev.komix.core.model.ScaffoldTransform
import dev.komix.core.model.SceneItem
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.UpdatePanel

/** Page-layout mutations: panels, cloning, and construction guide placement. */
class PanelCompositionController(
    private val page: () -> ComicPage,
    private val activePanel: () -> Panel?,
    private val commit: (PageEdit) -> Unit,
    private val setActivePanel: (PanelId) -> Unit,
    private val setMode: (EditorMode) -> Unit,
    private val showGuides: () -> Unit
) {
    private var nextPanelId = PANEL_ID_START
    private var nextCloneId = 0
    private var nextGuideId = 0

    fun addPanel() {
        val currentPage = page()
        val id = PanelId("panel-${nextPanelId++}")
        val offset = (currentPage.panels.size % PANEL_STAGGER_COUNT) * PANEL_OFFSET_STEP_PT
        val frame = RectPt(
            x = PANEL_ADD_X_PT + offset,
            y = PANEL_ADD_Y_PT + offset,
            width = PANEL_ADD_WIDTH_PT,
            height = PANEL_ADD_HEIGHT_PT
        )
        val suffix = id.value
        val panel = Panel(
            id = id,
            frame = frame,
            z = currentPage.panels.maxOf { it.z } + 1,
            readingOrder = currentPage.panels.maxOf { it.readingOrder } + 1,
            scene = PanelScene(
                layers = listOf(
                    SceneLayer(
                        id = LayerId("guides-$suffix"),
                        name = "Construction",
                        kind = LayerKind.GUIDES,
                        z = 0,
                        exportable = false
                    ),
                    SceneLayer(
                        id = LayerId("ink-$suffix"),
                        name = "Ink",
                        kind = LayerKind.INK,
                        z = 1
                    )
                )
            )
        )
        commit(AddPanel(currentPage.id, panel))
        setActivePanel(id)
        setMode(EditorMode.PAGE_LAYOUT)
    }

    fun deleteActivePanel() {
        val currentPage = page()
        if (currentPage.panels.size <= 1) return
        val panel = activePanel() ?: return
        commit(RemovePanel(currentPage.id, panel))
        setActivePanel(currentPage.panels.first { it.id != panel.id }.id)
        setMode(EditorMode.PAGE_LAYOUT)
    }

    fun updateFrame(panel: Panel, frame: RectPt) {
        updatePanel(panel) { it.copy(frame = frame) }
    }

    fun updatePanel(panel: Panel, transform: (Panel) -> Panel) {
        val updated = transform(panel)
        if (updated == panel) return
        commit(UpdatePanel(page().id, panel, updated))
    }

    fun cloneActivePanel() {
        val currentPage = page()
        val source = activePanel() ?: return
        val cloneId = nextCloneId++
        val copyId = PanelId("panel-copy-$cloneId")
        val frame = source.frame.translated(CLONE_OFFSET_PT, CLONE_OFFSET_PT).let { shifted ->
            RectPt(
                x = shifted.x.coerceAtMost(currentPage.spec.widthPt - shifted.width),
                y = shifted.y.coerceAtMost(currentPage.spec.heightPt - shifted.height),
                width = shifted.width,
                height = shifted.height
            )
        }
        val copy = source.copy(
            id = copyId,
            frame = frame,
            z = currentPage.panels.maxOf { it.z } + 1,
            readingOrder = currentPage.panels.maxOf { it.readingOrder } + 1,
            locked = false,
            scene = source.scene.copy(
                layers = source.scene.layers.map { layer ->
                    layer.copy(
                        id = LayerId("${layer.id.value}-copy-$cloneId"),
                        items = layer.items.map { item -> cloneItem(item, cloneId) }
                    )
                }
            )
        )
        commit(AddPanel(currentPage.id, copy))
        setActivePanel(copyId)
        setMode(EditorMode.PANEL_FOCUS)
    }

    fun addGuide(spec: ScaffoldSpec) {
        val panel = activePanel() ?: return
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.GUIDES)) {
            "Panel ${panel.id} has no construction layer"
        }
        val height = when (spec) {
            is ScaffoldSpec.BodyProportions -> spec.headUnits * HEAD_UNIT_PT * GUIDE_SCALE
            is ScaffoldSpec.Mannequin3D -> spec.heightHeadUnits * HEAD_UNIT_PT * GUIDE_SCALE
            else -> CANONICAL_HEIGHT_PT * GUIDE_SCALE
        }
        val width = CANONICAL_WIDTH_PT * GUIDE_SCALE
        val guide = ScaffoldBlock(
            id = ItemId("guide-${nextGuideId++}"),
            z = (layer.items.maxOfOrNull { it.z } ?: -1) + 1,
            bounds = RectPt(
                x = panel.frame.width / 2f - width / 2f,
                y = panel.frame.height / 2f - height / 2f,
                width = width,
                height = height
            ),
            spec = spec,
            transform = ScaffoldTransform(
                xPt = panel.frame.width / 2f,
                yPt = panel.frame.height / 2f,
                scale = GUIDE_SCALE
            ),
            style = ScaffoldStyle()
        )
        commit(AddSceneItem(page().id, panel.id, layer.id, guide))
        showGuides()
    }

    private fun cloneItem(item: SceneItem, cloneId: Int): SceneItem {
        val copyId = ItemId("${item.id.value}-copy-$cloneId")
        return when (item) {
            is InkStroke -> item.copy(id = copyId)
            is ScaffoldBlock -> item.copy(id = copyId)
        }
    }

    private companion object {
        const val CLONE_OFFSET_PT = 16f
        const val PANEL_ADD_X_PT = 48f
        const val PANEL_ADD_Y_PT = 48f
        const val PANEL_ADD_WIDTH_PT = 260f
        const val PANEL_ADD_HEIGHT_PT = 180f
        const val PANEL_OFFSET_STEP_PT = 12f
        const val PANEL_STAGGER_COUNT = 5
        const val PANEL_ID_START = 1000
        const val GUIDE_SCALE = 1.5f
        const val HEAD_UNIT_PT = 20f
        const val CANONICAL_WIDTH_PT = 100f
        const val CANONICAL_HEIGHT_PT = 120f
    }
}
