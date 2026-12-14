package dev.komix.app.editor

import dev.komix.core.model.AddPanel
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.BorderStyle
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.BubbleTail
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.CompositeEdit
import dev.komix.core.model.FillShape
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageEdit
import dev.komix.core.model.PageLayoutPreset
import dev.komix.core.model.PageLayoutPresets
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import dev.komix.core.model.ReferenceImageBlock
import dev.komix.core.model.RemovePanel
import dev.komix.core.model.ReplacePagePanels
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldStyle
import dev.komix.core.model.ScaffoldTransform
import dev.komix.core.model.SceneItem
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.TextRun
import dev.komix.core.model.ToneFill
import dev.komix.core.model.ToneSpec
import dev.komix.core.model.UpdatePanel
import kotlin.math.min

/** Page-layout mutations: panels, cloning, construction guides, fills, and layers. */
@Suppress("TooManyFunctions", "LargeClass")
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
    private var nextFillId = 0
    private var nextBubbleId = 0
    private var nextLayerId = 0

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
            scene = PanelScene(layers = defaultLayers(suffix))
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
            id = nextUniqueId("guide", layer) { nextGuideId++ },
            z = (layer.items.maxOfOrNull { it.z } ?: -1) + 1,
            bounds = RectPt(
                x = panel.frame.width / 2f - width / 2f,
                y = panel.frame.height / 2f - height / 2f,
                width = width,
                height = height
            ),
            spec = spec,
            locked = false,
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

    fun fillPanel(colorArgb: Int, expandPt: Float = 0f, featherPt: Float = 0f) {
        fillShape(FillShape.Bounds, colorArgb, expandPt, featherPt)
    }

    fun fillPolygon(points: List<Point>, colorArgb: Int, expandPt: Float = 0f, featherPt: Float = 0f) {
        if (points.size < MIN_POLYGON_POINTS) return
        fillShape(FillShape.Polygon(points), colorArgb, expandPt, featherPt)
    }

    fun fillShape(shape: FillShape, colorArgb: Int, expandPt: Float = 0f, featherPt: Float = 0f) {
        val panel = activePanel() ?: return
        val prepared = panel.withFillLayers()
        val layer = requireNotNull(prepared.scene.layerOfKind(LayerKind.COLOUR)) {
            "Panel ${panel.id} has no colour layer"
        }
        val bounds = when (shape) {
            is FillShape.Polygon -> shape.bounds()
            is FillShape.Mask -> prepared.visibleSceneBounds()
            FillShape.Bounds -> prepared.visibleSceneBounds()
        }
        val fill = ColorFill(
            id = nextUniqueId("fill", layer) { nextFillId++ },
            z = nextItemZ(layer),
            bounds = bounds,
            shape = shape,
            colorArgb = colorArgb,
            expandPt = expandPt,
            featherPt = featherPt
        )
        insertSceneItem(panel, prepared, layer, fill)
    }

    fun moveLayer(layerId: LayerId, direction: Int) {
        val panel = activePanel() ?: return
        val layers = panel.scene.layers.sortedBy { it.z }
        val index = layers.indexOfFirst { it.id == layerId }
        val target = index + direction
        if (index < 0 || target !in layers.indices) return
        val moving = layers[index]
        val swapped = layers[target]
        val updated = layers.map {
            when (it.id) {
                moving.id -> it.copy(z = swapped.z)
                swapped.id -> it.copy(z = moving.z)
                else -> it
            }
        }
        commit(UpdatePanel(page().id, panel, panel.copy(scene = panel.scene.copy(layers = updated))))
    }

    fun addLayer(kind: LayerKind, name: String = defaultLayerName(kind)) {
        val panel = activePanel() ?: return
        val id = LayerId("layer-${nextLayerId++}")
        val layer = SceneLayer(
            id = id,
            name = name,
            kind = kind,
            z = (panel.scene.layers.maxOfOrNull { it.z } ?: -1) + 1,
            exportable = kind != LayerKind.GUIDES
        )
        commit(
            UpdatePanel(
                page().id,
                panel,
                panel.copy(scene = panel.scene.copy(layers = panel.scene.layers + layer))
            )
        )
    }

    fun setPanelBorder(style: BorderStyle) {
        val panel = activePanel() ?: return
        if (panel.border.style == style) return
        updatePanel(panel) { it.copy(border = it.border.copy(style = style)) }
    }

    fun movePanelReadingOrder(panelId: PanelId, direction: Int) {
        val currentPage = page()
        val ordered = currentPage.panels.sortedBy { it.readingOrder }
        val index = ordered.indexOfFirst { it.id == panelId }
        val target = index + direction
        if (index < 0 || target !in ordered.indices) return
        val moving = ordered[index]
        val swapped = ordered[target]
        val updated = currentPage.panels.map { panel ->
            when (panel.id) {
                moving.id -> panel.copy(readingOrder = swapped.readingOrder)
                swapped.id -> panel.copy(readingOrder = moving.readingOrder)
                else -> panel
            }
        }
        commit(ReplacePagePanels(currentPage.id, currentPage.panels, updated))
    }

    fun applyLayout(preset: PageLayoutPreset, marginPt: Float, gutterPt: Float) {
        val currentPage = page()
        val frames = PageLayoutPresets.frames(currentPage.spec, preset, marginPt, gutterPt)
        val newPanels = frames.mapIndexed { index, frame ->
            val id = PanelId("panel-${nextPanelId++}")
            Panel(
                id = id,
                frame = frame,
                z = index,
                readingOrder = index,
                scene = PanelScene(layers = defaultLayers(id.value))
            )
        }
        commit(ReplacePagePanels(currentPage.id, currentPage.panels, newPanels))
        setActivePanel(newPanels.first().id)
        setMode(EditorMode.PAGE_LAYOUT)
    }

    fun setLayerVisible(layerId: LayerId, visible: Boolean) {
        val layer = activePanel()?.scene?.layer(layerId) ?: return
        if (layer.visible != visible) updateLayer(layerId) { it.copy(visible = visible) }
    }

    fun setLayerLocked(layerId: LayerId, locked: Boolean) {
        val layer = activePanel()?.scene?.layer(layerId) ?: return
        if (layer.locked != locked) updateLayer(layerId) { it.copy(locked = locked) }
    }

    private fun updateLayer(layerId: LayerId, transform: (SceneLayer) -> SceneLayer) {
        val panel = activePanel() ?: return
        commit(UpdatePanel(page().id, panel, panel.withLayer(layerId, transform)))
    }

    fun addBubble(kind: BubbleKind, text: String, runs: List<TextRun> = emptyList()) {
        val panel = activePanel() ?: return
        val prepared = panel.withLetteringLayer()
        val layer = requireNotNull(prepared.scene.layerOfKind(LayerKind.LETTERING)) {
            "Panel ${panel.id} has no lettering layer"
        }
        val visible = prepared.visibleSceneBounds()
        val width = min(visible.width * BUBBLE_WIDTH_FRACTION, BUBBLE_MAX_WIDTH_PT)
        val height = min(visible.height * BUBBLE_HEIGHT_FRACTION, BUBBLE_MAX_HEIGHT_PT)
        val bounds = RectPt(
            x = visible.centerX - width / 2f,
            y = visible.centerY - height / 2f,
            width = width,
            height = height
        )
        val bubble = BubbleBlock(
            id = nextUniqueId("bubble", layer) { nextBubbleId++ },
            z = nextItemZ(layer),
            bounds = bounds,
            kind = kind,
            text = text,
            runs = runs,
            tail = if (kind == BubbleKind.CAPTION || kind == BubbleKind.BURST) {
                null
            } else {
                BubbleTail(
                    anchor = Point(
                        bounds.x + width * TAIL_X_FRACTION,
                        bounds.bottom + height * TAIL_Y_FRACTION
                    )
                )
            }
        )
        insertSceneItem(panel, prepared, layer, bubble)
    }

    fun tonePanel(tone: ToneSpec, expandPt: Float = 0f, featherPt: Float = 0f) {
        val panel = activePanel() ?: return
        val prepared = panel.withFillLayers()
        val layer = requireNotNull(prepared.scene.layerOfKind(LayerKind.TONE)) {
            "Panel ${panel.id} has no tone layer"
        }
        val fill = ToneFill(
            id = nextUniqueId("tone", layer) { nextFillId++ },
            z = nextItemZ(layer),
            bounds = prepared.visibleSceneBounds(),
            tone = tone,
            expandPt = expandPt,
            featherPt = featherPt
        )
        insertSceneItem(panel, prepared, layer, fill)
    }

    private fun insertSceneItem(panel: Panel, prepared: Panel, layer: SceneLayer, item: SceneItem) {
        val edits = mutableListOf<PageEdit>()
        if (prepared != panel) edits += UpdatePanel(page().id, panel, prepared)
        edits += AddSceneItem(page().id, prepared.id, layer.id, item)
        commit(if (edits.size == 1) edits.single() else CompositeEdit(page().id, edits))
    }

    private fun nextItemZ(layer: SceneLayer): Int = (layer.items.maxOfOrNull { it.z } ?: -1) + 1

    private inline fun nextUniqueId(prefix: String, layer: SceneLayer, next: () -> Int): ItemId {
        var candidate: ItemId
        do {
            candidate = ItemId("$prefix-${next()}")
        } while (layer.items.any { it.id == candidate })
        return candidate
    }

    private fun defaultLayerName(kind: LayerKind): String = when (kind) {
        LayerKind.GUIDES -> "Construction"
        LayerKind.SKETCH -> "Sketch"
        LayerKind.COLOUR -> "Colour"
        LayerKind.TONE -> "Tone"
        LayerKind.INK -> "Ink"
        LayerKind.LETTERING -> "Lettering"
    }

    private fun defaultLayers(suffix: String): List<SceneLayer> = listOf(
        SceneLayer(
            id = LayerId("guides-$suffix"),
            name = "Construction",
            kind = LayerKind.GUIDES,
            z = 0,
            exportable = false
        ),
        SceneLayer(
            id = LayerId("colour-$suffix"),
            name = "Colour",
            kind = LayerKind.COLOUR,
            z = 1
        ),
        SceneLayer(
            id = LayerId("tone-$suffix"),
            name = "Tone",
            kind = LayerKind.TONE,
            z = 2
        ),
        SceneLayer(
            id = LayerId("ink-$suffix"),
            name = "Ink",
            kind = LayerKind.INK,
            z = 3
        ),
        SceneLayer(
            id = LayerId("lettering-$suffix"),
            name = "Lettering",
            kind = LayerKind.LETTERING,
            z = 4
        )
    )

    private fun Panel.withFillLayers(): Panel {
        if (scene.layerOfKind(LayerKind.COLOUR) != null && scene.layerOfKind(LayerKind.TONE) != null) {
            return this
        }
        val colour = scene.layerOfKind(LayerKind.COLOUR) ?: SceneLayer(
            id = LayerId("colour-${id.value}-auto"),
            name = "Colour",
            kind = LayerKind.COLOUR,
            z = 0
        )
        val tone = scene.layerOfKind(LayerKind.TONE) ?: SceneLayer(
            id = LayerId("tone-${id.value}-auto"),
            name = "Tone",
            kind = LayerKind.TONE,
            z = 0
        )
        val construction = scene.layers
            .filter { it.kind == LayerKind.GUIDES || it.kind == LayerKind.SKETCH }
            .sortedBy { it.z }
        val above = scene.layers
            .filterNot { it.kind == LayerKind.GUIDES || it.kind == LayerKind.SKETCH }
            .filterNot { it.kind == LayerKind.COLOUR || it.kind == LayerKind.TONE }
            .sortedBy { it.z }
        val ordered = (construction + colour + tone + above).mapIndexed { index, layer ->
            layer.copy(z = index)
        }
        return copy(scene = scene.copy(layers = ordered))
    }

    private fun Panel.withLetteringLayer(): Panel {
        if (scene.layerOfKind(LayerKind.LETTERING) != null) return this
        val lettering = SceneLayer(
            id = LayerId("lettering-${id.value}-auto"),
            name = "Lettering",
            kind = LayerKind.LETTERING,
            z = (scene.layers.maxOfOrNull { it.z } ?: 0) + 1
        )
        return copy(scene = scene.copy(layers = scene.layers + lettering))
    }

    private fun cloneItem(item: SceneItem, cloneId: Int): SceneItem {
        val copyId = ItemId("${item.id.value}-copy-$cloneId")
        return when (item) {
            is InkStroke -> item.copy(id = copyId)
            is ScaffoldBlock -> item.copy(id = copyId)
            is ColorFill -> item.copy(id = copyId)
            is ToneFill -> item.copy(id = copyId)
            is BubbleBlock -> item.copy(id = copyId)
            is ReferenceImageBlock -> item.copy(id = copyId)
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
        const val BUBBLE_WIDTH_FRACTION = 0.62f
        const val BUBBLE_HEIGHT_FRACTION = 0.28f
        const val BUBBLE_MAX_WIDTH_PT = 220f
        const val BUBBLE_MAX_HEIGHT_PT = 110f
        const val TAIL_X_FRACTION = 0.3f
        const val TAIL_Y_FRACTION = 0.35f
        const val MIN_POLYGON_POINTS = 3
    }
}
