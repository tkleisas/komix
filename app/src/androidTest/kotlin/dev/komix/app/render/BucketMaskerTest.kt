package dev.komix.app.render

import dev.komix.app.data.SampleDocument
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.editor.fillBucket
import dev.komix.core.model.ColorFill
import dev.komix.core.model.FillShape
import dev.komix.core.model.LayerKind
import dev.komix.render.BucketMasker
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BucketMaskerTest {
    @Test
    fun editorBucketFillAddsAMaskedColourFill() {
        val editor = EditorStateHolder(SampleDocument.create())
        val panel = requireNotNull(editor.activePanel)

        editor.fillBucket(panel.visibleSceneBounds().center)

        val fill = requireNotNull(editor.activePanel).scene
            .layerOfKind(LayerKind.COLOUR)!!
            .items
            .filterIsInstance<ColorFill>()
            .single()
        assertTrue(fill.shape is FillShape.Mask)
    }

    @Test
    fun emptyInkPanelProducesAMaskAtTheVisibleCentre() {
        val panel = SampleDocument.create().panels.first()

        val mask = BucketMasker.createMask(panel, panel.visibleSceneBounds().center)

        assertNotNull(mask)
        assert(mask is FillShape.Mask)
    }
}
