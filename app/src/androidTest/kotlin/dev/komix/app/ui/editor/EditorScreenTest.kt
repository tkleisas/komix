package dev.komix.app.ui.editor

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.ink.brush.InputToolType
import androidx.ink.storage.encode
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.test.core.app.ApplicationProvider
import dev.komix.app.R
import dev.komix.app.data.SampleDocument
import dev.komix.app.editor.EditorMode
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.editor.EditorTool
import dev.komix.app.export.PdfExportOptions
import dev.komix.app.ink.InkAdapter
import dev.komix.app.settings.AppSettings
import dev.komix.app.ui.theme.KomixTheme
import dev.komix.core.model.BorderStyle
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.FillShape
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.NewInkStroke
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.StrokePayload
import java.io.ByteArrayOutputStream
import java.time.Instant
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditorScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun eraseGestureRemovesStrokeAndUndoRestoresIt() {
        val editor = EditorStateHolder(pageWithStroke())
        editor.selectTool(EditorTool.ERASER)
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
        compose.onNodeWithTag(EditorTestTags.ERASER_SURFACE).assertIsDisplayed()

        compose.onNodeWithTag(EditorTestTags.ERASER_SURFACE).performTouchInput {
            val viewport = requireNotNull(editor.viewports.sceneViewport)
            down(
                Offset(
                    viewport.offsetX + 15f * viewport.scale,
                    viewport.offsetY + 15f * viewport.scale
                )
            )
            up()
        }
        compose.runOnIdle {
            assertTrue(inkItems(editor.page).isEmpty())
        }

        compose.runOnIdle { editor.undo() }
        compose.runOnIdle {
            assertEquals(1, inkItems(editor.page).size)
        }
    }

    @Test
    fun twoPointerPinchZoomsPage() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.selectMode(EditorMode.PAGE_LAYOUT)
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = {},
                    onOpenSettings = {}
                )
            }
        }
        compose.waitForIdle()
        val initialScale = requireNotNull(editor.viewports.pageViewport).scale

        compose.onNodeWithTag(EditorTestTags.PAGE_CANVAS).performTouchInput {
            val y = center.y
            down(0, Offset(center.x - 30f, y))
            advanceEventTime(20)
            down(1, Offset(center.x + 30f, y))
            advanceEventTime(20)
            moveTo(0, Offset(center.x - 60f, y))
            advanceEventTime(20)
            moveTo(1, Offset(center.x + 60f, y))
            advanceEventTime(20)
            up(0)
            up(1)
        }

        compose.runOnIdle {
            assertTrue(requireNotNull(editor.viewports.pageViewport).scale > initialScale)
        }
    }

    @Test
    fun addingAPanelFromPageLayoutUpdatesThePage() {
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
        compose.onNodeWithTag(EditorTestTags.PAGE_MODE).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(EditorTestTags.ADD_PANEL).assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals(3, editor.page.panels.size)
        }
    }

    @Test
    fun lassoDeletesSelectedInkAndUndoRestoresIt() {
        val editor = EditorStateHolder(pageWithStroke())
        editor.selectTool(EditorTool.LASSO)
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
        compose.onNodeWithTag(EditorTestTags.LASSO_SURFACE).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.LASSO_SURFACE).performTouchInput {
            val viewport = requireNotNull(editor.viewports.sceneViewport)
            fun point(x: Float, y: Float) = Offset(
                viewport.offsetX + x * viewport.scale,
                viewport.offsetY + y * viewport.scale
            )
            down(point(5f, 5f))
            advanceEventTime(20)
            moveTo(point(40f, 5f))
            advanceEventTime(20)
            moveTo(point(40f, 40f))
            advanceEventTime(20)
            moveTo(point(5f, 40f))
            advanceEventTime(20)
            up()
        }
        compose.runOnIdle {
            assertEquals(1, editor.selectedStrokeIds.size)
            editor.lasso.deleteSelection()
        }
        compose.runOnIdle {
            assertTrue(inkItems(editor.page).isEmpty())
            editor.undo()
        }
        compose.runOnIdle {
            assertEquals(1, inkItems(editor.page).size)
        }
    }

    @Test
    fun addingAMannequinFromThePalettePlacesAThreeDimensionalGuide() {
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
        compose.onNodeWithTag(EditorTestTags.MANNEQUIN_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.MANNEQUIN_ADD).performClick()
        compose.runOnIdle {
            val panel = requireNotNull(editor.activePanel)
            val guides = panel.scene.layerOfKind(LayerKind.GUIDES)?.items.orEmpty()
            assertTrue(
                guides.any {
                    it is dev.komix.core.model.ScaffoldBlock &&
                        it.spec is dev.komix.core.model.ScaffoldSpec.Mannequin3D
                }
            )
        }
    }

    @Test
    fun fillFromThePaletteAddsColourUnderTheInkLayer() {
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
        compose.onNodeWithTag(EditorTestTags.FILL_APPLY).performClick()
        compose.runOnIdle {
            val panel = requireNotNull(editor.activePanel)
            val colour = panel.scene.layerOfKind(LayerKind.COLOUR)
            val ink = panel.scene.layerOfKind(LayerKind.INK)
            assertTrue(colour?.items?.any { it is ColorFill } == true)
            assertTrue(colour!!.z < ink!!.z)
        }
    }

    @Test
    fun toneFromThePaletteAddsAProceduralFill() {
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
        compose.onNodeWithTag(EditorTestTags.TONE_APPLY).performClick()
        compose.runOnIdle {
            val panel = requireNotNull(editor.activePanel)
            val tone = panel.scene.layerOfKind(LayerKind.TONE)
            val ink = panel.scene.layerOfKind(LayerKind.INK)
            assertTrue(tone?.items?.any { it is dev.komix.core.model.ToneFill } == true)
            assertTrue(tone!!.z < ink!!.z)
        }
    }

    @Test
    fun bubbleFromThePaletteAddsEditableLettering() {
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
        compose.onNodeWithTag(EditorTestTags.BUBBLE_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.BUBBLE_ADD).performClick()
        compose.runOnIdle {
            val panel = requireNotNull(editor.activePanel)
            val lettering = panel.scene.layerOfKind(LayerKind.LETTERING)
            assertTrue(lettering?.items?.any { it is dev.komix.core.model.BubbleBlock } == true)
        }
    }

    @Test
    fun bucketToolMasksTheTappedRegion() {
        val editor = EditorStateHolder(SampleDocument.create())
        compose.setContent {
            var collapsed by remember { mutableStateOf(false) }
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = collapsed),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = { collapsed = it },
                    onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithTag(EditorTestTags.FILL_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.FILL_BUCKET).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(EditorTool.BUCKET, editor.selectedTool) }
        compose.onNodeWithTag(EditorTestTags.PALETTE_COLLAPSE).performClick()
        compose.waitForIdle()
        val viewport = requireNotNull(editor.viewports.sceneViewport)
        val sceneCentre = requireNotNull(editor.activePanel).visibleSceneBounds().center
        val screenPoint = Offset(
            viewport.offsetX + sceneCentre.x * viewport.scale,
            viewport.offsetY + sceneCentre.y * viewport.scale
        )
        compose.onNodeWithTag(EditorTestTags.BUCKET_SURFACE).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.BUCKET_SURFACE).performTouchInput {
            down(screenPoint)
            advanceEventTime(100)
            up()
        }
        compose.runOnIdle {
            val fill = requireNotNull(editor.activePanel)
                .scene
                .layerOfKind(LayerKind.COLOUR)
                ?.items
                ?.filterIsInstance<ColorFill>()
                ?.single()
            assertTrue(fill?.shape is FillShape.Mask)
        }
    }

    @Test
    fun lassoFillCreatesAPolygonFill() {
        val editor = EditorStateHolder(SampleDocument.create())
        compose.setContent {
            var collapsed by remember { mutableStateOf(false) }
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = collapsed),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = { collapsed = it },
                    onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithTag(EditorTestTags.FILL_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.FILL_LASSO).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.PALETTE_COLLAPSE).performClick()
        compose.waitForIdle()
        val viewport = requireNotNull(editor.viewports.sceneViewport)
        fun screen(x: Float, y: Float) = Offset(
            viewport.offsetX + x * viewport.scale,
            viewport.offsetY + y * viewport.scale
        )
        compose.onNodeWithTag(EditorTestTags.LASSO_FILL_SURFACE).performTouchInput {
            down(screen(80f, 80f))
            moveTo(screen(240f, 80f))
            moveTo(screen(160f, 260f))
            up()
        }
        compose.runOnIdle {
            val fill = requireNotNull(editor.activePanel)
                .scene
                .layerOfKind(LayerKind.COLOUR)!!
                .items
                .filterIsInstance<ColorFill>()
                .single()
            assertTrue(fill.shape is FillShape.Polygon)
        }
    }

    @Test
    fun pageScopeBubbleCreatesPageLettering() {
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
        compose.onNodeWithTag(EditorTestTags.BUBBLE_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.BUBBLE_SCOPE_PAGE).performClick()
        compose.onNodeWithTag(EditorTestTags.BUBBLE_ADD).performClick()
        compose.runOnIdle {
            val layer = requireNotNull(editor.page.pageLayerOfKind(LayerKind.LETTERING))
            assertTrue(layer.items.any { it is dev.komix.core.model.BubbleBlock })
        }
    }

    @Test
    fun selectToolDragsAPanelBubble() {
        val editor = EditorStateHolder(SampleDocument.create())
        compose.setContent {
            var collapsed by remember { mutableStateOf(false) }
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = collapsed),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = { collapsed = it },
                    onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithTag(EditorTestTags.BUBBLE_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.BUBBLE_ADD).performClick()
        compose.runOnIdle {
            editor.selectTool(EditorTool.SELECT)
        }
        compose.onNodeWithTag(EditorTestTags.PALETTE_COLLAPSE).performClick()
        compose.waitForIdle()
        val bubble = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.LETTERING)
                ?.items
                ?.filterIsInstance<dev.komix.core.model.BubbleBlock>()
                ?.single()
        )
        val original = bubble.bounds
        val viewport = requireNotNull(editor.viewports.sceneViewport)
        val start = Offset(
            viewport.offsetX + original.center.x * viewport.scale,
            viewport.offsetY + original.center.y * viewport.scale
        )
        compose.onNodeWithTag(EditorTestTags.SELECT_SURFACE).performTouchInput {
            down(start)
            moveTo(start + Offset(40f, 20f))
            up()
        }
        compose.runOnIdle {
            val moved = requireNotNull(editor.selectedBubbleItem()).bounds
            assertTrue(moved.x > original.x)
            assertTrue(moved.y > original.y)
        }
    }

    @Test
    fun tourEditorAddsAKeyframeAndSaves() {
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
        compose.onNodeWithTag(EditorTestTags.TOUR_TOOL).performClick()
        compose.onNodeWithTag("${EditorTestTags.TOUR_KEYFRAME}-1").performClick()
        val initial = editor.cameraTour.keyframes[1].focus
        compose.onNodeWithTag(EditorTestTags.TOUR_PREVIEW).performTouchInput {
            down(center)
            moveTo(center + Offset(40f, 0f))
            up()
        }
        compose.onNodeWithTag(EditorTestTags.TOUR_1440P).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.TOUR_FPS_60).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.TOUR_ADD_PAGE).performScrollTo().performClick()
        val previewLabel = ApplicationProvider.getApplicationContext<Context>()
            .getString(dev.komix.app.R.string.tour_preview_description)
        compose.onNodeWithContentDescription(previewLabel).fetchSemanticsNode()
        compose.onNodeWithTag(EditorTestTags.TOUR_SAVE).performClick()
        compose.runOnIdle {
            val tour = requireNotNull(editor.project.settings.cameraTour)
            assertEquals(2560, tour.widthPx)
            assertEquals(1440, tour.heightPx)
            assertEquals(60, tour.fps)
            assertTrue(tour.keyframes[1].focus != initial)
        }
    }

    @Test
    fun figureDialogAddsAPlanarHead() {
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
        compose.onNodeWithTag(EditorTestTags.MANNEQUIN_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.PLANAR_MODE).performClick()
        compose.onNodeWithTag(EditorTestTags.PLANAR_ADD).performClick()
        compose.runOnIdle {
            val guides = requireNotNull(editor.activePanel)
                .scene
                .layerOfKind(LayerKind.GUIDES)
                ?.items
                .orEmpty()
            assertTrue(
                guides.any {
                    it is dev.komix.core.model.ScaffoldBlock &&
                        it.spec is dev.komix.core.model.ScaffoldSpec.PlanarHead3D
                }
            )
        }
    }

    @Test
    fun figureDialogAddsBodyProportions() {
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
        compose.onNodeWithTag(EditorTestTags.MANNEQUIN_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.BODY_MODE).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.BODY_ADD).performClick()
        compose.runOnIdle {
            assertTrue(guideSpecs(editor).any { it is ScaffoldSpec.BodyProportions })
        }
    }

    @Test
    fun figureDialogAddsHandConstruction() {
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
        compose.onNodeWithTag(EditorTestTags.MANNEQUIN_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.HAND_MODE).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.HAND_ADD).performClick()
        compose.runOnIdle {
            assertTrue(guideSpecs(editor).any { it is ScaffoldSpec.Hand3D })
        }
    }

    @Test
    fun figureDialogAddsFootConstruction() {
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
        compose.onNodeWithTag(EditorTestTags.MANNEQUIN_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.FOOT_MODE).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.FOOT_ADD).performClick()
        compose.runOnIdle {
            assertTrue(guideSpecs(editor).any { it is ScaffoldSpec.Foot3D })
        }
    }

    private fun guideSpecs(editor: EditorStateHolder): List<ScaffoldSpec> = requireNotNull(editor.activePanel)
        .scene
        .layerOfKind(LayerKind.GUIDES)
        ?.items
        .orEmpty()
        .filterIsInstance<ScaffoldBlock>()
        .map { it.spec }

    @Test
    fun scaffoldEditDialogFlipsAndLocksGuide() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.Hand())
        val guide = requireNotNull(
            editor.activePanel
                ?.scene
                ?.layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.filterIsInstance<ScaffoldBlock>()
                ?.last()
        )
        editor.selectScaffoldAtScene(guide.bounds.center)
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
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_EDIT).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_FLIP_X).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_LOCK).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_APPLY).performClick()
        compose.runOnIdle {
            val updated = requireNotNull(editor.selectedScaffoldItem())
            assertTrue(updated.transform.flipX)
            assertTrue(updated.locked)
        }
    }

    @Test
    fun fillSwatchesExposeAccessibilityLabels() {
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
        val label = ApplicationProvider.getApplicationContext<Context>()
            .getString(dev.komix.app.R.string.fill_swatch, 1)
        compose.onNodeWithContentDescription(label).fetchSemanticsNode()
    }

    @Test
    fun focusModeHidesChromeAndCanBeExited() {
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
        compose.onNodeWithTag(EditorTestTags.FOCUS_TOGGLE).performClick()
        compose.onNodeWithTag(EditorTestTags.FOCUS_EXIT).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.FOCUS_EXIT).performClick()
        compose.onNodeWithTag(EditorTestTags.UNDO).assertIsDisplayed()
    }

    @Test
    fun largeFontScaleKeepsPrimaryControlsVisible() {
        val editor = EditorStateHolder(SampleDocument.create())
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 2f)
            ) {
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
        }
        compose.onNodeWithTag(EditorTestTags.UNDO).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.PANEL_SELECTOR).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.PEN_TOOL).assertExists()
    }

    @Test
    fun saveIndicatorReflectsEditingAndSaveLifecycle() {
        val editor = EditorStateHolder(SampleDocument.create())
        val context = ApplicationProvider.getApplicationContext<Context>()
        val saved = context.getString(R.string.save_saved)
        val unsaved = context.getString(R.string.save_unsaved)
        val saving = context.getString(R.string.save_saving)
        val failed = context.getString(R.string.save_failed)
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
        compose.onNodeWithTag(EditorTestTags.SAVE_STATE).assertTextEquals(saved)
        compose.runOnIdle { editor.panels.addGuide(ScaffoldSpec.Hand()) }
        compose.onNodeWithTag(EditorTestTags.SAVE_STATE).assertTextEquals(unsaved)
        compose.runOnIdle { editor.markSaving() }
        compose.onNodeWithTag(EditorTestTags.SAVE_STATE).assertTextEquals(saving)
        compose.runOnIdle { editor.markSaveFailed() }
        compose.onNodeWithTag(EditorTestTags.SAVE_STATE).assertTextEquals(failed)
    }

    @Test
    fun pdfSettingsDialogShowsPrintControls() {
        compose.setContent {
            KomixTheme {
                PdfExportDialog(
                    initial = PdfExportOptions(bleedPt = 9f, cropMarks = true),
                    onExport = {},
                    onDismiss = {}
                )
            }
        }
        compose.onNodeWithTag(EditorTestTags.PDF_EXPORT).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.PDF_CROP_MARKS).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.PDF_INCLUDE_GUIDES).assertIsDisplayed()
    }

    @Test
    fun selectedBubbleTextCanBeEditedAfterPlacement() {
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
        compose.onNodeWithTag(EditorTestTags.BUBBLE_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.BUBBLE_TEXT).performTextReplacement("First")
        compose.onNodeWithTag(EditorTestTags.BUBBLE_ADD).performClick()
        compose.runOnIdle {
            val bubble = requireNotNull(
                editor.activePanel?.scene
                    ?.layerOfKind(LayerKind.LETTERING)
                    ?.items
                    ?.filterIsInstance<dev.komix.core.model.BubbleBlock>()
                    ?.single()
            )
            editor.selectBubbleAtScene(bubble.bounds.center)
        }
        compose.onNodeWithTag(EditorTestTags.BUBBLE_TEXT_EDIT).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.BUBBLE_TEXT).performTextReplacement("Edited")
        compose.onNodeWithTag(EditorTestTags.BUBBLE_TEXT_APPLY).performClick()
        compose.runOnIdle {
            val bubble = requireNotNull(editor.activePanel)
                .scene
                .layerOfKind(LayerKind.LETTERING)!!
                .items
                .filterIsInstance<dev.komix.core.model.BubbleBlock>()
                .single()
            assertEquals("Edited", bubble.text)
        }
    }

    @Test
    fun layersDialogAddsASketchLayer() {
        val editor = EditorStateHolder(SampleDocument.create())
        val before = requireNotNull(editor.activePanel).scene.layers.size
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
        compose.onNodeWithTag(EditorTestTags.LAYERS).performClick()
        compose.onNodeWithTag(EditorTestTags.LAYER_ADD).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.layerKind(LayerKind.SKETCH.name)).performClick()
        compose.runOnIdle {
            val layers = requireNotNull(editor.activePanel).scene.layers
            assertEquals(before + 1, layers.size)
            assertEquals(LayerKind.SKETCH, layers.last().kind)
        }
    }

    @Test
    fun panelSettingsChangesBorderAndReadingOrder() {
        val editor = EditorStateHolder(SampleDocument.create())
        val first = editor.page.panels.sortedBy { it.readingOrder }.first().id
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
        compose.onNodeWithTag(EditorTestTags.PANEL_SETTINGS).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.borderStyle(BorderStyle.DOUBLE.name)).performClick()
        compose.onNodeWithTag(EditorTestTags.panelOrderDown(first.value)).performClick()
        compose.runOnIdle {
            assertEquals(BorderStyle.DOUBLE, requireNotNull(editor.activePanel).border.style)
            assertEquals(first, editor.page.panels.sortedBy { it.readingOrder }.last().id)
        }
    }

    @Test
    fun layoutPresetReplacesPanelGrid() {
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
        compose.onNodeWithTag(EditorTestTags.LAYOUT_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.layoutPreset("GRID_3X2")).performClick()
        compose.onNodeWithTag(EditorTestTags.LAYOUT_APPLY).performClick()
        compose.runOnIdle {
            assertEquals(6, editor.page.panels.size)
        }
    }

    @Test
    fun layersDialogTogglesVisibility() {
        val editor = EditorStateHolder(SampleDocument.create())
        val colourLayer = requireNotNull(editor.activePanel?.scene?.layerOfKind(LayerKind.COLOUR))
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
        compose.onNodeWithTag(EditorTestTags.LAYERS).performClick()
        compose.onNodeWithTag(EditorTestTags.layerVisible(colourLayer.id.value))
            .performScrollTo()
            .performClick()
        compose.runOnIdle {
            assertFalse(
                requireNotNull(editor.activePanel).scene.layer(colourLayer.id)!!.visible
            )
        }
    }

    @Test
    fun layerUpButtonReordersTheInkLayer() {
        val editor = EditorStateHolder(SampleDocument.create())
        val ink = requireNotNull(editor.activePanel?.scene?.layerOfKind(LayerKind.INK))
        val originalZ = ink.z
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
        compose.onNodeWithTag(EditorTestTags.LAYERS).performClick()
        compose.onNodeWithTag(EditorTestTags.layerUp(ink.id.value)).performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(
                requireNotNull(editor.activePanel).scene.layer(ink.id)!!.z > originalZ
            )
        }
    }

    @Test
    fun selectionTransformRotatesSelectedInk() {
        val editor = EditorStateHolder(pageWithEncodedStroke())
        val panel = requireNotNull(editor.activePanel)
        editor.lasso.selectStrokesIn(panel.id, RectPt(0f, 0f, 300f, 300f))
        val before = inkItems(editor.page).single().bounds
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
        compose.onNodeWithTag(EditorTestTags.SELECTION_TRANSFORM)
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag(EditorTestTags.SELECTION_ROTATE_RIGHT).performClick()
        compose.onNodeWithTag(EditorTestTags.SELECTION_ROTATE_APPLY).performClick()
        compose.runOnIdle {
            val after = inkItems(editor.page).single().bounds
            assertTrue(abs(after.width - before.height) < 0.01f)
            assertTrue(abs(after.height - before.width) < 0.01f)
        }
    }

    @Test
    fun selectionTransformMovesInkToAnotherPanel() {
        val editor = EditorStateHolder(pageWithEncodedStroke())
        val panel = requireNotNull(editor.activePanel)
        editor.lasso.selectStrokesIn(panel.id, RectPt(0f, 0f, 300f, 300f))
        val target = editor.page.panels[1]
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
        compose.onNodeWithTag(EditorTestTags.SELECTION_TRANSFORM)
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag(EditorTestTags.selectionMoveTo(target.id.value)).performClick()
        compose.runOnIdle {
            assertEquals(target.id, editor.activePanelId)
            assertTrue(inkItems(editor.page).isEmpty())
            val moved = requireNotNull(editor.page.panel(target.id))
                .scene
                .layerOfKind(LayerKind.INK)
                ?.items
                ?.filterIsInstance<InkStroke>()
                .orEmpty()
            assertEquals(1, moved.size)
        }
    }

    @Test
    fun bookLibraryDuplicatesActiveBook() {
        val editor = EditorStateHolder(SampleDocument.createProject())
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

        compose.onNodeWithTag(EditorTestTags.BOOK_LIBRARY).performClick()
        compose.onNodeWithTag(EditorTestTags.BOOK_TITLE_INPUT).performTextReplacement("Second book")
        compose.onNodeWithTag(EditorTestTags.CREATE_BOOK).performClick()
        compose.onNodeWithTag(EditorTestTags.BOOK_DUPLICATE).performClick()
        compose.runOnIdle {
            assertEquals(3, editor.project.structuredBooks().size)
            assertEquals(3, editor.project.pages.size)
            assertTrue(editor.project.structuredBooks().any { it.title == "Second book copy" })
        }
    }

    @Test
    fun pageNavigatorDuplicatesPage() {
        val editor = EditorStateHolder(SampleDocument.createProject())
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

        compose.onNodeWithTag(EditorTestTags.PAGE_NAVIGATOR).performClick()
        compose.onNodeWithTag(EditorTestTags.DUPLICATE_PAGE).performClick()
        compose.runOnIdle {
            assertEquals(2, editor.project.pages.size)
            assertEquals(2, editor.activeStory?.pageIds?.size)
        }
        val duplicatedId = editor.activePageId
        compose.onNodeWithTag(EditorTestTags.pageNavigatorChip(duplicatedId.value)).assertIsDisplayed()
    }

    @Test
    fun constructionDragMovesSelectedScaffold() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.selectTool(EditorTool.SELECT)
        editor.panels.addGuide(ScaffoldSpec.LoomisHead())
        val guide = requireNotNull(
            editor.activePanel?.scene
                ?.layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.filterIsInstance<ScaffoldBlock>()
                ?.last()
        )
        editor.selectScaffoldAtScene(guide.bounds.center)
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

        compose.onNodeWithTag(EditorTestTags.SELECT_SURFACE).performTouchInput {
            val viewport = requireNotNull(editor.viewports.sceneViewport)
            val start = Offset(
                viewport.offsetX + guide.bounds.centerX * viewport.scale,
                viewport.offsetY + guide.bounds.centerY * viewport.scale
            )
            down(start)
            moveTo(start + Offset(30f, 20f))
            up()
        }

        compose.runOnIdle {
            val scale = requireNotNull(editor.viewports.sceneViewport).scale
            assertEquals(
                guide.transform.xPt + 30f / scale,
                requireNotNull(editor.selectedScaffoldItem()).transform.xPt,
                0.01f
            )
            assertEquals(
                guide.transform.yPt + 20f / scale,
                requireNotNull(editor.selectedScaffoldItem()).transform.yPt,
                0.01f
            )
        }
    }

    @Test
    fun bookLibraryCreatesAndNavigatesToANewBook() {
        val editor = EditorStateHolder(SampleDocument.createProject())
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

        compose.onNodeWithTag(EditorTestTags.BOOK_LIBRARY).performClick()
        compose.onNodeWithTag(EditorTestTags.BOOK_TITLE_INPUT).performTextReplacement("Second book")
        compose.onNodeWithTag(EditorTestTags.CREATE_BOOK).performClick()
        compose.runOnIdle {
            assertEquals("Second book", editor.activeBook.title)
            assertEquals(2, editor.project.structuredBooks().size)
        }
        val newPageId = editor.activePageId
        compose.onNodeWithTag(EditorTestTags.bookPage(newPageId.value)).performClick()
        compose.runOnIdle {
            assertEquals(newPageId, editor.activePageId)
        }
    }

    private fun pageWithEncodedStroke(): ComicPage {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        val batch = MutableStrokeInputBatch()
        listOf(Point(20f, 50f), Point(120f, 50f)).forEach { point ->
            batch.add(InputToolType.STYLUS, point.x, point.y, 0L, 0f, 1f, 0f, 0f)
        }
        val output = ByteArrayOutputStream()
        batch.encode(output)
        val input = StrokePayload.of(output.toByteArray())
        val brush = BrushSpec()
        val stroke = InkStroke(
            id = ItemId("stroke-transform"),
            z = 0,
            bounds = InkAdapter.boundsOf(NewInkStroke(input, brush)),
            input = input,
            brush = brush,
            createdAt = Instant.parse("2026-12-12T00:00:00Z")
        )
        return page.mapPanel(panel.id) { it.withLayerItems(layer.id, listOf(stroke)) }
    }

    private fun pageWithStroke(): ComicPage {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        val stroke = InkStroke(
            id = ItemId("stroke-to-erase"),
            z = 0,
            bounds = RectPt(10f, 10f, 20f, 20f),
            input = StrokePayload.of(byteArrayOf(1, 2, 3)),
            brush = BrushSpec(),
            createdAt = Instant.parse("2026-12-12T00:00:00Z")
        )
        return page.mapPanel(panel.id) { it.withLayerItems(layer.id, listOf(stroke)) }
    }

    private fun inkItems(page: ComicPage): List<InkStroke> {
        val panel = page.panels.first()
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        return layer.items.filterIsInstance<InkStroke>()
    }
}
