package dev.komix.app.editor

import dev.komix.app.data.SampleDocument
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicProject
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageId
import dev.komix.core.model.ProjectId
import dev.komix.core.model.ScaffoldSpec
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class EditorHistoryAndFillsTest {
    @Test
    fun `undo reveals the page and panel containing the change`() {
        val firstPage = SampleDocument.create()
        val secondPage = firstPage.copy(
            id = PageId("page-2"),
            position = 1,
            panels = firstPage.panels.map { it.copy(id = dev.komix.core.model.PanelId("p2-${it.id.value}")) }
        )
        val project = ComicProject(
            id = ProjectId("project-two-pages"),
            title = "Two pages",
            pages = listOf(firstPage, secondPage)
        )
        val editor = EditorStateHolder(project)
        editor.panels.addGuide(ScaffoldSpec.Hand())
        val targetPageId = editor.activePageId
        val targetPanelId = editor.activePanelId
        editor.selectMode(EditorMode.PAGE_LAYOUT)
        editor.selectPanel(firstPage.panels[1].id)
        editor.selectPage(secondPage.id)

        editor.undo()

        assertEquals(targetPageId, editor.activePageId)
        assertEquals(targetPanelId, editor.activePanelId)
    }

    @Test
    fun `tapping an existing fill selects it and recolouring is undoable`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panelId = editor.activePanelId
        val oldColor = 0xFF3366CC.toInt()
        val newColor = 0xFFCC6633.toInt()
        editor.panels.fillPanel(oldColor)
        val center = requireNotNull(editor.activePanel).visibleSceneBounds().center

        editor.fillBucket(center)

        assertEquals(oldColor, editor.fillSelection.editTarget?.colorArgb)
        assertTrue(editor.canUndo)
        editor.fillSelection.applyColor(newColor)
        val panel = requireNotNull(editor.page.panel(panelId))
        val recoloured = panel.scene.layerOfKind(LayerKind.COLOUR)!!
            .items.filterIsInstance<ColorFill>().single()
        assertEquals(newColor, recoloured.colorArgb)
        assertEquals(1, panel.scene.layerOfKind(LayerKind.COLOUR)!!.items.size)
        editor.undo()
        val restored = requireNotNull(editor.page.panel(panelId))
            .scene
            .layerOfKind(LayerKind.COLOUR)!!
            .items
            .filterIsInstance<ColorFill>()
            .single()
        assertEquals(oldColor, restored.colorArgb)
    }

    @Test
    fun `undoing a fill keeps the scene viewport and zoom`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panel = requireNotNull(editor.activePanel)
        editor.viewports.fitScene(panel, widthPx = 600f, heightPx = 500f, paddingPx = 0f)
        editor.viewports.zoomIn(EditorMode.PANEL_FOCUS)
        val zoomBefore = editor.viewports.zoomRatio(EditorMode.PANEL_FOCUS)
        editor.panels.fillPanel(0xFF3366CC.toInt())

        editor.undo()

        assertTrue(editor.viewports.sceneViewport != null)
        assertEquals(
            zoomBefore,
            editor.viewports.zoomRatio(EditorMode.PANEL_FOCUS),
            0.001f
        )
    }

    @Test
    fun `recent colours remember ink fill and picked colours`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val red = 0xFFE53935.toInt()
        val blue = 0xFF1E88E5.toInt()
        editor.setInkColor(red)
        editor.setInkColor(blue)
        editor.setInkColor(red)
        assertEquals(listOf(red, blue), editor.recentColors)
        editor.setFillColor(0xFF43A047.toInt(), expandPt = 2f, featherPt = 1f)
        assertEquals(0xFF43A047.toInt(), editor.recentColors.first())
        assertEquals(2f, editor.fillExpandPt)
        assertEquals(1f, editor.fillFeatherPt)
    }
}
