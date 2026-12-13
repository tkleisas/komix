package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.komix.app.ink.InkAdapter
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.CompositeEdit
import dev.komix.core.model.EditPage
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.NewInkStroke
import dev.komix.core.model.PageEdit
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.Point
import dev.komix.core.model.ProjectHistory
import dev.komix.core.model.RectPt
import dev.komix.core.model.SceneView
import dev.komix.core.model.ToneFill
import dev.komix.render.BucketMasker
import java.time.Instant
import kotlin.math.min

enum class EditorTool {
    PEN,
    ERASER,
    LASSO,
    BUCKET,
    LASSO_FILL,
    EYEDROPPER
}

enum class EditorMode {
    PAGE_LAYOUT,
    PANEL_FOCUS
}

/** Compose-facing editor state around the pure, project-level [ProjectHistory]. */
@Suppress("TooManyFunctions")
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

    var traceMode: Boolean by mutableStateOf(false)
        private set

    var selectedTool: EditorTool by mutableStateOf(EditorTool.PEN)
        private set

    var fillColorArgb: Int by mutableStateOf(DEFAULT_FILL_COLOR)
        private set

    var fillExpandPt: Float by mutableStateOf(0f)
        private set

    var fillFeatherPt: Float by mutableStateOf(0f)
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

    var selectedStrokeIds: Set<ItemId> by mutableStateOf(emptySet())
        private set

    val selectionBounds: RectPt?
        get() = lasso.selectionBounds()

    val activePanel: Panel?
        get() = page.panel(activePanelId) ?: page.panels.firstOrNull()

    val lasso = InkSelectionController(
        page = { page },
        activePanel = { activePanel },
        selectedIds = { selectedStrokeIds },
        setSelection = { selectedStrokeIds = it },
        commit = { edit -> commit(edit) }
    )

    val panels = PanelCompositionController(
        page = { page },
        activePanel = { activePanel },
        commit = { edit -> commit(edit) },
        setActivePanel = { activePanelId = it },
        setMode = { mode = it },
        showGuides = { showGuides = true }
    )

    fun selectPanel(panelId: PanelId) {
        require(page.panel(panelId) != null) { "Unknown panel $panelId" }
        activePanelId = panelId
        viewports.clearScene()
        framing = false
        clearSelection()
    }

    fun selectTool(tool: EditorTool) {
        selectedTool = tool
        framing = false
        if (tool != EditorTool.LASSO) clearSelection()
    }

    fun clearSelection() {
        selectedStrokeIds = emptySet()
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

    fun toggleTraceMode() {
        traceMode = !traceMode
    }

    fun setInkColor(colorArgb: Int) {
        inkColorArgb = colorArgb
    }

    fun setFillColor(colorArgb: Int, expandPt: Float = 0f, featherPt: Float = 0f) {
        fillColorArgb = colorArgb
        fillExpandPt = expandPt
        fillFeatherPt = featherPt
    }

    fun fillBucket(scenePoint: Point) {
        val panel = activePanel ?: return
        val mask = BucketMasker.createMask(panel, scenePoint) ?: return
        panels.fillShape(mask, fillColorArgb, fillExpandPt, fillFeatherPt)
    }

    fun pickColor(scenePoint: Point): Int? {
        val panel = activePanel ?: return null
        val item = panel.scene.layers
            .sortedByDescending { it.z }
            .flatMap { it.items.sortedByDescending { item -> item.z } }
            .firstOrNull { it.bounds.contains(scenePoint) }
        val argb = when (item) {
            is ColorFill -> item.colorArgb
            is ToneFill -> item.tone.foregroundArgb
            else -> null
        }
        if (argb != null) fillColorArgb = argb
        return argb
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
        panels.updatePanel(panel) {
            it.copy(scene = it.scene.copy(view = SceneView(originX, originY, scale)))
        }
        framing = false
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
        syncHistoryState()
    }

    fun undo() {
        if (history.undo() != null) {
            project = history.current
            clearSelection()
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

    private companion object {
        const val DEFAULT_FILL_COLOR = 0xFF1A1A1A.toInt()
    }

    private fun commit(edit: PageEdit) {
        history.execute(EditPage(project.id, page.id, edit))
        project = history.current
        syncHistoryState()
    }
}
