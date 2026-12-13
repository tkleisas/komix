package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.komix.app.ink.InkAdapter
import dev.komix.core.model.AddPanel
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.CompositeEdit
import dev.komix.core.model.EditPage
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.NewInkStroke
import dev.komix.core.model.PageEdit
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.Point
import dev.komix.core.model.ProjectHistory
import dev.komix.core.model.RectPt
import dev.komix.core.model.RemoveSceneItem
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.SceneItem
import dev.komix.core.model.SceneView
import dev.komix.core.model.UpdatePanel
import java.time.Instant
import kotlin.math.min

enum class EditorTool {
    PEN,
    ERASER
}

enum class EditorMode {
    PAGE_LAYOUT,
    PANEL_FOCUS
}

/** Compose-facing editor state around the pure, project-level [ProjectHistory]. */
class EditorStateHolder(initialProject: ComicProject) {
    constructor(initialPage: ComicPage) : this(
        ComicProject(
            id = initialPage.projectId,
            title = "Komix",
            pages = listOf(initialPage)
        )
    )

    private var history = ProjectHistory(initialProject)
    private var nextStrokeId = 0
    private var nextCloneId = 0

    val viewports = EditorViewportState()

    var project: ComicProject by mutableStateOf(initialProject)
        private set

    val page: ComicPage
        get() = project.pages.first()

    var activePanelId: PanelId by mutableStateOf(initialProject.pages.first().panels.first().id)
        private set

    var mode: EditorMode by mutableStateOf(EditorMode.PANEL_FOCUS)
        private set

    var framing: Boolean by mutableStateOf(false)
        private set

    var selectedTool: EditorTool by mutableStateOf(EditorTool.PEN)
        private set

    var inkColorArgb: Int by mutableStateOf(BrushSpec.DEFAULT_INK_COLOR)
        private set

    var inkSizePt: Float by mutableStateOf(BrushSpec.DEFAULT_PEN_SIZE_PT)
        private set

    var showGuides: Boolean by mutableStateOf(true)
        private set

    var canUndo: Boolean by mutableStateOf(false)
        private set

    var canRedo: Boolean by mutableStateOf(false)
        private set

    val activePanel: Panel?
        get() = page.panel(activePanelId) ?: page.panels.firstOrNull()

    fun selectPanel(panelId: PanelId) {
        require(page.panel(panelId) != null) { "Unknown panel $panelId" }
        activePanelId = panelId
        viewports.clearScene()
        framing = false
    }

    fun selectTool(tool: EditorTool) {
        selectedTool = tool
        framing = false
    }

    fun selectMode(newMode: EditorMode) {
        mode = newMode
        framing = false
        if (newMode == EditorMode.PANEL_FOCUS) {
            viewports.clearScene()
        }
    }

    fun toggleFraming() {
        if (mode == EditorMode.PANEL_FOCUS) {
            framing = !framing
            selectedTool = EditorTool.PEN
        }
    }

    fun setInkColor(colorArgb: Int) {
        inkColorArgb = colorArgb
    }

    fun setInkSize(sizePt: Float) {
        require(sizePt > 0f) { "Ink size must be positive" }
        inkSizePt = sizePt
    }

    fun frameScene(rect: RectPt) {
        if (mode != EditorMode.PANEL_FOCUS) return
        val panel = activePanel ?: return
        val scale = min(panel.frame.width / rect.width, panel.frame.height / rect.height)
        val originX = rect.centerX - panel.frame.width / (2f * scale)
        val originY = rect.centerY - panel.frame.height / (2f * scale)
        updatePanel(panel) {
            it.copy(scene = it.scene.copy(view = SceneView(originX, originY, scale)))
        }
        framing = false
    }

    fun updatePanel(panel: Panel, transform: (Panel) -> Panel) {
        val updated = transform(panel)
        if (updated == panel) return
        commit(UpdatePanel(page.id, panel, updated))
    }

