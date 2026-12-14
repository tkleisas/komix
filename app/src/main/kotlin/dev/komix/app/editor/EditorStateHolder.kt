package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.komix.app.ink.InkAdapter
import dev.komix.core.model.AddPageLayer
import dev.komix.core.model.AddPageSceneItem
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.BookId
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.BubbleResizeCorner
import dev.komix.core.model.BubbleTail
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.CompositeEdit
import dev.komix.core.model.CustomPose
import dev.komix.core.model.EditPage
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.NewInkStroke
import dev.komix.core.model.PageBackground
import dev.komix.core.model.PageEdit
import dev.komix.core.model.PageId
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.PaperTexture
import dev.komix.core.model.Point
import dev.komix.core.model.ProjectHistory
import dev.komix.core.model.RectPt
import dev.komix.core.model.ReferenceImageBlock
import dev.komix.core.model.RemoveSceneItem
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldTransform
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.SceneView
import dev.komix.core.model.TextRun
import dev.komix.core.model.ToneFill
import dev.komix.core.model.UpdatePageBackground
import dev.komix.core.model.UpdatePageSceneItem
import dev.komix.core.model.UpdatePanel
import dev.komix.core.model.UpdateProjectSettings
import dev.komix.render.BucketMasker
import dev.komix.scaffold.MannequinIK
import dev.komix.scaffold.MannequinScaffold
import dev.komix.scaffold.ScaffoldEngine
import java.time.Instant
import kotlin.math.min

enum class EditorTool {
    PEN,
    ERASER,
    LASSO,
    BUCKET,
    LASSO_FILL,
    EYEDROPPER,
    SELECT
}

enum class EditorMode {
    PAGE_LAYOUT,
    PANEL_FOCUS
}

enum class SaveState {
    SAVED,
    UNSAVED,
    SAVING,
    FAILED
}

/** Compose-facing editor state around the pure, project-level [ProjectHistory]. */
@Suppress("TooManyFunctions", "LargeClass")
class EditorStateHolder(initialProject: ComicProject) {
    constructor(initialPage: ComicPage) : this(
        ComicProject(
            id = initialPage.projectId,
            title = "Komix",
            pages = listOf(initialPage)
        )
    )

    private var history = ProjectHistory(initialProject)
    private var nextStrokeId = nextStrokeNumber(initialProject)
    private var nextPageBubbleId = 0
    private var nextPageLayerId = 0
    private var nextCustomPoseId = 0

    var activeBookId: BookId by mutableStateOf(initialProject.structuredBooks().first().id)
        private set

    var activePageId: PageId by mutableStateOf(initialProject.pages.first().id)
        private set

    val viewports = EditorViewportState()

    var project: ComicProject by mutableStateOf(initialProject)
        private set

    val page: ComicPage
        get() = project.page(activePageId) ?: project.pages.first()

    val activeBook
        get() = project.structuredBooks().firstOrNull { it.id == activeBookId }
            ?: project.structuredBooks().first()

    val cameraTour: CameraTour
        get() = project.settings.cameraTour ?: CameraTour.autoForPages(project.pages)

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

    var saveState: SaveState by mutableStateOf(SaveState.SAVED)
        private set

    var selectedStrokeIds: Set<ItemId> by mutableStateOf(emptySet())
        private set

    var selectedBubble: BubbleSelection? by mutableStateOf(null)
        private set

    var selectedScaffold: ScaffoldSelection? by mutableStateOf(null)
        private set

    var selectedReference: ReferenceSelection? by mutableStateOf(null)
        private set

    val selectionBounds: RectPt?
        get() = lasso.selectionBounds()

    val constructionBounds: RectPt?
        get() = selectedReferenceItem()?.bounds ?: selectedScaffoldItem()?.bounds

    val activePanel: Panel?
        get() = page.panel(activePanelId) ?: page.panels.firstOrNull()

