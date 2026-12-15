package dev.komix.app.render

import android.graphics.Bitmap
import android.graphics.Canvas
import dev.komix.app.data.SampleDocument
import dev.komix.app.export.PageExporter
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.ColorFill
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageBackground
import dev.komix.core.model.PageId
import dev.komix.core.model.PageSpec
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.PaperTexture
import dev.komix.core.model.ProjectId
import dev.komix.core.model.RectPt
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.SceneView
import dev.komix.core.model.TextRun
import dev.komix.core.model.ToneFill
import dev.komix.core.model.ToneKind
import dev.komix.core.model.ToneSpec
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val WHITE = 0xFFFFFFFF.toInt()

class ExportRenderTest {
    private val exportScale = 2f

    @Test
    fun flatColourFillAppearsInExportRendering() {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val colourLayer = requireNotNull(panel.scene.layerOfKind(LayerKind.COLOUR))
        val colour = 0xFFCC2222.toInt()
        val fill = ColorFill(
            id = ItemId("export-colour"),
            z = 0,
            bounds = panel.visibleSceneBounds(),
            colorArgb = colour
        )
        val filled = page.mapPanel(panel.id) { it.withLayerItems(colourLayer.id, listOf(fill)) }

        assertEquals(colour, centrePixel(filled))
    }

    @Test
    fun solidToneFillAppearsAboveColourInExportRendering() {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val toneLayer = requireNotNull(panel.scene.layerOfKind(LayerKind.TONE))
        val toneColor = 0xFF3366AA.toInt()
        val fill = ToneFill(
            id = ItemId("export-tone"),
            z = 0,
            bounds = panel.visibleSceneBounds(),
            tone = ToneSpec(kind = ToneKind.SOLID, foregroundArgb = toneColor, coverage = 1f)
        )
        val toned = page.mapPanel(panel.id) { it.withLayerItems(toneLayer.id, listOf(fill)) }

        assertEquals(toneColor, centrePixel(toned))
    }

    @Test
    fun bubbleTextAndOutlineAreRenderedInExport() {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val lettering = requireNotNull(panel.scene.layerOfKind(LayerKind.LETTERING))
        val bubble = dev.komix.core.model.BubbleBlock(
            id = ItemId("export-bubble"),
            z = 0,
            bounds = RectPt(60f, 40f, 180f, 100f),
            kind = dev.komix.core.model.BubbleKind.SPEECH,
            text = "HELLO",
            textSizePt = 28f
        )
        val lettered = page.mapPanel(panel.id) { it.withLayerItems(lettering.id, listOf(bubble)) }
        val bitmap = render(lettered)
        val frame = panel.frame
        var darkPixels = 0
        for (x in (frame.x + 60f).toInt() until (frame.x + 60f + 180f).toInt() step 2) {
            for (y in (frame.y + 40f).toInt() until (frame.y + 40f + 100f).toInt() step 2) {
                if (bitmap.getPixel((x * exportScale).toInt(), (y * exportScale).toInt()) != WHITE) {
                    darkPixels++
                }
            }
        }
        assertTrue(darkPixels > 0)
    }

    @Test
    fun pageScopedCaptionRendersAbovePanels() {
        val page = SampleDocument.create()
        val bubble = BubbleBlock(
            id = ItemId("page-caption"),
            z = 0,
            bounds = RectPt(180f, 360f, 240f, 70f),
            kind = BubbleKind.CAPTION,
            text = "CAPTION",
            textSizePt = 24f
        )
        val captioned = page.copy(
            pageLayers = listOf(
                SceneLayer(
                    id = LayerId("page-lettering"),
                    name = "Page lettering",
                    kind = LayerKind.LETTERING,
                    z = 0,
                    items = listOf(bubble)
                )
            )
        )
        val bitmap = render(captioned)
        var darkPixels = 0
        for (x in 180 until 420 step 2) {
            for (y in 360 until 430 step 2) {
                if (bitmap.getPixel(x * 2, y * 2) != WHITE) darkPixels++
            }
        }
        assertTrue(darkPixels > 0)
    }

    @Test
    fun paperTextureChangesExportPixels() {
        val plain = SampleDocument.create()
        val textured = plain.copy(
            background = PageBackground.Paper(
                colorArgb = 0xFFF7F4EE.toInt(),
                texture = PaperTexture.CANVAS,
                grainStrength = 0.35f
            )
        )
        val plainBitmap = render(plain)
        val texturedBitmap = render(textured)
        var differences = 0
        for (x in 5 until 30) {
            for (y in 5 until 30) {
                if (plainBitmap.getPixel(x, y) != texturedBitmap.getPixel(x, y)) differences++
            }
        }
        assertTrue(differences > 0)
    }

