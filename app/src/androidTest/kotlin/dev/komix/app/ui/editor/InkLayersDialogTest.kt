package dev.komix.app.ui.editor

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import dev.komix.app.data.SampleDocument
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.settings.AppSettings
import dev.komix.app.ui.theme.KomixTheme
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.ComicPage
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.RectPt
import dev.komix.core.model.StrokePayload
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class InkLayersDialogTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun inkLayersDialogUpdatesInkColourAndBrushSize() {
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
        compose.onNodeWithTag(EditorTestTags.LAYERS).performClick()
        compose.onNodeWithTag("${EditorTestTags.INK_SWATCH}-4").performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.INK_BRUSH_SIZE).performSemanticsAction(
            SemanticsActions.SetProgress
        ) { it(12f) }
        compose.runOnIdle {
            assertEquals(EDITOR_COLOR_SWATCHES[4], editor.inkColorArgb)
            assertEquals(12f, editor.inkSizePt, 0.01f)
        }
    }

    @Test
    fun inkLayersDialogOffersSelectionActions() {
        val editor = EditorStateHolder(pageWithStroke())
        val panel = requireNotNull(editor.activePanel)
        editor.lasso.selectStrokesIn(panel.id, RectPt(0f, 0f, 40f, 40f))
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
        compose.onNodeWithTag(EditorTestTags.INK_TRANSFORM_SELECTION)
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag(EditorTestTags.SELECTION_ROTATE_APPLY).assertIsDisplayed()
    }

    @Test
    fun collapsedPaletteInkDotOpensInkLayers() {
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
        compose.onNodeWithTag(EditorTestTags.INK_LAYERS_MINI).performClick()
        compose.onNodeWithTag("${EditorTestTags.INK_SWATCH}-0").assertExists()
    }

    private fun pageWithStroke(): ComicPage {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.INK))
        val stroke = InkStroke(
            id = ItemId("stroke-ink-layers"),
            z = 0,
            bounds = RectPt(10f, 10f, 20f, 20f),
            input = StrokePayload.of(byteArrayOf(1, 2, 3)),
            brush = BrushSpec(),
            createdAt = Instant.parse("2026-12-12T00:00:00Z")
        )
        return page.mapPanel(panel.id) { it.withLayerItems(layer.id, listOf(stroke)) }
    }
}
