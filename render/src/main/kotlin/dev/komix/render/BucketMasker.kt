package dev.komix.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.util.Base64
import dev.komix.core.model.FillShape
import dev.komix.core.model.LayerKind
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelScene
import dev.komix.core.model.Point
import dev.komix.core.model.SceneBackground
import dev.komix.render.BucketFill
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.min

/** Rasterises the ink layer and flood-fills a bucket mask at working resolution. */
object BucketMasker {
    private const val MAX_MASK_PX = 512
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val BLACK = 0xFF000000.toInt()
    private const val GAP_RADIUS_PX = 2
    private const val FILL_REACH_RADIUS_PX = GAP_RADIUS_PX + 1
    private const val PNG_QUALITY = 100

    @Suppress("ReturnCount")
    fun createMask(panel: Panel, startScenePoint: Point): FillShape.Mask? {
        val visible = panel.visibleSceneBounds()
        val scale = min(
            MAX_MASK_PX / visible.width,
            MAX_MASK_PX / visible.height
        ).coerceAtMost(2f)
        val width = ceil(visible.width * scale).toInt().coerceAtLeast(1)
        val height = ceil(visible.height * scale).toInt().coerceAtLeast(1)
        val startX = ((startScenePoint.x - visible.x) * scale).toInt()
        val startY = ((startScenePoint.y - visible.y) * scale).toInt()
        if (startX !in 0 until width || startY !in 0 until height) return null
        val boundary = renderBoundary(panel, visible.x, visible.y, scale, width, height)
        val blocked = BucketFill.dilate(boundary, width, height, GAP_RADIUS_PX)
        val filled = BucketFill.fill(blocked, width, height, startX, startY)
        if (!filled[startY * width + startX]) return null
        // Expand back by the gap radius plus one pixel so the painted mask reaches
        // the actual ink boundary instead of stopping short of the line.
        val reached = BucketFill.dilate(filled, width, height, FILL_REACH_RADIUS_PX)
        return FillShape.Mask(encodeMask(reached, width, height))
    }

    private fun renderBoundary(
        panel: Panel,
        originX: Float,
        originY: Float,
        scale: Float,
        width: Int,
        height: Int
    ): BooleanArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(WHITE)
            val inkOnly = PanelScene(
                background = SceneBackground.Transparent,
                view = panel.scene.view,
                layers = panel.scene.layers.filter { it.kind == LayerKind.INK }
            )
            SceneRenderer.draw(
                canvas = canvas,
                scene = inkOnly,
                view = SceneRenderView(
                    scale = scale,
                    offsetX = -originX * scale,
                    offsetY = -originY * scale,
                    showGuides = false
                )
            )
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            return BooleanArray(pixels.size) { index -> pixels[index] != WHITE }
        } finally {
            bitmap.recycle()
        }
    }

    private fun encodeMask(filled: BooleanArray, width: Int, height: Int): String {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val pixels = IntArray(filled.size) { index ->
                if (filled[index]) BLACK else Color.TRANSPARENT
            }
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            val output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)
            return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        } finally {
            bitmap.recycle()
        }
    }
}
