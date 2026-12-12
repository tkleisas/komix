package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.komix.app.ink.InkAdapter
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.CompositeEdit
import dev.komix.core.model.EditPage
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.NewInkStroke
import dev.komix.core.model.PageEdit
import dev.komix.core.model.PageSpec
import dev.komix.core.model.PageViewport
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.Point
import dev.komix.core.model.ProjectHistory
import dev.komix.core.model.RemoveSceneItem
import java.time.Instant

enum class EditorTool {
    PEN,
    ERASER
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

    private val history = ProjectHistory(initialProject)
    private var nextStrokeId = 0
    private var fitScale = 1f

    var project: ComicProject by mutableStateOf(initialProject)
        private set

    val page: ComicPage
        get() = project.pages.first()

    var activePanelId: PanelId by mutableStateOf(initialProject.pages.first().panels.first().id)
        private set

    var selectedTool: EditorTool by mutableStateOf(EditorTool.PEN)
        private set

    var viewport: PageViewport? by mutableStateOf(null)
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
    }

    fun selectTool(tool: EditorTool) {
        selectedTool = tool
    }

    fun fitViewport(spec: PageSpec, widthPx: Float, heightPx: Float, paddingPx: Float) {
        val fitted = PageViewport.fit(spec, widthPx, heightPx, paddingPx)
        fitScale = fitted.scale
        viewport = fitted
    }

    fun transformViewport(focus: Point, zoomFactor: Float, pan: Point) {
        val current = viewport ?: return
        viewport = current.zoomAndPan(
            focus = focus,
            zoomFactor = zoomFactor,
            pan = pan,
            minScale = fitScale,
            maxScale = fitScale * MAX_VIEWPORT_ZOOM
        )
    }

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
        private const val MAX_VIEWPORT_ZOOM = 8f
    }
}
