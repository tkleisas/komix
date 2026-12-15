package dev.komix.app.editor

import dev.komix.app.data.SampleDocument
import dev.komix.core.model.Book
import dev.komix.core.model.BookId
import dev.komix.core.model.BorderStyle
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.BubbleResizeCorner
import dev.komix.core.model.CameraKeyframe
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.FillShape
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose
import dev.komix.core.model.PageBackground
import dev.komix.core.model.PageId
import dev.komix.core.model.PageLayoutPreset
import dev.komix.core.model.PageSpec
import dev.komix.core.model.PaperTexture
import dev.komix.core.model.Point
import dev.komix.core.model.ProjectId
import dev.komix.core.model.RectPt
import dev.komix.core.model.ReferenceImageBlock
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldTransform
import dev.komix.core.model.Story
import dev.komix.core.model.StoryId
import dev.komix.core.model.StrokePayload
import dev.komix.core.model.TextRun
import dev.komix.core.model.ToneFill
import dev.komix.core.model.ToneSpec
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

@Suppress("LargeClass")
class EditorStateHolderTest {
    @Test
    fun `tool selection switches between pen and eraser`() {
        val editor = EditorStateHolder(SampleDocument.create())

        assertEquals(EditorTool.PEN, editor.selectedTool)
        editor.selectTool(EditorTool.ERASER)
        assertEquals(EditorTool.ERASER, editor.selectedTool)
        listOf(
            EditorTool.LASSO,
            EditorTool.BUCKET,
            EditorTool.LASSO_FILL,
            EditorTool.EYEDROPPER,
            EditorTool.SELECT,
            EditorTool.PEN
        ).forEach { tool ->
            editor.selectTool(tool)
            assertEquals(tool, editor.selectedTool)
        }
    }

    @Test
    fun `viewport transform keeps focus aligned and applies pan`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.viewports.fitPage(PageSpec(100f, 100f), widthPx = 200f, heightPx = 200f, paddingPx = 0f)
        val focus = Point(80f, 60f)

        editor.viewports.transformPage(focus, zoomFactor = 2f, pan = Point(5f, -3f))

