package dev.komix.render

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import dev.komix.core.model.PageBackground
import dev.komix.core.model.PageSpec
import dev.komix.core.model.PaperTexture
import java.util.Random
import kotlin.math.roundToInt

/** Draws deterministic paper grain/fibre/canvas texture over the page stock. */
object PaperTexturePainter {
    private const val TILE_PX = 48
    private const val TILE_PT = 24f
    private const val ALPHA_MAX = 255f
    private const val TEXTURE_ALPHA = 70
    private const val OPAQUE_ALPHA = 255
    private const val GRAIN_SPECK_STEP = 7
    private const val FIBRE_MAX_EXTRA = 5
    private const val CANVAS_GRID_STEP = 6
    private const val NOISE_SEED = 0x50415045L
    private val cache = HashMap<PaperTexture, Bitmap>()

    fun draw(canvas: Canvas, spec: PageSpec, background: PageBackground.Paper) {
        if (background.texture == PaperTexture.NONE || background.grainStrength <= 0f) return
        val tile = cache.getOrPut(background.texture) { createTile(background.texture) }
        val shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
            setLocalMatrix(
                Matrix().apply {
                    setScale(TILE_PT / TILE_PX, TILE_PT / TILE_PX)
                }
            )
        }
        val paint = Paint().apply {
            this.shader = shader
            alpha = (background.grainStrength * ALPHA_MAX).roundToInt().coerceIn(0, OPAQUE_ALPHA)
        }
        canvas.drawRect(0f, 0f, spec.widthPt, spec.heightPt, paint)
    }

    private fun createTile(texture: PaperTexture): Bitmap {
        val bitmap = Bitmap.createBitmap(TILE_PX, TILE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF000000.toInt()
            alpha = TEXTURE_ALPHA
            strokeWidth = 1f
        }
        when (texture) {
            PaperTexture.GRAIN -> drawGrain(canvas, paint)
            PaperTexture.FIBER -> drawFiber(canvas, paint)
            PaperTexture.CANVAS -> drawCanvas(canvas, paint)
            PaperTexture.NONE -> Unit
        }
        return bitmap
    }

    private fun drawGrain(canvas: Canvas, paint: Paint) {
        val random = Random(NOISE_SEED)
        repeat(TILE_PX * TILE_PX / GRAIN_SPECK_STEP) {
            val x = random.nextInt(TILE_PX).toFloat()
            val y = random.nextInt(TILE_PX).toFloat()
            canvas.drawPoint(x, y, paint)
        }
    }

    private fun drawFiber(canvas: Canvas, paint: Paint) {
        val random = Random(NOISE_SEED)
        repeat(TILE_PX / 2) {
            val x = random.nextInt(TILE_PX).toFloat()
            val y = random.nextInt(TILE_PX).toFloat()
            val length = (2 + random.nextInt(FIBRE_MAX_EXTRA)).toFloat()
            if (random.nextBoolean()) {
                canvas.drawLine(x, y, (x + length) % TILE_PX, y, paint)
            } else {
                canvas.drawLine(x, y, x, (y + length) % TILE_PX, paint)
            }
        }
    }

    private fun drawCanvas(canvas: Canvas, paint: Paint) {
        for (offset in 0 until TILE_PX step CANVAS_GRID_STEP) {
            canvas.drawLine(offset.toFloat(), 0f, offset.toFloat(), TILE_PX.toFloat(), paint)
            canvas.drawLine(0f, offset.toFloat(), TILE_PX.toFloat(), offset.toFloat(), paint)
        }
    }
}
