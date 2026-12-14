package dev.komix.app.render

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.komix.app.data.ImportedReference
import dev.komix.app.data.SampleDocument
import dev.komix.app.editor.EditorStateHolder
import dev.komix.app.export.PageExporter
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.ReferenceImageBlock
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import dev.komix.render.ReferenceImagePainter
import java.io.ByteArrayOutputStream
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReferenceImageRenderTest {
    @Test
    fun referenceImageIsDimmedInEditorAndExcludedFromExport() {
        val imported = importedImage()
        val page = SampleDocument.createBlankPage(
            projectId = dev.komix.core.model.ProjectId("reference-project"),
            pageId = dev.komix.core.model.PageId("reference-page"),
            position = 0
        )
        val panel = page.panels.single()
        val layer = requireNotNull(panel.scene.layerOfKind(LayerKind.GUIDES))
        val image = ReferenceImageBlock(
            id = ItemId("reference-test"),
            z = 0,
            bounds = panel.frame,
            encodedImage = imported.encodedImage,
            mimeType = imported.mimeType
        )
        val referenced = page.mapPanel(panel.id) { it.withLayerItems(layer.id, listOf(image)) }
        ReferenceImagePainter.register(image.id.value, imported.preview)
        val editorBitmap = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
        PageRenderer.draw(
            android.graphics.Canvas(editorBitmap),
            referenced,
            PageRenderView(scale = 1f, offsetX = 0f, offsetY = 0f, showGuides = true)
        )
        val pixel = editorBitmap.getPixel(panel.frame.centerX.toInt(), panel.frame.centerY.toInt())
        assertEquals(255, Color.red(pixel))
        assertTrue(Color.green(pixel) in 150..180)
        assertEquals(Color.green(pixel), Color.blue(pixel))
        editorBitmap.recycle()

        val exported = PageExporter.renderPng(referenced, dpi = 72)
        val exportPixel = exported.getPixel(panel.frame.centerX.toInt(), panel.frame.centerY.toInt())
        assertTrue(Color.red(exportPixel) > 240)
        assertTrue(Color.green(exportPixel) > 240)
        assertTrue(Color.blue(exportPixel) > 240)
        exported.recycle()
    }

    @Test
    fun opacityEditIsUndoable() {
        val editor = EditorStateHolder(SampleDocument.createProject())
        editor.referenceImages.add(importedImage())

        editor.setSelectedReferenceOpacity(0.2f)
        assertEquals(0.2f, referenceOpacity(editor))
        editor.undo()
        assertEquals(0.35f, referenceOpacity(editor))
        editor.redo()
        assertEquals(0.2f, referenceOpacity(editor))
    }

    private fun referenceOpacity(editor: EditorStateHolder): Float? = editor.page.panels.first()
        .scene
        .layerOfKind(LayerKind.GUIDES)
        ?.items
        ?.filterIsInstance<ReferenceImageBlock>()
        ?.single()
        ?.opacity

    private fun importedImage(): ImportedReference {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        return ImportedReference(
            encodedImage = Base64.getEncoder().encodeToString(output.toByteArray()),
            mimeType = "image/png",
            preview = bitmap
        )
    }
}