        val transformed = assertNotNull(editor.viewports.pageViewport)
        assertEquals(4f, transformed.scale)
        val focusedPagePoint = transformed.screenToPage(focus)
        assertEquals(38.75f, focusedPagePoint.x, 0.0001f)
        assertEquals(30.75f, focusedPagePoint.y, 0.0001f)
        val originPagePoint = transformed.screenToPage(Point.Zero)
        assertEquals(18.75f, originPagePoint.x, 0.0001f)
        assertEquals(15.75f, originPagePoint.y, 0.0001f)
    }

    @Test
    fun `erase gesture removes every intersected stroke as one undo step`() {
        val first = stroke("first", 0, RectPt(10f, 10f, 20f, 20f))
        val second = stroke("second", 1, RectPt(100f, 100f, 20f, 20f))
        val editor = EditorStateHolder(pageWithStrokes(first, second))
        val panelId = editor.page.panels.first().id

        editor.lasso.eraseInk(
            panelId = panelId,
            points = listOf(Point(15f, 15f), Point(105f, 105f)),
            radiusPt = 2f
        )

        assertTrue(inkItems(editor.page).isEmpty())
        assertTrue(editor.canUndo)
        editor.undo()
        assertEquals(setOf("first", "second"), inkItems(editor.page).map { it.id.value }.toSet())
        editor.redo()
        assertTrue(inkItems(editor.page).isEmpty())
    }

    @Test
    fun `eraser radius and locked strokes are respected`() {
        val locked = stroke("locked", 0, RectPt(10f, 10f, 20f, 20f), locked = true)
        val distant = stroke("distant", 1, RectPt(100f, 100f, 20f, 20f))
        val editor = EditorStateHolder(pageWithStrokes(locked, distant))
        val panelId = editor.page.panels.first().id

        editor.lasso.eraseInk(panelId, points = listOf(Point(15f, 15f), Point(50f, 50f)), radiusPt = 2f)

        assertEquals(setOf("locked", "distant"), inkItems(editor.page).map { it.id.value }.toSet())
        assertFalse(editor.canUndo)
    }

    @Test
    fun `framing a scene rect changes the panel viewport`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panel = requireNotNull(editor.activePanel)

        editor.frameScene(RectPt(10f, 10f, 100f, 80f))

        val updated = requireNotNull(editor.page.panel(panel.id))
        assertTrue(updated.scene.view.scale > 1f)
        assertEquals(10f, updated.scene.view.originYpt, 0.1f)
        assertFalse(editor.framing)
    }

    @Test
    fun `cloning a panel creates independent scene ids and a new reading order`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val original = requireNotNull(editor.activePanel)

        editor.panels.cloneActivePanel()

        assertEquals(3, editor.page.panels.size)
        assertTrue(editor.activePanelId != original.id)
        val cloned = requireNotNull(editor.activePanel)
        assertEquals(original.scene.layers.size, cloned.scene.layers.size)
        assertTrue(original.scene.layers.map { it.id }.none { it in cloned.scene.layers.map { l -> l.id } })
        assertTrue(original.id != cloned.id)
        assertTrue(editor.canUndo)
    }

    @Test
    fun `tool palette state switches modes and ink properties`() {
        val editor = EditorStateHolder(SampleDocument.create())

        assertEquals(EditorMode.PANEL_FOCUS, editor.mode)
        editor.selectMode(EditorMode.PAGE_LAYOUT)
        assertEquals(EditorMode.PAGE_LAYOUT, editor.mode)
        editor.toggleFraming()
        assertFalse(editor.framing)

        editor.setInkColor(0xFFC62828.toInt())
        editor.setInkSize(4f)
        assertEquals(0xFFC62828.toInt(), editor.inkColorArgb)
        assertEquals(4f, editor.inkSizePt)

        editor.toggleTraceMode()
        assertTrue(editor.traceMode)
        editor.toggleTraceMode()
        assertFalse(editor.traceMode)
    }

    @Test
    fun `panels can be added removed and moved as undoable edits`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val originalId = editor.activePanelId
        editor.selectMode(EditorMode.PAGE_LAYOUT)

        editor.panels.addPanel()
        assertEquals(3, editor.page.panels.size)
        assertTrue(editor.canUndo)
        editor.undo()
        assertEquals(2, editor.page.panels.size)

        val active = requireNotNull(editor.activePanel)
        val moved = active.frame.translated(10f, 10f)
        editor.panels.updateFrame(active, moved)
        assertEquals(moved, requireNotNull(editor.page.panel(active.id)).frame)
        editor.undo()
        assertEquals(active.frame, requireNotNull(editor.page.panel(active.id)).frame)

        editor.selectPanel(originalId)
        editor.panels.deleteActivePanel()
        assertEquals(1, editor.page.panels.size)
        editor.undo()
        assertEquals(2, editor.page.panels.size)
    }

    @Test
    fun `lasso selects and deletes intersected strokes as one undo step`() {
        val first = stroke("first", 0, RectPt(10f, 10f, 20f, 20f))
        val second = stroke("second", 1, RectPt(100f, 100f, 20f, 20f))
        val editor = EditorStateHolder(pageWithStrokes(first, second))
        val panelId = editor.page.panels.first().id

        editor.lasso.selectStrokesIn(panelId, RectPt(5f, 5f, 40f, 40f))
        assertEquals(setOf(ItemId("first")), editor.selectedStrokeIds)
        editor.lasso.deleteSelection()
        assertEquals(setOf("second"), inkItems(editor.page).map { it.id.value }.toSet())
        editor.undo()
        assertEquals(setOf("first", "second"), inkItems(editor.page).map { it.id.value }.toSet())
    }

    @Test
    fun `construction guides can be added to the active panel`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panel = requireNotNull(editor.activePanel)
        val guidesBefore = requireNotNull(panel.scene.layerOfKind(LayerKind.GUIDES)).items.size

        editor.panels.addGuide(dev.komix.core.model.ScaffoldSpec.FaceGrid())

        val guidesAfter = requireNotNull(
            requireNotNull(editor.page.panel(panel.id)).scene.layerOfKind(LayerKind.GUIDES)
        ).items.size
        assertEquals(guidesBefore + 1, guidesAfter)
        assertTrue(editor.canUndo)
    }

    @Test
    fun `flat fill lands on the colour layer below ink and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panelId = editor.activePanelId
        val colour = 0xFF3366CC.toInt()

        editor.panels.fillPanel(colour)

        val panel = requireNotNull(editor.page.panel(panelId))
        val colourLayer = requireNotNull(panel.scene.layerOfKind(LayerKind.COLOUR))
        val inkLayer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        val fill = colourLayer.items.filterIsInstance<ColorFill>().single()
        assertEquals(colour, fill.colorArgb)
        assertEquals(panel.visibleSceneBounds(), fill.bounds)
        assertTrue(colourLayer.z < inkLayer.z)
        assertTrue(editor.canUndo)

        editor.undo()
        assertTrue(
            requireNotNull(editor.page.panel(panelId)).scene
                .layerOfKind(LayerKind.COLOUR)!!
                .items
                .isEmpty()
        )
    }

    @Test
    fun `legacy panel gains colour and tone layers in one undoable fill`() {
        val page = SampleDocument.create()
        val source = page.panels.first()
        val legacyLayers = source.scene.layers.filterNot {
            it.kind == LayerKind.COLOUR || it.kind == LayerKind.TONE
        }
        val legacyPage = page.mapPanel(source.id) {
            it.copy(scene = it.scene.copy(layers = legacyLayers))
        }
        val editor = EditorStateHolder(legacyPage)

        editor.panels.tonePanel(ToneSpec(kind = dev.komix.core.model.ToneKind.LINES, coverage = 0.4f))

        val panel = requireNotNull(editor.activePanel)
        val toneLayer = requireNotNull(panel.scene.layerOfKind(LayerKind.TONE))
        val inkLayer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        assertTrue(toneLayer.z < inkLayer.z)
        assertEquals(1, toneLayer.items.filterIsInstance<ToneFill>().size)
        assertTrue(panel.scene.layerOfKind(LayerKind.COLOUR) != null)

        editor.undo()
        val restored = requireNotNull(editor.activePanel)
        assertTrue(restored.scene.layerOfKind(LayerKind.COLOUR) == null)
        assertTrue(restored.scene.layerOfKind(LayerKind.TONE) == null)
    }

    @Test
    fun `bubble placement adds editable lettering above ink and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panelId = editor.activePanelId

        editor.panels.addBubble(dev.komix.core.model.BubbleKind.THOUGHT, "Hold the line!")

        val panel = requireNotNull(editor.page.panel(panelId))
        val lettering = requireNotNull(panel.scene.layerOfKind(LayerKind.LETTERING))
        val ink = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        val bubble = lettering.items.filterIsInstance<dev.komix.core.model.BubbleBlock>().single()
        assertEquals("Hold the line!", bubble.text)
        assertEquals(dev.komix.core.model.BubbleKind.THOUGHT, bubble.kind)
        assertTrue(bubble.tail != null)
        assertTrue(lettering.z > ink.z)

        editor.undo()
        assertTrue(
            requireNotNull(editor.page.panel(panelId)).scene
                .layerOfKind(LayerKind.LETTERING)!!
                .items
                .isEmpty()
        )
    }

    @Test
    fun `legacy panel gains a lettering layer atomically`() {
        val page = SampleDocument.create()
        val source = page.panels.first()
        val legacyLayers = source.scene.layers.filterNot { it.kind == LayerKind.LETTERING }
        val legacyPage = page.mapPanel(source.id) {
            it.copy(scene = it.scene.copy(layers = legacyLayers))
        }
        val editor = EditorStateHolder(legacyPage)

        editor.panels.addBubble(dev.komix.core.model.BubbleKind.CAPTION, "Later...")

        val panel = requireNotNull(editor.activePanel)
        val lettering = requireNotNull(panel.scene.layerOfKind(LayerKind.LETTERING))
        assertEquals(1, lettering.items.filterIsInstance<dev.komix.core.model.BubbleBlock>().size)

        editor.undo()
        assertTrue(requireNotNull(editor.activePanel).scene.layerOfKind(LayerKind.LETTERING) == null)
    }

    @Test
    fun `lasso polygon fill uses the polygon bounds and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panelId = editor.activePanelId
        val points = listOf(Point(10f, 10f), Point(80f, 20f), Point(40f, 70f))

        editor.panels.fillPolygon(points, 0xFF2266AA.toInt())

        val panel = requireNotNull(editor.page.panel(panelId))
        val fill = requireNotNull(panel.scene.layerOfKind(LayerKind.COLOUR))
            .items
            .filterIsInstance<ColorFill>()
            .single()
        assertEquals(FillShape.Polygon(points), fill.shape)
        assertEquals(RectPt(10f, 10f, 70f, 60f), fill.bounds)
        editor.undo()
        assertTrue(
            requireNotNull(editor.page.panel(panelId)).scene
                .layerOfKind(LayerKind.COLOUR)!!
                .items
                .isEmpty()
        )
    }

    @Test
    fun `eyedropper picks the fill colour under the tap`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val colour = 0xFF44AA66.toInt()
        editor.panels.fillPanel(colour)
        val panel = requireNotNull(editor.activePanel)
        val centre = panel.visibleSceneBounds().center

        editor.selectTool(EditorTool.EYEDROPPER)
        val picked = editor.pickColor(centre)

        assertEquals(colour, picked)
        assertEquals(colour, editor.fillColorArgb)
    }

    @Test
    fun `layer visibility and lock toggles are undoable`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panel = requireNotNull(editor.activePanel)
        val colour = requireNotNull(panel.scene.layerOfKind(LayerKind.COLOUR))

        editor.panels.setLayerVisible(colour.id, false)
        assertFalse(requireNotNull(editor.activePanel).scene.layer(colour.id)!!.visible)
        editor.undo()
        assertTrue(requireNotNull(editor.activePanel).scene.layer(colour.id)!!.visible)

        editor.panels.setLayerLocked(colour.id, true)
        assertTrue(requireNotNull(editor.activePanel).scene.layer(colour.id)!!.locked)
        editor.undo()
        assertFalse(requireNotNull(editor.activePanel).scene.layer(colour.id)!!.locked)
    }

    @Test
    fun `page-scoped caption creates a page layer and undoes atomically`() {
        val editor = EditorStateHolder(SampleDocument.create())
        assertTrue(editor.page.pageLayers.isEmpty())

        editor.addPageBubble(BubbleKind.CAPTION, "Meanwhile...")

        val layer = requireNotNull(editor.page.pageLayerOfKind(LayerKind.LETTERING))
        val bubble = layer.items.filterIsInstance<BubbleBlock>().single()
        assertEquals("Meanwhile...", bubble.text)
        assertTrue(editor.canUndo)

        editor.undo()
        assertTrue(editor.page.pageLayers.isEmpty())
    }

    @Test
    fun `page bubble selection moves the bubble and its tail`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.addPageBubble(BubbleKind.SPEECH, "Look!")
        val bubble = requireNotNull(
            editor.page.pageLayerOfKind(LayerKind.LETTERING)
                ?.items
                ?.filterIsInstance<BubbleBlock>()
                ?.single()
        )
        val originalBounds = bubble.bounds
        val originalTail = requireNotNull(bubble.tail).anchor

        editor.selectBubbleAtPage(originalBounds.center)
        assertEquals(bubble.id, editor.selectedBubble?.itemId)

        editor.moveSelectedBubble(12f, -8f)
        val moved = requireNotNull(editor.selectedBubbleItem())
        assertEquals(originalBounds.translated(12f, -8f), moved.bounds)
        assertEquals(originalTail.copy(x = originalTail.x + 12f, y = originalTail.y - 8f), moved.tail?.anchor)

        val newAnchor = originalTail.copy(x = originalTail.x + 40f, y = originalTail.y + 25f)
        editor.moveSelectedBubbleTail(newAnchor)
        assertEquals(newAnchor, requireNotNull(editor.selectedBubbleItem()).tail?.anchor)
    }

    @Test
    fun `panel bubble selection moves the bubble in scene space`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addBubble(BubbleKind.SPEECH, "Hello")
        val bubble = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.LETTERING)
                ?.items
                ?.filterIsInstance<BubbleBlock>()
                ?.single()
        )
        val original = bubble.bounds

        editor.selectBubbleAtScene(original.center)
        editor.moveSelectedBubble(5f, 7f)

        assertEquals(original.translated(5f, 7f), requireNotNull(editor.selectedBubbleItem()).bounds)
        editor.undo()
        editor.selectBubbleAtScene(original.center)
        assertEquals(original, requireNotNull(editor.selectedBubbleItem()).bounds)
    }

    @Test
    fun `camera tour is stored in project settings and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val tour = CameraTour(
            keyframes = listOf(
                CameraKeyframe(
                    focus = RectPt(0f, 0f, 400f, 300f),
                    travelMs = 0,
                    holdMs = 400,
                    pageIndex = 0,
                    label = "Custom"
                )
            ),
            fps = 12,
            widthPx = 640,
            heightPx = 360
        )

        editor.setCameraTour(tour)

        assertEquals(tour, editor.project.settings.cameraTour)
        assertEquals(tour, editor.cameraTour)
        editor.undo()
        assertEquals(null, editor.project.settings.cameraTour)
    }

    @Test
    fun `custom poses save rename and delete with undo`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val spec = ScaffoldSpec.Mannequin3D(
            pose = MannequinPose.PUNCH,
            jointAdjustments = mapOf(MannequinJoint.ARM_SWING_L to 25f)
        )

        editor.saveCustomPose("Hero punch", spec)
        val saved = editor.project.settings.customPoses.single()
        assertEquals("Hero punch", saved.name)
        assertEquals(MannequinPose.PUNCH, saved.pose)
        assertEquals(25f, saved.jointAdjustments[MannequinJoint.ARM_SWING_L])

        editor.renameCustomPose(saved.id, "Hero jab")
        assertEquals("Hero jab", editor.project.settings.customPoses.single().name)

        editor.deleteCustomPose(saved.id)
        assertTrue(editor.project.settings.customPoses.isEmpty())
        editor.undo()
        assertEquals("Hero jab", editor.project.settings.customPoses.single().name)
    }

    @Test
    fun `mannequin selection exposes screen handles and adjusts joints`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(
            ScaffoldSpec.Mannequin3D(pose = MannequinPose.STANDING)
        )
        val mannequin = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.filterIsInstance<dev.komix.core.model.ScaffoldBlock>()
                ?.last()
        )

        editor.selectScaffoldAtScene(mannequin.bounds.center)
        val handles = editor.selectedMannequinHandles()
        assertTrue(handles.isNotEmpty())

        editor.adjustSelectedMannequin(MannequinJoint.ARM_SWING_L, 18f)
        val adjusted = editor.selectedScaffoldItem()?.spec as? ScaffoldSpec.Mannequin3D
        assertEquals(18f, adjusted?.jointAdjustments?.get(MannequinJoint.ARM_SWING_L))
        editor.undo()
        editor.selectScaffoldAtScene(mannequin.bounds.center)
        val restored = editor.selectedScaffoldItem()?.spec as? ScaffoldSpec.Mannequin3D
        assertEquals(null, restored?.jointAdjustments?.get(MannequinJoint.ARM_SWING_L))
    }

    @Test
    fun `scaffold lock disables handles and transform edits are undoable`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.Mannequin3D(pose = MannequinPose.STANDING))
        val mannequin = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.filterIsInstance<ScaffoldBlock>()
                ?.last()
        )
        assertFalse(mannequin.locked)
        editor.selectScaffoldAtScene(mannequin.bounds.center)
        assertTrue(editor.selectedMannequinHandles().isNotEmpty())

        editor.updateSelectedScaffold(
            transform = mannequin.transform.copy(scale = 1.6f, flipX = true),
            locked = true
        )

        val locked = requireNotNull(editor.selectedScaffoldItem())
        assertTrue(locked.locked)
        assertEquals(1.6f, locked.transform.scale)
        assertTrue(locked.transform.flipX)
        assertTrue(editor.selectedMannequinHandles().isEmpty())
        editor.updateSelectedScaffold(transform = locked.transform, locked = false)
        assertTrue(editor.selectedMannequinHandles().isNotEmpty())

        editor.undo()
        editor.selectScaffoldAtScene(mannequin.bounds.center)
        assertTrue(requireNotNull(editor.selectedScaffoldItem()).locked)
        editor.undo()
        editor.selectScaffoldAtScene(mannequin.bounds.center)
        val restored = requireNotNull(editor.selectedScaffoldItem())
        assertFalse(restored.locked)
        assertEquals(mannequin.transform.scale, restored.transform.scale)
    }

    @Test
    fun `guide opacity and quick dim are undoable`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.LoomisHead3D())
        val guide = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.filterIsInstance<ScaffoldBlock>()
                ?.last()
        )
        editor.selectScaffoldAtScene(guide.bounds.center)

        editor.updateSelectedScaffold(
            transform = guide.transform,
            locked = false,
            style = guide.style.copy(opacity = 0.4f)
        )
        assertEquals(0.4f, editor.selectedScaffoldItem()?.style?.opacity)

        editor.constructionTransforms.toggleDim()
        assertEquals(0.25f, editor.selectedScaffoldItem()?.style?.opacity)
        assertTrue(ConstructionTransformController.isDimmed(editor.selectedScaffoldItem()))
        editor.constructionTransforms.toggleDim()
        assertEquals(0.55f, editor.selectedScaffoldItem()?.style?.opacity)
        assertFalse(ConstructionTransformController.isDimmed(editor.selectedScaffoldItem()))

        editor.undo()
        editor.selectScaffoldAtScene(guide.bounds.center)
        assertEquals(0.25f, editor.selectedScaffoldItem()?.style?.opacity)
        editor.undo()
        editor.selectScaffoldAtScene(guide.bounds.center)
        assertEquals(0.4f, editor.selectedScaffoldItem()?.style?.opacity)
    }

    @Test
    fun `construction gestures move resize and rotate scaffolds as undoable edits`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.LoomisHead())
        val guide = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.filterIsInstance<ScaffoldBlock>()
                ?.last()
        )
        editor.selectScaffoldAtScene(guide.bounds.center)

        editor.moveSelectedConstruction(12f, 8f)
        assertEquals(guide.transform.xPt + 12f, editor.selectedScaffoldItem()?.transform?.xPt)
        assertEquals(guide.bounds.centerX + 12f, editor.constructionBounds?.centerX)
        editor.resizeSelectedConstruction(2f)
        assertEquals(guide.transform.scale * 2f, editor.selectedScaffoldItem()?.transform?.scale)
        assertEquals(guide.bounds.width * 2f, editor.constructionBounds?.width)
        editor.rotateSelectedConstruction(30f)
        assertEquals(30f, editor.selectedScaffoldItem()?.transform?.rotationDegrees)

        editor.undo()
        editor.selectScaffoldAtScene(guide.bounds.center)
        assertEquals(0f, editor.selectedScaffoldItem()?.transform?.rotationDegrees)
    }

    @Test
    fun `construction gestures move resize and rotate reference images`() {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.GUIDES))
        val image = ReferenceImageBlock(
            id = ItemId("reference-transform"),
            z = 0,
            bounds = RectPt(20f, 20f, 100f, 60f),
            encodedImage = "aW1hZ2U=",
            mimeType = "image/png"
        )
        val editor = EditorStateHolder(page.mapPanel(panel.id) { it.withLayerItems(layer.id, listOf(image)) })
        editor.selectReferenceAtScene(image.bounds.center)

        editor.moveSelectedConstruction(10f, 5f)
        assertEquals(80f, editor.constructionBounds?.centerX)
        editor.resizeSelectedConstruction(2f)
        assertEquals(200f, editor.constructionBounds?.width)
        editor.rotateSelectedConstruction(45f)
        assertEquals(45f, editor.selectedReferenceItem()?.rotationDegrees)

        editor.undo()
        editor.selectReferenceAtScene(image.bounds.center)
        assertEquals(0f, editor.selectedReferenceItem()?.rotationDegrees)
    }

    @Test
    fun `deleting a scaffold removes it and is undoable`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.Hand())
        val guide = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.filterIsInstance<ScaffoldBlock>()
                ?.last()
        )
        editor.selectScaffoldAtScene(guide.bounds.center)

        editor.deleteSelectedScaffold()

        assertTrue(
            requireNotNull(editor.activePanel)
                .scene
                .layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.none { it.id == guide.id } == true
        )
        editor.undo()
        assertTrue(
            requireNotNull(editor.activePanel)
                .scene
                .layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.any { it.id == guide.id } == true
        )
    }

    @Test
    fun `edits and save lifecycle update the save state`() {
        val editor = EditorStateHolder(SampleDocument.create())
        assertEquals(SaveState.SAVED, editor.saveState)

        editor.panels.addGuide(ScaffoldSpec.Hand())
        assertEquals(SaveState.UNSAVED, editor.saveState)
        editor.markSaving()
        assertEquals(SaveState.SAVING, editor.saveState)
        editor.markSaved()
        assertEquals(SaveState.SAVED, editor.saveState)

        editor.panels.addGuide(ScaffoldSpec.Foot())
        editor.markSaving()
        editor.markSaveFailed()
        assertEquals(SaveState.FAILED, editor.saveState)
        editor.panels.addGuide(ScaffoldSpec.BodyProportions())
        assertEquals(SaveState.UNSAVED, editor.saveState)
        editor.undo()
        assertEquals(SaveState.UNSAVED, editor.saveState)
    }

    @Test
    fun `page paper texture update is undoable`() {
        val editor = EditorStateHolder(SampleDocument.create())

        editor.setPagePaper(PaperTexture.FIBER, 0.15f)

        val paper = editor.page.background as PageBackground.Paper
        assertEquals(PaperTexture.FIBER, paper.texture)
        assertEquals(0.15f, paper.grainStrength)

        editor.undo()
        val restored = editor.page.background as PageBackground.Paper
        assertEquals(PaperTexture.NONE, restored.texture)
    }

    @Test
    fun `dragging a mannequin handle runs IK and is undoable`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.Mannequin3D(pose = MannequinPose.STANDING))
        val mannequin = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.filterIsInstance<dev.komix.core.model.ScaffoldBlock>()
                ?.last()
        )
        editor.selectScaffoldAtScene(mannequin.bounds.center)
        val handle = editor.selectedMannequinHandles()
            .first { it.first == MannequinJoint.ARM_SWING_L }
        val target = Point(handle.second.x + 12f, handle.second.y + 8f)

        editor.dragSelectedMannequin(MannequinJoint.ARM_SWING_L, target)

        val solved = editor.selectedScaffoldItem()?.spec as? ScaffoldSpec.Mannequin3D
        assertTrue(solved?.jointAdjustments?.isNotEmpty() == true)
        editor.undo()
    }

    @Test
    fun `bubble placement keeps rich text runs`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val runs = listOf(TextRun("Bold", bold = true), TextRun(" italic", italic = true))

        editor.panels.addBubble(BubbleKind.SPEECH, "Bold italic", runs)

        val bubble = requireNotNull(editor.activePanel)
            .scene
            .layerOfKind(LayerKind.LETTERING)!!
            .items
            .filterIsInstance<BubbleBlock>()
            .single()
        assertEquals(runs, bubble.runs)
    }

    @Test
    fun `selected bubble text and resize edits are undoable`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addBubble(BubbleKind.SPEECH, "Hello")
        val bubble = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.LETTERING)
                ?.items
                ?.filterIsInstance<BubbleBlock>()
                ?.single()
        )
        editor.selectBubbleAtScene(bubble.bounds.center)
        val originalBounds = bubble.bounds

        editor.updateSelectedBubbleText("Changed", bold = true, italic = false)
        val edited = requireNotNull(editor.selectedBubbleItem())
        assertEquals("Changed", edited.text)
        assertTrue(edited.runs.single().bold)

        editor.resizeSelectedBubble(BubbleResizeCorner.BOTTOM_RIGHT, 20f, 10f)
        val resized = requireNotNull(editor.selectedBubbleItem()).bounds
        assertEquals(originalBounds.width + 20f, resized.width)
        assertEquals(originalBounds.height + 10f, resized.height)
        editor.undo()
        editor.selectBubbleAtScene(originalBounds.center)
        assertEquals(originalBounds.width, requireNotNull(editor.selectedBubbleItem()).bounds.width)
    }

    @Test
    fun `layout preset replaces panel frames and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val original = editor.page.panels.map { it.id }

        editor.panels.applyLayout(PageLayoutPreset.GRID_3X2, marginPt = 30f, gutterPt = 12f)

        assertEquals(6, editor.page.panels.size)
        assertTrue(editor.page.panels.map { it.id }.none { it in original })
        assertEquals(0, editor.page.panels.minOf { it.readingOrder })
        editor.undo()
        assertEquals(original, editor.page.panels.map { it.id })
    }

    @Test
    fun `layer reorder swaps z-indices and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panel = requireNotNull(editor.activePanel)
        val ink = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        val originalInkZ = ink.z

        editor.panels.moveLayer(ink.id, -1)

        val updated = requireNotNull(editor.activePanel)
        assertTrue(updated.scene.layer(ink.id)!!.z < originalInkZ)
        editor.undo()
        assertEquals(originalInkZ, requireNotNull(editor.activePanel).scene.layer(ink.id)!!.z)
    }

    @Test
    fun `layer opacity changes and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val layer = requireNotNull(editor.activePanel?.scene?.layerOfKind(LayerKind.GUIDES))
        assertEquals(1f, layer.opacity)

        editor.panels.setLayerOpacity(layer.id, 0.25f)

        assertEquals(0.25f, requireNotNull(editor.activePanel).scene.layer(layer.id)!!.opacity)
        editor.undo()
        assertEquals(1f, requireNotNull(editor.activePanel).scene.layer(layer.id)!!.opacity)
    }

    @Test
    fun `adding a scene layer appends it and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val before = requireNotNull(editor.activePanel).scene.layers.size

        editor.panels.addLayer(LayerKind.SKETCH, "Sketch")

        val added = requireNotNull(editor.activePanel).scene.layers
        assertEquals(before + 1, added.size)
        val sketch = added.last()
        assertEquals(LayerKind.SKETCH, sketch.kind)
        assertEquals("Sketch", sketch.name)
        editor.undo()
        assertEquals(before, requireNotNull(editor.activePanel).scene.layers.size)
    }

    @Test
    fun `panel border style changes and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        assertEquals(BorderStyle.LINE, requireNotNull(editor.activePanel).border.style)

        editor.panels.setPanelBorder(BorderStyle.DOUBLE)

        assertEquals(BorderStyle.DOUBLE, requireNotNull(editor.activePanel).border.style)
        editor.undo()
        assertEquals(BorderStyle.LINE, requireNotNull(editor.activePanel).border.style)
    }

    @Test
    fun `reading order moves a panel earlier or later and undoes`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val first = editor.page.panels.sortedBy { it.readingOrder }.first().id
        val before = editor.page.panels.sortedBy { it.readingOrder }.map { it.id }

        editor.panels.movePanelReadingOrder(first, 1)

        val moved = editor.page.panels.sortedBy { it.readingOrder }.map { it.id }
        assertEquals(before.reversed(), moved)
        editor.undo()
        assertEquals(before, editor.page.panels.sortedBy { it.readingOrder }.map { it.id })
    }

    @Test
    fun `book creation selects the new book and supports navigation and undo`() {
        val editor = EditorStateHolder(SampleDocument.createProject())
        val originalBookId = editor.activeBookId
        val originalPageId = editor.activePageId

        editor.bookManager.createBook("Second book")

        assertEquals("Second book", editor.activeBook.title)
        assertEquals(2, editor.project.structuredBooks().size)
        assertEquals(2, editor.project.pages.size)
        assertTrue(originalPageId != editor.activePageId)
        val secondBookId = editor.activeBookId
        val secondPageId = editor.activePageId

        editor.selectBook(originalBookId)
        assertEquals(originalPageId, editor.activePageId)
        editor.selectBook(secondBookId)
        assertEquals(secondPageId, editor.activePageId)

        editor.undo()
        assertEquals(1, editor.project.structuredBooks().size)
        assertEquals(originalPageId, editor.activePageId)
        editor.redo()
        assertEquals(2, editor.project.structuredBooks().size)
        editor.selectBook(requireNotNull(editor.project.bookForPage(secondPageId)).id)
        assertEquals(secondPageId, editor.activePageId)
    }

    @Test
    fun `book structure operations cover editing duplication navigation and deletion`() {
        val editor = EditorStateHolder(SampleDocument.createProject())
        editor.bookManager.createBook("Second")
        val secondId = editor.activeBookId
        editor.bookManager.renameBook(secondId, "Renamed")
        assertEquals("Renamed", editor.activeBook.title)

        editor.bookManager.duplicateBook(secondId)
        val duplicate = editor.project.structuredBooks().single { it.title == "Renamed copy" }
        assertEquals(3, editor.project.structuredBooks().size)
        assertEquals(3, editor.project.pages.size)
        editor.bookManager.moveBook(duplicate.id, -1)
        assertEquals(duplicate.id, editor.project.structuredBooks()[1].id)

        editor.bookManager.addStory(duplicate.id, "Backup story")
        val withStories = editor.project.structuredBooks().first { it.id == duplicate.id }
        assertEquals(2, withStories.stories.size)
        val firstStory = withStories.stories.first()
        val secondStory = withStories.stories.last()
        val movedPage = firstStory.pageIds.single()
        editor.bookManager.addPage(duplicate.id, secondStory.id)
        editor.bookManager.movePageToStory(duplicate.id, firstStory.id, movedPage, duplicate.id, secondStory.id)
        var updated = editor.project.structuredBooks().first { it.id == duplicate.id }
        assertTrue(updated.stories.first().pageIds.isEmpty())
        assertEquals(3, updated.stories.last().pageIds.size)

        editor.bookManager.movePage(duplicate.id, secondStory.id, movedPage, -2)
        editor.bookManager.setCover(duplicate.id, movedPage)
        updated = editor.project.structuredBooks().first { it.id == duplicate.id }
        assertEquals(movedPage, updated.stories.last().pageIds.first())
        assertEquals(movedPage, updated.coverPageId)

        editor.bookManager.deletePage(duplicate.id, secondStory.id, movedPage)
        editor.bookManager.deleteStory(duplicate.id, secondStory.id)
        assertEquals(1, editor.project.structuredBooks().first { it.id == duplicate.id }.stories.size)
        editor.bookManager.deleteBook(duplicate.id)
        assertEquals(2, editor.project.structuredBooks().size)

        editor.undo()
        assertEquals(3, editor.project.structuredBooks().size)
    }

    @Test
    fun `boundary book story and page moves are safe no-ops`() {
        val editor = EditorStateHolder(SampleDocument.createProject())
        val bookId = editor.activeBookId
        val story = requireNotNull(editor.activeStory)
        val storyId = story.id

        editor.bookManager.moveBook(bookId, -1)
        editor.bookManager.moveBook(bookId, 1)
        editor.bookManager.moveStory(bookId, storyId, -1)
        editor.bookManager.moveStory(bookId, storyId, 1)
        editor.bookManager.movePage(bookId, storyId, story.pageIds.first(), -1)
        editor.bookManager.movePage(bookId, storyId, story.pageIds.last(), 1)

        assertFalse(editor.canUndo)
    }

    @Test
    fun `moving a page reorders only its story slots in the global page list`() {
        val base = SampleDocument.create()
        fun page(id: String, position: Int) = base.copy(id = PageId(id), position = position)
        val project = ComicProject(
            id = ProjectId("sample-project"),
            title = "Interleaved",
            pages = listOf(page("a", 0), page("b", 1), page("c", 2)),
            books = listOf(
                Book(
                    id = BookId("book-a"),
                    title = "Book A",
                    stories = listOf(Story(StoryId("story-a"), "Story A", listOf(PageId("a"), PageId("c"))))
                ),
                Book(
                    id = BookId("book-b"),
                    title = "Book B",
                    stories = listOf(Story(StoryId("story-b"), "Story B", listOf(PageId("b"))))
                )
            )
        )
        val editor = EditorStateHolder(project)

        editor.bookManager.movePage(BookId("book-a"), StoryId("story-a"), PageId("c"), -1)

        assertEquals(
            listOf("c", "a"),
            editor.project.structuredBooks()[0].stories[0].pageIds.map { it.value }
        )
        assertEquals(listOf("c", "b", "a"), editor.project.pages.map { it.id.value })
    }

    @Test
    fun `book duplication includes cover-only pages and deletion removes exclusive covers`() {
        val editor = EditorStateHolder(coverProject())

        editor.bookManager.duplicateBook(BookId("b1"))

        assertEquals(3, editor.project.structuredBooks().size)
        assertEquals(5, editor.project.pages.size)
        val duplicate = editor.project.structuredBooks().last()
        val duplicateCover = assertNotNull(duplicate.coverPageId)
        assertTrue(duplicateCover != PageId("c"))
        assertNotNull(editor.project.page(duplicateCover))

        editor.bookManager.deleteBook(duplicate.id)
        assertEquals(3, editor.project.pages.size)

        editor.bookManager.deleteBook(BookId("b1"))
        assertEquals(listOf("b"), editor.project.pages.map { it.id.value })
        assertEquals(BookId("b2"), editor.project.structuredBooks().single().id)
    }

    @Test
    fun `moving a cover page to another book clears the source cover`() {
        val editor = EditorStateHolder(coverProject())
        editor.bookManager.setCover(BookId("b1"), PageId("a"))

        editor.bookManager.movePageToStory(
            sourceBookId = BookId("b1"),
            sourceStoryId = StoryId("s1"),
            pageId = PageId("a"),
            targetBookId = BookId("b2"),
            targetStoryId = StoryId("s2")
        )

        val source = editor.project.structuredBooks().first { it.id == BookId("b1") }
        val target = editor.project.structuredBooks().first { it.id == BookId("b2") }
        assertEquals(null, source.coverPageId)
        assertTrue(source.stories.single().pageIds.isEmpty())
        assertEquals(listOf("b", "a"), target.stories.single().pageIds.map { it.value })
    }

    @Test
    fun `active book export contains only its pages and structure`() {
        val editor = EditorStateHolder(SampleDocument.createProject())
        editor.bookManager.createBook("Second book")
        val exported = editor.projectForActiveBook()

        assertEquals("Second book", exported.title)
        assertEquals(editor.activeBook, exported.books.single())
        assertEquals(editor.activeBook.stories.flatMap { it.pageIds }.toSet(), exported.pages.map { it.id }.toSet())
    }

    @Test
    fun `page duplication creates an independent page and undoes as one edit`() {
        val editor = EditorStateHolder(SampleDocument.createProject())
        val bookId = editor.activeBookId
        val storyId = requireNotNull(editor.activeStory).id
        val originalId = editor.activePageId

        editor.bookManager.duplicatePage(bookId, storyId, originalId)

        assertEquals(2, editor.project.pages.size)
        assertTrue(originalId != editor.activePageId)
        assertEquals(2, editor.activeStory?.pageIds?.size)
        assertEquals(originalId, editor.activeStory?.pageIds?.first())
        editor.undo()
        assertEquals(1, editor.project.pages.size)
        assertEquals(originalId, editor.activePageId)
    }

    @Test
    fun `new editor continues persisted stroke ids`() {
        val editor = EditorStateHolder(
            pageWithStrokes(stroke("stroke-0", 0, RectPt(10f, 10f, 20f, 20f)))
        )

        assertEquals(ItemId("stroke-1"), editor.nextInkItemId())
    }

    @Test
    fun `empty erase gesture does not change history`() {
        val editor = EditorStateHolder(pageWithStrokes(stroke("first", 0, RectPt(10f, 10f, 20f, 20f))))

        editor.lasso.eraseInk(editor.page.panels.first().id, points = emptyList())

        assertFalse(editor.canUndo)
        assertEquals(1, inkItems(editor.page).size)
    }

    private fun coverProject(): ComicProject {
        val base = SampleDocument.create()
        fun page(id: String, position: Int) = base.copy(id = PageId(id), position = position)
        return ComicProject(
            id = ProjectId("sample-project"),
            title = "Cover project",
            pages = listOf(page("a", 0), page("b", 1), page("c", 2)),
            books = listOf(
                Book(
                    id = BookId("b1"),
                    title = "Book 1",
                    coverPageId = PageId("c"),
                    stories = listOf(Story(StoryId("s1"), "Story 1", listOf(PageId("a"))))
                ),
                Book(
                    id = BookId("b2"),
                    title = "Book 2",
                    stories = listOf(Story(StoryId("s2"), "Story 2", listOf(PageId("b"))))
                )
            )
        )
    }

    private fun pageWithStrokes(vararg strokes: InkStroke): ComicPage {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        return page.mapPanel(panel.id) { it.withLayerItems(layer.id, strokes.toList()) }
    }

    private fun inkItems(page: ComicPage): List<InkStroke> {
        val panel = page.panels.first()
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        return layer.items.filterIsInstance<InkStroke>()
    }

    private fun stroke(id: String, z: Int, bounds: RectPt, locked: Boolean = false): InkStroke = InkStroke(
        id = ItemId(id),
        z = z,
        bounds = bounds,
        locked = locked,
        input = StrokePayload.of(byteArrayOf(1, 2, 3)),
        brush = BrushSpec(),
        createdAt = Instant.parse("2026-12-12T00:00:00Z")
    )
}
