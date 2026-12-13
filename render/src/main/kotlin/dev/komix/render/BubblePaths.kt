@file:Suppress("MagicNumber")

package dev.komix.render

import android.graphics.Path
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.RectPt
import kotlin.math.cos
import kotlin.math.sin

/** Vector path generation for bubble shapes. */
object BubblePaths {
    private const val CLOUD_SAMPLES = 72
    private const val CLOUD_LOBES = 9
    private const val CLOUD_WOBBLE = 0.06f
    private const val BURST_POINTS = 14
    private const val BURST_INNER_RATIO = 0.7f
    private const val CAPTION_RADIUS_PT = 2f

    fun path(bubble: BubbleBlock): Path = when (bubble.kind) {
        BubbleKind.SPEECH -> roundedRect(bubble.bounds, minOf(bubble.bounds.width, bubble.bounds.height) * 0.28f)
        BubbleKind.THOUGHT -> cloud(bubble.bounds)
        BubbleKind.WHISPER -> roundedRect(bubble.bounds, minOf(bubble.bounds.width, bubble.bounds.height) / 2f)
        BubbleKind.BURST -> burst(bubble.bounds)
        BubbleKind.CAPTION -> roundedRect(bubble.bounds, CAPTION_RADIUS_PT)
    }

    private fun roundedRect(bounds: RectPt, radius: Float): Path = Path().apply {
        addRoundRect(bounds.toRectF(), radius, radius, Path.Direction.CW)
    }

    private fun cloud(bounds: RectPt): Path {
        val path = Path()
        val center = bounds.center
        val radiusX = bounds.width / 2f
        val radiusY = bounds.height / 2f
        repeat(CLOUD_SAMPLES) { index ->
            val angle = index * Math.PI * 2.0 / CLOUD_SAMPLES
            val wobble = 1f + CLOUD_WOBBLE * sin(CLOUD_LOBES * angle).toFloat()
            val x = center.x + cos(angle).toFloat() * radiusX * wobble
            val y = center.y + sin(angle).toFloat() * radiusY * wobble
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun burst(bounds: RectPt): Path {
        val path = Path()
        val center = bounds.center
        val outerX = bounds.width / 2f
        val outerY = bounds.height / 2f
        repeat(BURST_POINTS * 2) { index ->
            val angle = index * Math.PI / BURST_POINTS
            val ratio = if (index % 2 == 0) 1f else BURST_INNER_RATIO
            val x = center.x + cos(angle).toFloat() * outerX * ratio
            val y = center.y + sin(angle).toFloat() * outerY * ratio
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }
}
