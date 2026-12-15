package dev.komix.app.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.ink.brush.InputToolType
import androidx.ink.storage.encode
import androidx.ink.strokes.MutableStrokeInputBatch
import dev.komix.app.data.SampleDocument
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.editor.EditorTool
import dev.komix.app.settings.AppSettings
import dev.komix.app.ui.theme.KomixTheme
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.ColorFill
import dev.komix.core.model.InkStroke
import dev.komix.core.model.LayerKind
import dev.komix.core.model.NewInkStroke
import dev.komix.core.model.PanelId
import dev.komix.core.model.StrokePayload
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditorToolsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun undoRemovesOneStrokeAtATimeAndReturnsToItsPanel() {
        val editor = EditorStateHolder(SampleDocument.create())
        val firstPanel = editor.page.panels[0]
        val secondPanel = editor.page.panels[1]
        editor.selectPanel(secondPanel.id)
        editor.addInk(secondPanel.id, listOf(newStroke(50f), newStroke(90f)))
        editor.selectPanel(firstPanel.id)
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = true),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = {},
                    onOpenSettings = {}
                )
            }
        }

        compose.onNodeWithTag(EditorTestTags.UNDO).performClick()
        compose.runOnIdle {
            assertEquals(secondPanel.id, editor.activePanelId)
            assertEquals(1, inkCount(editor, secondPanel.id))
        }
        compose.onNodeWithTag(EditorTestTags.UNDO).performClick()
        compose.runOnIdle {
            assertEquals(0, inkCount(editor, secondPanel.id))
        }
        compose.onNodeWithTag(EditorTestTags.REDO).performClick()
        compose.runOnIdle {
            assertEquals(1, inkCount(editor, secondPanel.id))
        }
    }

    @Test
    fun fillPaletteSupportsSkinTonesRecentAndCustomColour() {
        val editor = EditorStateHolder(SampleDocument.create())
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = false),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = {},
                    onOpenSettings = {}
                )
            }
        }

        compose.onNodeWithTag(EditorTestTags.FILL_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(
            EditorTestTags.paletteGroup(EditorTestTags.FILL_SWATCH, ColorPalettePreset.SKIN_TONES.name)
        ).performScrollTo().performClick()
        compose.onNodeWithTag("${EditorTestTags.FILL_SWATCH}-0").performScrollTo().performClick()
        val skinTone = ColorPalettePreset.SKIN_TONES.colors.first()
        compose.runOnIdle {
            assertEquals(skinTone, editor.fillColorArgb)
            assertEquals(skinTone, editor.recentColors.first())
        }
        compose.onNodeWithTag(
            EditorTestTags.paletteGroup(EditorTestTags.FILL_SWATCH, ColorPalettePreset.RECENT.name)
        ).performScrollTo().performClick()
        compose.onNodeWithTag("${EditorTestTags.FILL_SWATCH}-0").assertIsDisplayed().performClick()
        compose.onNodeWithTag(EditorTestTags.paletteCustom(EditorTestTags.FILL_SWATCH))
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag(EditorTestTags.COLOR_HEX).performTextReplacement("336699")
        compose.onNodeWithTag(EditorTestTags.COLOR_APPLY).performClick()
        compose.runOnIdle {
            assertEquals(0xFF336699.toInt(), editor.fillColorArgb)
            assertEquals(0xFF336699.toInt(), editor.recentColors.first())
        }
    }

    @Test
    fun tappingExistingFillOpensEditDialogAndRecolours() {
        val editor = EditorStateHolder(SampleDocument.create())
        val oldColor = 0xFF3366CC.toInt()
        editor.panels.fillPanel(oldColor)
        editor.selectTool(EditorTool.BUCKET)
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = true),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = {},
                    onOpenSettings = {}
                )
            }
        }
        compose.waitForIdle()
        val viewport = requireNotNull(editor.viewports.sceneViewport)
        val center = requireNotNull(editor.activePanel).visibleSceneBounds().center
        val screenPoint = Offset(
            viewport.offsetX + center.x * viewport.scale,
            viewport.offsetY + center.y * viewport.scale
        )
        compose.onNodeWithTag(EditorTestTags.BUCKET_SURFACE).performTouchInput {
            down(screenPoint)
            up()
        }
        compose.runOnIdle {
            assertTrue(editor.fillSelection.editTarget != null)
        }
        compose.onNodeWithTag("${EditorTestTags.FILL_EDIT_SWATCH}-1")
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag(EditorTestTags.FILL_EDIT_APPLY).performClick()
        val newColor = EDITOR_COLOR_SWATCHES[1]
        compose.runOnIdle {
            val fill = requireNotNull(editor.activePanel)
                .scene
                .layerOfKind(LayerKind.COLOUR)!!
                .items
                .filterIsInstance<ColorFill>()
                .single()
            assertEquals(newColor, fill.colorArgb)
            editor.undo()
            val restored = requireNotNull(editor.activePanel)
                .scene
                .layerOfKind(LayerKind.COLOUR)!!
                .items
                .filterIsInstance<ColorFill>()
                .single()
            assertEquals(oldColor, restored.colorArgb)
        }
    }

    @Test
    fun undoFillKeepsTheSceneCanvasAndZoomVisible() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.fillPanel(0xFF3366CC.toInt())
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = true),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = {},
                    onOpenSettings = {}
                )
            }
        }
        compose.waitForIdle()
        compose.runOnIdle { editor.viewports.zoomIn(editor.mode) }
        compose.waitForIdle()
        val zoomBefore = editor.viewports.zoomRatio(editor.mode)

        compose.onNodeWithTag(EditorTestTags.UNDO).performClick()

        compose.onNodeWithTag(EditorTestTags.SCENE_CANVAS).assertIsDisplayed()
        compose.runOnIdle {
            assertTrue(editor.viewports.sceneViewport != null)
            assertEquals(zoomBefore, editor.viewports.zoomRatio(editor.mode), 0.001f)
            assertTrue(
                requireNotNull(editor.activePanel)
                    .scene
                    .layerOfKind(LayerKind.COLOUR)
                    ?.items
                    .orEmpty()
                    .none { it is ColorFill }
            )
        }
    }

    @Test
    fun penToolReplacesLassoFillInputSurface() {
        val editor = EditorStateHolder(SampleDocument.create())
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = false),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = {},
                    onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithTag(EditorTestTags.FILL_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.FILL_LASSO).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(EditorTool.LASSO_FILL, editor.selectedTool) }
        compose.onNodeWithTag(EditorTestTags.LASSO_FILL_SURFACE).assertIsDisplayed()

        compose.onNodeWithTag(EditorTestTags.PEN_TOOL).performScrollTo().performClick()

        compose.runOnIdle { assertEquals(EditorTool.PEN, editor.selectedTool) }
        compose.onNodeWithTag(EditorTestTags.INK_SURFACE).assertIsDisplayed()
        assertTrue(compose.onAllNodesWithTag(EditorTestTags.LASSO_FILL_SURFACE).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun compactFillColorDotOpensFillDialog() {
        val editor = EditorStateHolder(SampleDocument.create())
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = true),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = {},
                    onOpenSettings = {}
                )
            }
        }

        compose.onNodeWithTag(EditorTestTags.FILL_COLOR_MINI).performClick()
        compose.onNodeWithTag(EditorTestTags.FILL_APPLY).assertIsDisplayed()
    }

    @Test
    fun detailControlsAdjustBrushSizeAndZoom() {
        val editor = EditorStateHolder(SampleDocument.create())
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = true),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = {},
                    onOpenSettings = {}
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(EditorTestTags.BRUSH_SIZE_INCREASE).performClick()
        compose.runOnIdle { assertEquals(3f, editor.inkSizePt, 0.001f) }
        compose.onNodeWithTag(EditorTestTags.BRUSH_SIZE_DECREASE).performClick()
        compose.runOnIdle { assertEquals(2.5f, editor.inkSizePt, 0.001f) }

        compose.onNodeWithTag(EditorTestTags.ZOOM_IN).performClick()
        compose.runOnIdle {
            assertEquals(1.25f, editor.viewports.zoomRatio(editor.mode), 0.001f)
        }
        compose.onNodeWithTag(EditorTestTags.ZOOM_OUT).performClick()
        compose.runOnIdle {
            assertEquals(1f, editor.viewports.zoomRatio(editor.mode), 0.001f)
        }
        compose.onNodeWithTag(EditorTestTags.ZOOM_IN).performClick()
        compose.onNodeWithTag(EditorTestTags.ZOOM_IN).performClick()
        compose.onNodeWithTag(EditorTestTags.ZOOM_RESET).performClick()
        compose.runOnIdle {
            assertEquals(1f, editor.viewports.zoomRatio(editor.mode), 0.001f)
        }
    }

    private fun newStroke(y: Float): NewInkStroke {
        val batch = MutableStrokeInputBatch()
        batch.add(InputToolType.STYLUS, 20f, y, 0L, 0f, 1f, 0f, 0f)
        batch.add(InputToolType.STYLUS, 120f, y, 10L, 0f, 1f, 0f, 0f)
        val output = ByteArrayOutputStream()
        batch.encode(output)
        return NewInkStroke(input = StrokePayload.of(output.toByteArray()), brush = BrushSpec())
    }

    private fun inkCount(editor: EditorStateHolder, panelId: PanelId): Int = requireNotNull(editor.page.panel(panelId))
        .scene
        .layerOfKind(LayerKind.INK)
        ?.items
        ?.filterIsInstance<InkStroke>()
        ?.size ?: 0
}