    @Test
    fun bubbleTextIsHorizontallyCentredInsideTheBubble() {
        val page = SampleDocument.create()
        val bounds = RectPt(150f, 330f, 260f, 80f)
        val bubble = BubbleBlock(
            id = ItemId("centred-caption"),
            z = 0,
            bounds = bounds,
            kind = BubbleKind.CAPTION,
            text = "WIDE CENTRED TEXT",
            textSizePt = 24f
        )
        val captioned = page.copy(
            pageLayers = listOf(
                SceneLayer(
                    id = LayerId("centred-lettering"),
                    name = "Lettering",
                    kind = LayerKind.LETTERING,
                    z = 0,
                    items = listOf(bubble)
                )
            )
        )
        val bitmap = render(captioned)
        val inset = 10f
        val x0 = ((bounds.x + inset) * exportScale).roundToInt()
        val x1 = ((bounds.right - inset) * exportScale).roundToInt()
        val y0 = ((bounds.y + inset) * exportScale).roundToInt()
        val y1 = ((bounds.bottom - inset) * exportScale).roundToInt()
        var minX = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        for (y in y0..y1) {
            for (x in x0..x1) {
                val pixel = bitmap.getPixel(x, y)
                val red = (pixel shr 16) and 0xFF
                val green = (pixel shr 8) and 0xFF
                val blue = pixel and 0xFF
                if (red < 100 && green < 100 && blue < 100) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                }
            }
        }
        assertTrue("Bubble text should render inside its interior", maxX >= minX)
        val textCentre = (minX + maxX) / 2f
        val bubbleCentre = bounds.centerX * exportScale
        assertTrue(
            "Text centre $textCentre should match bubble centre $bubbleCentre",
            kotlin.math.abs(textCentre - bubbleCentre) <= 4f * exportScale
        )
    }

    @Test
    fun richTextRunsRenderWithTheirOwnColour() {
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val lettering = requireNotNull(panel.scene.layerOfKind(LayerKind.LETTERING))
        val bubble = dev.komix.core.model.BubbleBlock(
            id = ItemId("rich-bubble"),
            z = 0,
            bounds = RectPt(60f, 40f, 180f, 100f),
            text = "RICH",
            textSizePt = 30f,
            runs = listOf(TextRun("RICH", bold = true, colorArgb = 0xFFFF0000.toInt()))
        )
        val rendered = page.mapPanel(panel.id) { it.withLayerItems(lettering.id, listOf(bubble)) }
        val bitmap = render(rendered)
        val frame = panel.frame
        var redPixels = 0
        for (x in (frame.x + 60f).toInt() until (frame.x + 240f).toInt()) {
            for (y in (frame.y + 40f).toInt() until (frame.y + 140f).toInt()) {
                val pixel = bitmap.getPixel((x * exportScale).toInt(), (y * exportScale).toInt())
                val red = (pixel shr 16) and 0xFF
                val green = (pixel shr 8) and 0xFF
                val blue = pixel and 0xFF
                if (red > 180 && green < 100 && blue < 100) redPixels++
            }
        }
        assertTrue(redPixels > 0)
    }

    @Test
    fun toneExportWorksAt300And600Dpi() {
        val page = smallTonePage()
        val toneColor = 0xFF224466.toInt()

        for (dpi in listOf(300, 600)) {
            val bitmap = PageExporter.renderPng(page, dpi)
            try {
                assertEquals(
                    (148f * dpi / 72f).toInt() + 1,
                    bitmap.width
                )
                val pixel = bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
                assertEquals(toneColor, pixel)
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun smallTonePage(): ComicPage {
        val frame = RectPt(0f, 0f, 148f, 210f)
        val tone = ToneFill(
            id = ItemId("tone"),
            z = 0,
            bounds = frame,
            tone = ToneSpec(
                kind = ToneKind.SOLID,
                foregroundArgb = 0xFF224466.toInt(),
                coverage = 1f
            )
        )
        return ComicPage(
            id = PageId("tone-page"),
            projectId = ProjectId("tone-project"),
            position = 0,
            spec = PageSpec(148f, 210f),
            background = PageBackground.Paper(0xFFFFFFFF.toInt()),
            panels = listOf(
                Panel(
                    id = PanelId("tone-panel"),
                    frame = frame,
                    z = 0,
                    readingOrder = 0,
                    scene = PanelScene(
                        background = dev.komix.core.model.SceneBackground.White,
                        view = SceneView(),
                        layers = listOf(
                            SceneLayer(
                                id = LayerId("tone-layer"),
                                name = "Tone",
                                kind = LayerKind.TONE,
                                z = 1,
                                items = listOf(tone)
                            ),
                            SceneLayer(
                                id = LayerId("ink-layer"),
                                name = "Ink",
                                kind = LayerKind.INK,
                                z = 2
                            )
                        )
                    )
                )
            )
        )
    }

    private fun centrePixel(page: ComicPage): Int = render(page).let { bitmap ->
        val panel = page.panels.first()
        bitmap.getPixel(
            (panel.frame.centerX * exportScale).roundToInt(),
            (panel.frame.centerY * exportScale).roundToInt()
        )
    }

    private fun render(page: ComicPage): Bitmap {
        val width = (page.spec.widthPt * exportScale).roundToInt()
        val height = (page.spec.heightPt * exportScale).roundToInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        PageRenderer.draw(
            canvas = Canvas(bitmap),
            page = page,
            view = PageRenderView(scale = exportScale, offsetX = 0f, offsetY = 0f, showGuides = false)
        )
        return bitmap
    }
}