    fun cloneActivePanel() {
        val source = activePanel ?: return
        val cloneId = nextCloneId++
        val copyId = PanelId("panel-copy-$cloneId")
        val maxZ = page.panels.maxOf { it.z }
        val maxReadingOrder = page.panels.maxOf { it.readingOrder }
        val frame = source.frame.translated(CLONE_OFFSET_PT, CLONE_OFFSET_PT).let { shifted ->
            RectPt(
                x = shifted.x.coerceAtMost(page.spec.widthPt - shifted.width),
                y = shifted.y.coerceAtMost(page.spec.heightPt - shifted.height),
                width = shifted.width,
                height = shifted.height
            )
        }
        val copy = source.copy(
            id = copyId,
            frame = frame,
            z = maxZ + 1,
            readingOrder = maxReadingOrder + 1,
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
        commit(AddPanel(page.id, copy))
        activePanelId = copyId
        viewports.clearScene()
        mode = EditorMode.PANEL_FOCUS
        framing = false
    }

    private fun cloneItem(item: SceneItem, cloneId: Int): SceneItem {
        val copyId = ItemId("${item.id.value}-copy-$cloneId")
        return when (item) {
            is InkStroke -> item.copy(id = copyId)
            is ScaffoldBlock -> item.copy(id = copyId)
        }
    }

    private fun nextStrokeNumber(restored: ComicProject): Int = restored.pages
        .flatMap { it.panels }
        .flatMap { it.scene.layers }
        .flatMap { it.items }
        .filterIsInstance<InkStroke>()
        .mapNotNull { it.id.value.removePrefix("stroke-").toIntOrNull() }
        .maxOrNull()
        ?.plus(1)
        ?: 0

    fun eraseInk(panelId: PanelId, points: List<Point>, radiusPt: Float = DEFAULT_ERASER_RADIUS_PT) {
        if (points.isEmpty()) return
        require(radiusPt.isFinite() && radiusPt >= 0f) { "Eraser radius must be finite and non-negative" }
        val panel = requireNotNull(page.panel(panelId)) { "Unknown panel $panelId" }
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK)) {
            "Panel $panelId has no ink layer"
        }
        val erased = if (panel.locked || layer.locked) {
            emptyList()
        } else {
            layer.items.filterIsInstance<InkStroke>().filter { stroke ->
                !stroke.locked && points.any { point -> stroke.bounds.expanded(radiusPt).contains(point) }
            }
        }
        if (erased.isNotEmpty()) {
            val edits = erased.map { stroke ->
                RemoveSceneItem(page.id, panelId, layer.id, stroke)
            }
            val edit: PageEdit = if (edits.size == 1) edits.single() else CompositeEdit(page.id, edits)
            commit(edit)
        }
    }

    fun toggleGuides() {
        showGuides = !showGuides
    }

    fun addInk(panelId: PanelId, strokes: List<NewInkStroke>) {
        if (strokes.isEmpty()) return
        val panel = requireNotNull(page.panel(panelId)) { "Unknown panel $panelId" }
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK)) {
            "Panel $panelId has no ink layer"
        }
        val firstZ = (layer.items.maxOfOrNull { it.z } ?: -1) + 1
        val edits = strokes.mapIndexed { index, newStroke ->
            val ink = InkStroke(
                id = ItemId("stroke-${nextStrokeId++}"),
                z = firstZ + index,
                bounds = InkAdapter.boundsOf(newStroke),
                input = newStroke.input,
                brush = newStroke.brush,
                createdAt = Instant.now()
            )
            AddSceneItem(
                pageId = page.id,
                panelId = panelId,
                layerId = layer.id,
                item = ink
            )
        }
        val edit: PageEdit = if (edits.size == 1) edits.single() else CompositeEdit(page.id, edits)
        commit(edit)
    }

    fun restoreProject(restored: ComicProject) {
        require(restored.pages.isNotEmpty()) { "A project must have at least one page" }
        project = restored
        history = ProjectHistory(restored)
        activePanelId = restored.pages.first().panels.first().id
        viewports.clearScene()
        mode = EditorMode.PANEL_FOCUS
        framing = false
        nextStrokeId = nextStrokeNumber(restored)
        nextCloneId = 0
        syncHistoryState()
    }

    fun undo() {
        if (history.undo() != null) {
            project = history.current
            syncHistoryState()
        }
    }

    fun redo() {
        if (history.redo() != null) {
            project = history.current
            syncHistoryState()
        }
    }

    private fun syncHistoryState() {
        canUndo = history.canUndo
        canRedo = history.canRedo
    }

    private fun commit(edit: PageEdit) {
        history.execute(EditPage(project.id, page.id, edit))
        project = history.current
        syncHistoryState()
    }

    companion object {
        const val DEFAULT_ERASER_RADIUS_PT = 10f
        private const val CLONE_OFFSET_PT = 16f
    }
}
