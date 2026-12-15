package dev.komix.app.ui.editor

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.komix.app.data.SampleDocument
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.settings.AppSettings
import dev.komix.app.ui.theme.KomixTheme
import dev.komix.core.model.LayerKind
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ScaffoldPreviewTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun previewStaysVisibleWhileSettingsScroll() {
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = EditorStateHolder(SampleDocument.create()),
                    settings = AppSettings(paletteCollapsed = false),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = {},
                    onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithTag(EditorTestTags.MANNEQUIN_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_PREVIEW).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.CUSTOM_POSE_NAME).performScrollTo()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_PREVIEW).assertIsDisplayed()
    }

    @Test
    fun viewPresetSetsPlanarHeadOrbitBeforeAdding() {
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
        compose.onNodeWithTag(EditorTestTags.PLANAR_MODE).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.VIEW_PRESET_PROFILE).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_PREVIEW).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.PLANAR_ADD).performClick()

        compose.runOnIdle {
            val guide = requireNotNull(
                editor.activePanel
                    ?.scene
                    ?.layerOfKind(LayerKind.GUIDES)
                    ?.items
                    ?.filterIsInstance<ScaffoldBlock>()
                    ?.last()
            )
            val spec = guide.spec as? ScaffoldSpec.PlanarHead3D
            assertEquals(90f, spec?.yawDegrees ?: 0f, 0.1f)
            assertEquals(0f, spec?.pitchDegrees ?: 1f, 0.1f)
        }
    }

    @Test
    fun handAndFootModesExposeLeftAndRightSides() {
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
        compose.onNodeWithTag(EditorTestTags.limbSide("hand", "LEFT"))
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag(EditorTestTags.HAND_ADD).performClick()
        compose.runOnIdle {
            val hand = requireNotNull(
                editor.activePanel?.scene
                    ?.layerOfKind(LayerKind.GUIDES)
                    ?.items
                    ?.filterIsInstance<ScaffoldBlock>()
                    ?.last()
            ).spec as? ScaffoldSpec.Hand3D
            assertEquals("LEFT", hand?.side?.name)
        }

        compose.onNodeWithTag(EditorTestTags.MANNEQUIN_TOOL).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.FOOT_MODE).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.limbSide("foot", "RIGHT"))
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag(EditorTestTags.FOOT_ADD).performClick()
        compose.runOnIdle {
            val foot = requireNotNull(
                editor.activePanel?.scene
                    ?.layerOfKind(LayerKind.GUIDES)
                    ?.items
                    ?.filterIsInstance<ScaffoldBlock>()
                    ?.last()
            ).spec as? ScaffoldSpec.Foot3D
            assertEquals("RIGHT", foot?.side?.name)
        }
    }

    @Test
    fun loomisModeAddsTheSelectedHeadView() {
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
        compose.onNodeWithTag(EditorTestTags.LOOMIS_MODE).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_PREVIEW).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.LOOMIS_ADD).performClick()
        compose.runOnIdle {
            val guide = requireNotNull(
                editor.activePanel
                    ?.scene
                    ?.layerOfKind(LayerKind.GUIDES)
                    ?.items
                    ?.filterIsInstance<ScaffoldBlock>()
                    ?.last()
            )
            assertTrue(guide.spec is ScaffoldSpec.LoomisHead3D)
            assertTrue(!guide.locked)
        }
    }
}
