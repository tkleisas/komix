package dev.komix.app.editor

import dev.komix.app.data.SampleDocument
import dev.komix.app.ui.editor.constructionGesture
import dev.komix.core.model.LayerKind
import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import kotlin.math.hypot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ConstructionGestureTest {
    @Test
    fun `every scaffold kind supports move resize and rotate`() {
        val specs = listOf(
            ScaffoldSpec.LoomisHead(),
            ScaffoldSpec.FaceGrid(),
            ScaffoldSpec.BodyProportions(),
            ScaffoldSpec.Hand(),
            ScaffoldSpec.Foot(),
            ScaffoldSpec.LoomisHead3D(),
            ScaffoldSpec.Hand3D(),
            ScaffoldSpec.Foot3D(),
            ScaffoldSpec.PlanarHead3D(),
            ScaffoldSpec.Mannequin3D(),
            ScaffoldSpec.PlanarHead()
        )

        specs.forEach { spec ->
            val editor = EditorStateHolder(SampleDocument.create())
            editor.panels.addGuide(spec)
            val guide = lastGuide(editor)
            editor.selectScaffoldAtScene(guide.bounds.center)
            assertNotNull(editor.selectedScaffold, "Could not select ${spec.kind}")

            editor.moveSelectedConstruction(10f, 5f)
            val moved = requireNotNull(editor.selectedScaffoldItem())
            assertEquals(guide.transform.xPt + 10f, moved.transform.xPt, 0.001f, spec.kind.name)
            assertEquals(guide.transform.yPt + 5f, moved.transform.yPt, 0.001f, spec.kind.name)

            editor.resizeSelectedConstruction(1.5f)
            val resized = requireNotNull(editor.selectedScaffoldItem())
            assertEquals(guide.transform.scale * 1.5f, resized.transform.scale, 0.001f, spec.kind.name)

            editor.rotateSelectedConstruction(25f)
            val rotated = requireNotNull(editor.selectedScaffoldItem())
            assertEquals(25f, rotated.transform.rotationDegrees, 0.001f, spec.kind.name)
        }
    }

    @Test
    fun `sample Loomis guides start unlocked and transform`() {
        val editor = EditorStateHolder(SampleDocument.create())
        val guide = lastGuide(editor)
        assertTrue(!guide.locked)
        editor.selectScaffoldAtScene(guide.bounds.center)
        assertNotNull(editor.selectedScaffold)

        editor.moveSelectedConstruction(12f, 8f)
        editor.resizeSelectedConstruction(1.25f)
        editor.rotateSelectedConstruction(15f)

        val transformed = requireNotNull(editor.selectedScaffoldItem())
        assertEquals(guide.transform.xPt + 12f, transformed.transform.xPt, 0.001f)
        assertEquals(guide.transform.yPt + 8f, transformed.transform.yPt, 0.001f)
        assertEquals(guide.transform.scale * 1.25f, transformed.transform.scale, 0.001f)
        assertEquals(15f, transformed.transform.rotationDegrees, 0.001f)
    }

    @Test
    fun `rotating a scaffold updates its selection bounds`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.BodyProportions())
        val guide = lastGuide(editor)
        editor.selectScaffoldAtScene(guide.bounds.center)

        editor.rotateSelectedConstruction(90f)

        val rotated = requireNotNull(editor.selectedScaffoldItem()).bounds
        assertEquals(guide.bounds.height, rotated.width, 0.5f)
        assertEquals(guide.bounds.width, rotated.height, 0.5f)
    }

    @Test
    fun `move gesture applies each drag event as a delta`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.LoomisHead())
        val guide = lastGuide(editor)
        editor.selectScaffoldAtScene(guide.bounds.center)
        val start = guide.bounds.center

        val gesture = requireNotNull(constructionGesture(editor, start))
        assertTrue(gesture.isMove)
        gesture.apply(editor, Point(start.x + 10f, start.y + 5f))
        gesture.apply(editor, Point(start.x + 30f, start.y + 20f))

        val moved = requireNotNull(editor.selectedScaffoldItem())
        assertEquals(guide.transform.xPt + 30f, moved.transform.xPt, 0.001f)
        assertEquals(guide.transform.yPt + 20f, moved.transform.yPt, 0.001f)
    }

    @Test
    fun `resize gesture accumulates scale instead of compounding drag totals`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.LoomisHead())
        val guide = lastGuide(editor)
        editor.selectScaffoldAtScene(guide.bounds.center)
        val bounds = guide.bounds
        val center = bounds.center
        val metric = hypot(bounds.width / 2f, bounds.height / 2f)

        val gesture = requireNotNull(constructionGesture(editor, Point(bounds.right, bounds.bottom)))
        gesture.apply(editor, Point(center.x + metric * 2f, center.y))
        gesture.apply(editor, Point(center.x + metric * 3f, center.y))

        val resized = requireNotNull(editor.selectedScaffoldItem())
        assertEquals(guide.transform.scale * 3f, resized.transform.scale, 0.01f)
    }

    @Test
    fun `rotate gesture accumulates angles instead of compounding drag totals`() {
        val editor = EditorStateHolder(SampleDocument.create())
        editor.panels.addGuide(ScaffoldSpec.LoomisHead())
        val guide = lastGuide(editor)
        editor.selectScaffoldAtScene(guide.bounds.center)
        val bounds = guide.bounds
        val center = bounds.center
        val radius = 100f

        val gesture = requireNotNull(
            constructionGesture(editor, Point(bounds.centerX, bounds.y - 32f))
        )
        gesture.apply(editor, Point(center.x + radius, center.y))
        gesture.apply(editor, Point(center.x + radius, center.y + radius))

        val rotated = requireNotNull(editor.selectedScaffoldItem())
        assertEquals(135f, rotated.transform.rotationDegrees, 0.01f)
    }

    private fun lastGuide(editor: EditorStateHolder): ScaffoldBlock = requireNotNull(
        editor.activePanel
            ?.scene
            ?.layerOfKind(LayerKind.GUIDES)
            ?.items
            ?.filterIsInstance<ScaffoldBlock>()
            ?.last()
    )
}