    val lasso = InkSelectionController(
        page = { page },
        activePanel = { activePanel },
        selectedIds = { selectedStrokeIds },
        setSelection = { selectedStrokeIds = it },
        nextItemId = { nextInkItemId() },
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

    val bookManager = BookController(
        project = { project },
        commit = { edit -> commitProject(edit) },
        onCreated = { bookId, pageId ->
            activeBookId = bookId
            selectPage(pageId)
        }
    )

    val referenceImages = ReferenceImageController(
        page = { page },
        activePanel = { activePanel },
        commit = { edit -> commit(edit) },
        onAdded = { image ->
            val layer = requireNotNull(activePanel?.scene?.layerOfKind(LayerKind.GUIDES))
            selectedReference = ReferenceSelection(image.id, layer.id, activePanelId)
        }
    )

    fun saveCustomPose(name: String, spec: ScaffoldSpec.Mannequin3D) {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Custom pose name must not be blank" }
        val settings = project.settings
        var id: String
        do {
            id = "custom-pose-${nextCustomPoseId++}"
        } while (settings.customPoses.any { it.id == id })
        val pose = CustomPose(
            id = id,
            name = trimmed,
            pose = spec.pose,
            bodyType = spec.bodyType,
            heightHeadUnits = spec.heightHeadUnits,
            jointAdjustments = spec.jointAdjustments
        )
        commitSettings(settings.copy(customPoses = settings.customPoses + pose))
    }

    fun renameCustomPose(id: String, name: String) {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Custom pose name must not be blank" }
        val settings = project.settings
        if (settings.customPoses.none { it.id == id }) return
        commitSettings(
            settings.copy(
                customPoses = settings.customPoses.map {
                    if (it.id == id) it.copy(name = trimmed) else it
                }
            )
        )
    }

    fun deleteCustomPose(id: String) {
        val settings = project.settings
        if (settings.customPoses.none { it.id == id }) return
        commitSettings(
            settings.copy(customPoses = settings.customPoses.filterNot { it.id == id })
        )
    }

    fun setPagePaper(texture: PaperTexture, grainStrength: Float) {
        val old = page.background
        val updated = when (old) {
            is PageBackground.Paper -> old.copy(texture = texture, grainStrength = grainStrength)

            PageBackground.Transparent -> PageBackground.Paper(
                texture = texture,
                grainStrength = grainStrength
            )
        }
        if (updated == old) return
        commit(UpdatePageBackground(page.id, old, updated))
    }

    fun setCameraTour(tour: CameraTour) {
        val old = project.settings
        val updated = old.copy(cameraTour = tour)
        if (updated == old) return
        commitProject(UpdateProjectSettings(project.id, old, updated))
    }

    fun selectBook(bookId: BookId) {
        val book = project.structuredBooks().firstOrNull { it.id == bookId }
        requireNotNull(book) { "Unknown book $bookId" }
        val target = book.stories.flatMap { it.pageIds }.firstNotNullOfOrNull(project::page)
            ?: project.pages.first()
        activeBookId = book.id
        selectPage(target.id)
    }

    fun selectPage(pageId: PageId) {
        val target = requireNotNull(project.page(pageId)) { "Unknown page $pageId" }
        activePageId = target.id
        activeBookId = project.bookForPage(target.id)?.id ?: activeBookId
        activePanelId = target.panels.first().id
        viewports.clearScene()
        framing = false
        clearSelection()
        selectedBubble = null
        selectedScaffold = null
        selectedReference = null
    }

    fun selectPanel(panelId: PanelId) {
        require(page.panel(panelId) != null) { "Unknown panel $panelId" }
        activePanelId = panelId
        viewports.clearScene()
        framing = false
        clearSelection()
        selectedBubble = null
        selectedScaffold = null
        selectedReference = null
    }

    fun selectTool(tool: EditorTool) {
        selectedTool = tool
        framing = false
        if (tool != EditorTool.LASSO) clearSelection()
        if (tool != EditorTool.SELECT) {
            selectedBubble = null
            selectedScaffold = null
            selectedReference = null
            selectedReference = null
        }
    }

    fun clearSelection() {
        selectedStrokeIds = emptySet()
    }

    fun rotateSelection(degrees: Float) {
        lasso.rotateSelection(degrees)
    }

    fun moveSelectionToPanel(panelId: PanelId) {
        val target = page.panel(panelId) ?: return
        val moved = lasso.moveSelectionTo(target)
        if (moved.isEmpty()) return
        activePanelId = target.id
        viewports.clearScene()
        framing = false
        selectedBubble = null
        selectedScaffold = null
        selectedReference = null
        selectedStrokeIds = moved
    }

    fun selectMode(newMode: EditorMode) {
        mode = newMode
        framing = false
        selectedBubble = null
        selectedScaffold = null
        selectedReference = null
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
                id = nextInkItemId(),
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

    fun addPageBubble(kind: BubbleKind, text: String, runs: List<TextRun> = emptyList()) {
        val currentPage = page
        val existing = currentPage.pageLayerOfKind(LayerKind.LETTERING)
        val layer = existing ?: SceneLayer(
            id = LayerId("page-lettering-${nextPageLayerId++}"),
            name = "Page lettering",
            kind = LayerKind.LETTERING,
            z = (currentPage.pageLayers.maxOfOrNull { it.z } ?: -1) + 1
        )
        val width = min(currentPage.spec.widthPt * PAGE_BUBBLE_WIDTH_FRACTION, PAGE_BUBBLE_MAX_WIDTH_PT)
        val height = min(currentPage.spec.heightPt * PAGE_BUBBLE_HEIGHT_FRACTION, PAGE_BUBBLE_MAX_HEIGHT_PT)
        val bounds = RectPt(
            x = (currentPage.spec.widthPt - width) / 2f,
            y = (currentPage.spec.heightPt - height) / 2f,
            width = width,
            height = height
        )
        val bubble = BubbleBlock(
            id = nextPageBubbleId(layer),
            z = (layer.items.maxOfOrNull { it.z } ?: -1) + 1,
            bounds = bounds,
            kind = kind,
            text = text,
            runs = runs,
            tail = if (kind == BubbleKind.CAPTION || kind == BubbleKind.BURST) {
                null
            } else {
                BubbleTail(
                    anchor = Point(
                        bounds.x + width * PAGE_TAIL_X_FRACTION,
                        bounds.bottom + height * PAGE_TAIL_Y_FRACTION
                    )
                )
            }
        )
        val edits = buildList {
            if (existing == null) add(AddPageLayer(currentPage.id, layer))
            add(AddPageSceneItem(currentPage.id, layer.id, bubble))
        }
        commit(if (edits.size == 1) edits.single() else CompositeEdit(currentPage.id, edits))
    }

    fun selectBubbleAtScene(scenePoint: Point) {
        val panel = activePanel ?: return
        val layer = panel.scene.layerOfKind(LayerKind.LETTERING)
        val bubble = layer?.items
            ?.filterIsInstance<BubbleBlock>()
            ?.sortedByDescending { it.z }
            ?.firstOrNull { it.bounds.contains(scenePoint) }
        selectedReference = null
        selectedBubble = bubble?.let {
            BubbleSelection(itemId = it.id, layerId = layer.id, panelId = panel.id)
        }
    }

    fun selectBubbleAtPage(pagePoint: Point) {
        val bubble = page.pageLayers
            .sortedByDescending { it.z }
            .firstNotNullOfOrNull { layer ->
                layer.items
                    .filterIsInstance<BubbleBlock>()
                    .sortedByDescending { it.z }
                    .firstOrNull { it.bounds.contains(pagePoint) }
                    ?.let { it to layer.id }
            }
        selectedReference = null
        selectedBubble = bubble?.let { BubbleSelection(it.first.id, it.second, panelId = null) }
    }

    fun selectScaffoldAtScene(scenePoint: Point) {
        val panel = activePanel ?: return
        val block = panel.scene.layerOfKind(LayerKind.GUIDES)?.items
            ?.filterIsInstance<ScaffoldBlock>()
            ?.sortedByDescending { it.z }
            ?.firstOrNull { it.bounds.contains(scenePoint) }
        selectedBubble = null
        selectedScaffold = block?.let {
            ScaffoldSelection(
                itemId = it.id,
                layerId = requireNotNull(panel.scene.layerOfKind(LayerKind.GUIDES)).id,
                panelId = panel.id
            )
        }
    }

    fun selectReferenceAtScene(scenePoint: Point) {
        val panel = activePanel ?: return
        val layer = panel.scene.layerOfKind(LayerKind.GUIDES)
        val image = layer?.items
            ?.filterIsInstance<ReferenceImageBlock>()
            ?.sortedByDescending { it.z }
            ?.firstOrNull { it.bounds.contains(scenePoint) }
        selectedBubble = null
        selectedScaffold = null
        selectedReference = null
        selectedReference = image?.let { ReferenceSelection(it.id, layer.id, panel.id) }
    }

    fun selectedReferenceItem(): ReferenceImageBlock? {
        val selection = selectedReference ?: return null
        val layer = page.panel(selection.panelId)?.scene?.layer(selection.layerId)
        return layer?.item(selection.itemId) as? ReferenceImageBlock
    }

    fun setSelectedReferenceOpacity(opacity: Float) {
        val image = selectedReferenceItem() ?: return
        referenceImages.update(image, image.copy(opacity = opacity))
    }

    fun deleteSelectedReference() {
        val selection = selectedReference ?: return
        val image = selectedReferenceItem() ?: return
        commit(RemoveSceneItem(page.id, selection.panelId, selection.layerId, image))
        selectedReference = null
    }

    fun selectedScaffoldItem(): ScaffoldBlock? {
        val selection = selectedScaffold ?: return null
        return page.panel(selection.panelId)
            ?.scene
            ?.layer(selection.layerId)
            ?.item(selection.itemId) as? ScaffoldBlock
    }

    fun selectedMannequinHandles(): List<Pair<MannequinJoint, Point>> {
        val block = selectedScaffoldItem()
        val spec = block?.spec as? ScaffoldSpec.Mannequin3D
        if (block == null || spec == null || block.locked) return emptyList()
        val display = MannequinScaffold.build(spec)
        return MannequinScaffold.jointHandles(spec).map { handle ->
            handle.joint to display.mapPoint(handle.point, block.transform)
        }
    }

    @Suppress("ReturnCount") // Guard clauses keep the IK mutation path explicit.
    fun dragSelectedMannequin(joint: MannequinJoint, targetScenePoint: Point) {
        val selection = selectedScaffold ?: return
        val block = selectedScaffoldItem() ?: return
        val spec = block.spec as? ScaffoldSpec.Mannequin3D ?: return
        if (block.locked) return
        val display = MannequinScaffold.build(spec)
        val target = display.unmapPoint(targetScenePoint, block.transform)
        val solved = MannequinIK.solve(spec, joint, target)
        val updated = block.copy(spec = spec.copy(jointAdjustments = solved))
        val panel = page.panel(selection.panelId)
        val layer = panel?.scene?.layer(selection.layerId)
        if (panel == null || layer == null) return
        commit(
            UpdatePanel(
                page.id,
                panel,
                panel.withLayerItems(
                    layer.id,
                    layer.items.map { if (it.id == block.id) updated else it }
                )
            )
        )
    }

    @Suppress("ReturnCount") // Guard clauses keep the joint mutation path explicit.
    fun adjustSelectedMannequin(joint: MannequinJoint, deltaDegrees: Float) {
        val selection = selectedScaffold ?: return
        val block = selectedScaffoldItem() ?: return
        val spec = block.spec as? ScaffoldSpec.Mannequin3D ?: return
        if (block.locked) return
        val adjusted = (spec.jointAdjustments[joint] ?: 0f) + deltaDegrees
        val clamped = adjusted.coerceIn(
            -ScaffoldSpec.Mannequin3D.MAX_JOINT_ADJUSTMENT,
            ScaffoldSpec.Mannequin3D.MAX_JOINT_ADJUSTMENT
        )
        val updated = block.copy(
            spec = spec.copy(
                jointAdjustments = spec.jointAdjustments + (joint to clamped)
            )
        )
        val panel = page.panel(selection.panelId)
        val layer = panel?.scene?.layer(selection.layerId)
        if (panel == null || layer == null) return
        commit(
            UpdatePanel(
                page.id,
                panel,
                panel.withLayerItems(
                    layer.id,
                    layer.items.map { if (it.id == block.id) updated else it }
                )
            )
        )
    }

    fun moveSelectedConstruction(dx: Float, dy: Float) {
        require(dx.isFinite() && dy.isFinite()) { "Construction movement must be finite" }
        selectedReferenceItem()?.takeUnless { it.locked }?.let { image ->
            referenceImages.update(image, image.copy(bounds = image.bounds.translated(dx, dy)))
        }
        mutateSelectedScaffold { it.copy(xPt = it.xPt + dx, yPt = it.yPt + dy) }
    }

    fun resizeSelectedConstruction(factor: Float) {
        if (!factor.isFinite() || factor <= 0f) return
        selectedReferenceItem()?.takeUnless { it.locked }?.let { image ->
            referenceImages.update(image, image.copy(bounds = image.bounds.scaledAroundCenter(factor)))
        }
        mutateSelectedScaffold {
            it.copy(scale = (it.scale * factor).coerceIn(MIN_CONSTRUCTION_SCALE, MAX_CONSTRUCTION_SCALE))
        }
    }

    fun rotateSelectedConstruction(deltaDegrees: Float) {
        if (!deltaDegrees.isFinite()) return
        selectedReferenceItem()?.takeUnless { it.locked }?.let { image ->
            referenceImages.update(image, image.copy(rotationDegrees = image.rotationDegrees + deltaDegrees))
        }
        mutateSelectedScaffold { it.copy(rotationDegrees = it.rotationDegrees + deltaDegrees) }
    }

    private fun mutateSelectedScaffold(change: (ScaffoldTransform) -> ScaffoldTransform) {
        val selection = selectedScaffold
        val block = selectedScaffoldItem()
        if (selection == null || block == null || block.locked) return
        val updated = block.withTransform(change(block.transform))
        updateScaffold(selection, updated)
    }

    fun updateSelectedScaffold(transform: ScaffoldTransform, locked: Boolean) {
        val selection = selectedScaffold
        val block = selectedScaffoldItem()
        if (selection == null || block == null) return
        if (block.transform == transform && block.locked == locked) return
        updateScaffold(selection, block.withTransform(transform).copy(locked = locked))
    }

    fun deleteSelectedScaffold() {
        val selection = selectedScaffold
        val block = selectedScaffoldItem()
        if (selection == null || block == null) return
        commit(RemoveSceneItem(page.id, selection.panelId, selection.layerId, block))
        selectedScaffold = null
        selectedReference = null
    }

    private fun updateScaffold(selection: ScaffoldSelection, updated: ScaffoldBlock) {
        val panel = page.panel(selection.panelId) ?: return
        val layer = panel.scene.layer(selection.layerId) ?: return
        commit(
            UpdatePanel(
                page.id,
                panel,
                panel.withLayerItems(
                    layer.id,
                    layer.items.map { if (it.id == updated.id) updated else it }
                )
            )
        )
    }

    fun selectedBubbleItem(): BubbleBlock? {
        val selection = selectedBubble ?: return null
        val layer = if (selection.panelId != null) {
            page.panel(selection.panelId)?.scene?.layer(selection.layerId)
        } else {
            page.pageLayer(selection.layerId)
        }
        return layer?.item(selection.itemId) as? BubbleBlock
    }

    fun selectedBubbleTailPoint(): Point? = selectedBubbleItem()?.tail?.anchor

    fun isNearSelectedTail(point: Point, radiusPt: Float): Boolean {
        val anchor = selectedBubbleTailPoint() ?: return false
        val dx = point.x - anchor.x
        val dy = point.y - anchor.y
        return dx * dx + dy * dy <= radiusPt * radiusPt
    }

    fun resizeSelectedBubble(corner: BubbleResizeCorner, dx: Float, dy: Float) {
        val selection = selectedBubble
        val bubble = selectedBubbleItem()
        if (selection == null || bubble == null) return
        if (dx == 0f && dy == 0f) return
        updateBubble(selection, bubble, bubble.resized(corner, dx, dy))
    }

    fun updateSelectedBubbleText(text: String, bold: Boolean, italic: Boolean) {
        val selection = selectedBubble
        val bubble = selectedBubbleItem()
        if (selection == null || bubble == null) return
        val runs = if (text.isBlank()) {
            emptyList()
        } else {
            listOf(TextRun(text = text, bold = bold, italic = italic))
        }
        if (bubble.text == text && bubble.runs == runs) return
        updateBubble(selection, bubble, bubble.copy(text = text, runs = runs))
    }

    fun moveSelectedBubble(dx: Float, dy: Float) {
        val selection = selectedBubble
        val bubble = selectedBubbleItem()
        if (selection == null || bubble == null) return
        if (dx == 0f && dy == 0f) return
        val moved = bubble.copy(
            bounds = bubble.bounds.translated(dx, dy),
            tail = bubble.tail?.let {
                it.copy(anchor = it.anchor.copy(x = it.anchor.x + dx, y = it.anchor.y + dy))
            }
        )
        updateBubble(selection, bubble, moved)
    }

    fun moveSelectedBubbleTail(anchor: Point) {
        val selection = selectedBubble
        val bubble = selectedBubbleItem()
        if (selection == null || bubble == null || bubble.tail?.anchor == anchor) return
        updateBubble(selection, bubble, bubble.copy(tail = bubble.tail?.copy(anchor = anchor)))
    }

    private fun updateBubble(selection: BubbleSelection, old: BubbleBlock, new: BubbleBlock) {
        if (selection.panelId != null) {
            val panel = page.panel(selection.panelId) ?: return
            val layer = panel.scene.layer(selection.layerId) ?: return
            val updatedPanel = panel.withLayerItems(
                layer.id,
                layer.items.map { if (it.id == old.id) new else it }
            )
            commit(UpdatePanel(page.id, panel, updatedPanel))
        } else {
            commit(UpdatePageSceneItem(page.id, selection.layerId, old, new))
        }
    }

    fun restoreProject(restored: ComicProject) {
        require(restored.pages.isNotEmpty()) { "A project must have at least one page" }
        project = restored
        history = ProjectHistory(restored)
        activeBookId = restored.structuredBooks().first().id
        activePageId = restored.pages.first().id
        activePanelId = restored.pages.first().panels.first().id
        viewports.clearScene()
        mode = EditorMode.PANEL_FOCUS
        framing = false
        nextStrokeId = nextStrokeNumber(restored)
        saveState = SaveState.SAVED
        syncHistoryState()
    }

    fun undo() {
        if (history.undo() != null) {
            project = history.current
            ensureActiveLocation()
            clearSelection()
            selectedBubble = null
            selectedScaffold = null
            selectedReference = null
            saveState = SaveState.UNSAVED
            syncHistoryState()
        }
    }

    fun redo() {
        if (history.redo() != null) {
            project = history.current
            ensureActiveLocation()
            selectedBubble = null
            selectedScaffold = null
            selectedReference = null
            saveState = SaveState.UNSAVED
            syncHistoryState()
        }
    }

    fun markSaving() {
        if (saveState != SaveState.FAILED) saveState = SaveState.SAVING
    }

    fun markSaved() {
        saveState = SaveState.SAVED
    }

    fun markSaveFailed() {
        saveState = SaveState.FAILED
    }

    private fun ensureActiveLocation() {
        val currentPage = project.page(activePageId) ?: project.pages.first()
        activePageId = currentPage.id
        activeBookId = project.bookForPage(currentPage.id)?.id ?: project.structuredBooks().first().id
        if (currentPage.panel(activePanelId) == null) {
            activePanelId = currentPage.panels.first().id
        }
        viewports.clearScene()
    }

    private fun syncHistoryState() {
        canUndo = history.canUndo
        canRedo = history.canRedo
    }

    internal fun nextInkItemId(): ItemId = ItemId("stroke-${nextStrokeId++}")

    private fun nextPageBubbleId(layer: SceneLayer): ItemId {
        var candidate: ItemId
        do {
            candidate = ItemId("page-bubble-${nextPageBubbleId++}")
        } while (layer.items.any { it.id == candidate })
        return candidate
    }

    private companion object {
        const val DEFAULT_FILL_COLOR = 0xFF1A1A1A.toInt()
        const val PAGE_BUBBLE_WIDTH_FRACTION = 0.62f
        const val PAGE_BUBBLE_HEIGHT_FRACTION = 0.1f
        const val PAGE_BUBBLE_MAX_WIDTH_PT = 300f
        const val PAGE_BUBBLE_MAX_HEIGHT_PT = 80f
        const val PAGE_TAIL_X_FRACTION = 0.3f
        const val PAGE_TAIL_Y_FRACTION = 0.4f
        const val MIN_CONSTRUCTION_SCALE = 0.05f
        const val MAX_CONSTRUCTION_SCALE = 20f
    }

    data class BubbleSelection(val itemId: ItemId, val layerId: LayerId, val panelId: PanelId?)

    data class ScaffoldSelection(val itemId: ItemId, val layerId: LayerId, val panelId: PanelId)

    data class ReferenceSelection(val itemId: ItemId, val layerId: LayerId, val panelId: PanelId)

    private fun commit(edit: PageEdit) {
        commitProject(EditPage(project.id, page.id, edit))
    }

    private fun commitProject(edit: dev.komix.core.model.ProjectEdit) {
        history.execute(edit)
        project = history.current
        saveState = SaveState.UNSAVED
        syncHistoryState()
    }

    private fun commitSettings(updated: dev.komix.core.model.ProjectSettings) {
        val old = project.settings
        if (updated == old) return
        commitProject(UpdateProjectSettings(project.id, old, updated))
    }
}

private const val MIN_CONSTRUCTION_EXTENT_PT = 0.01f

private fun RectPt.scaledAroundCenter(factor: Float): RectPt {
    val width = (width * factor).coerceAtLeast(MIN_CONSTRUCTION_EXTENT_PT)
    val height = (height * factor).coerceAtLeast(MIN_CONSTRUCTION_EXTENT_PT)
    return RectPt(centerX - width / 2f, centerY - height / 2f, width, height)
}

private fun ScaffoldBlock.withTransform(newTransform: ScaffoldTransform): ScaffoldBlock {
    val scaled = bounds.scaledAroundCenter(newTransform.scale / transform.scale)
    val newBounds = RectPt(
        x = newTransform.xPt - scaled.width / 2f,
        y = newTransform.yPt - scaled.height / 2f,
        width = scaled.width,
        height = scaled.height
    )
    return copy(bounds = newBounds, transform = newTransform)
}
