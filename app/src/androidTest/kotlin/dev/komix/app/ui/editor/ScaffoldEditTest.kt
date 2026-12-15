package dev.komix.app.ui.editor

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import dev.komix.app.data.SampleDocument
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.settings.AppSettings
import dev.komix.app.ui.theme.KomixTheme
import dev.komix.core.model.LayerKind
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ScaffoldEditTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun selectedLoomisHeadCanBeDeletedFromThePalette() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.selectTool(dev.komix.app.editor.EditorTool.SELECT)
        val head = lastScaffold(editor)
        val collapsed = mutableStateOf(true)
        compose.setContent {
            KomixTheme {
                EditorScreen(
                    editor = editor,
                    settings = AppSettings(paletteCollapsed = collapsed.value),
                    onPalettePlacement = { _, _ -> },
                    onPaletteCollapsed = { collapsed.value = it },
                    onOpenSettings = {}
                )
            }
        }

        compose.onNodeWithTag(EditorTestTags.SELECT_SURFACE).performTouchInput {
            val viewport = requireNotNull(editor.viewports.sceneViewport)
            val point = Offset(
                viewport.offsetX + head.bounds.centerX * viewport.scale,
                viewport.offsetY + head.bounds.centerY * viewport.scale
            )
            down(point)
            up()
        }
        compose.runOnIdle { assertTrue(editor.selectedScaffold != null) }
        compose.onNodeWithTag(EditorTestTags.PALETTE_EXPAND).performClick()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_DELETE_PALETTE)
            .performScrollTo()
            .performClick()

        compose.runOnIdle {
            val remaining = requireNotNull(editor.activePanel)
                .scene
                .layerOfKind(LayerKind.GUIDES)
                ?.items
                ?.filterIsInstance<ScaffoldBlock>()
                .orEmpty()
            assertTrue(remaining.none { it.id == head.id })
            assertNull(editor.selectedScaffold)
        }
    }

    @Test
    fun existing3DHeadOrbitCanBeEdited() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.LoomisHead3D())
        val head = lastScaffold(editor)
        editor.selectScaffoldAtScene(head.bounds.center)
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
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_PREVIEW).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_LOCK).performScrollTo()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_PREVIEW).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_ORBIT).performScrollTo().performSemanticsAction(
            SemanticsActions.SetProgress
        ) { it(60f) }
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_PITCH).performScrollTo().performSemanticsAction(
            SemanticsActions.SetProgress
        ) { it(20f) }
        compose.onNodeWithTag(EditorTestTags.SCAFFOLD_APPLY).performClick()

        compose.runOnIdle {
            val spec = editor.selectedScaffoldItem()?.spec as? ScaffoldSpec.LoomisHead3D
            assertEquals(60f, spec?.yawDegrees ?: 0f, 0.1f)
            assertEquals(20f, spec?.pitchDegrees ?: 0f, 0.1f)
        }
    }

    private fun lastScaffold(editor: EditorStateHolder): ScaffoldBlock = requireNotNull(
        editor.activePanel
            ?.scene
            ?.layerOfKind(LayerKind.GUIDES)
            ?.items
            ?.filterIsInstance<ScaffoldBlock>()
            ?.last()
    )
}
