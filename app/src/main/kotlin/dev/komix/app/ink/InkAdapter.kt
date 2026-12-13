package dev.komix.app.ink

import androidx.ink.brush.Brush
import androidx.ink.brush.StockBrushes
import androidx.ink.storage.decode
import androidx.ink.storage.encode
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInputBatch
import dev.komix.core.model.BrushFamilyId
import dev.komix.core.model.BrushSpec
import dev.komix.core.model.InkStroke
import dev.komix.core.model.NewInkStroke
import dev.komix.core.model.RectPt
import dev.komix.core.model.StrokePayload
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max

/** Adapts AndroidX Ink strokes to the renderer-agnostic Komix model. */
object InkAdapter {
    private const val MIN_STROKE_EXTENT_PT = 0.01f

    fun toNewInkStroke(stroke: Stroke): NewInkStroke = NewInkStroke(
        input = StrokePayload.of(stroke.inputs.encodeToByteArray()),
        brush = BrushSpec(
            colorArgb = stroke.brush.colorIntArgb,
            sizePt = stroke.brush.size,
            epsilonPt = stroke.brush.epsilon,
            family = if (stroke.brush.family == StockBrushes.highlighter()) {
                BrushFamilyId.HIGHLIGHTER
            } else {
                BrushFamilyId.PRESSURE_PEN
            }
        )
    )

    fun boundsOf(stroke: NewInkStroke): RectPt {
        val batch = StrokeInputBatch.decode(ByteArrayInputStream(stroke.input.toByteArray()))
        require(batch.size > 0) { "A new ink stroke must contain at least one point" }

        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (index in 0 until batch.size) {
            val point = batch[index]
            minX = minOf(minX, point.x)
            minY = minOf(minY, point.y)
            maxX = maxOf(maxX, point.x)
            maxY = maxOf(maxY, point.y)
        }

        val padding = stroke.brush.sizePt
        val width = max(maxX - minX, MIN_STROKE_EXTENT_PT) + padding
        val height = max(maxY - minY, MIN_STROKE_EXTENT_PT) + padding
        return RectPt(
            x = minX - padding / 2f,
            y = minY - padding / 2f,
            width = width,
            height = height
        )
    }

    fun translate(stroke: InkStroke, dx: Float, dy: Float): InkStroke {
        val batch = StrokeInputBatch.decode(ByteArrayInputStream(stroke.input.toByteArray()))
        val translated = MutableStrokeInputBatch()
        for (index in 0 until batch.size) {
            val point = batch[index]
            translated.add(
                point.toolType,
                point.x + dx,
                point.y + dy,
                point.elapsedTimeMillis,
                point.strokeUnitLengthCm,
                point.pressure,
                point.tiltRadians,
                point.orientationRadians
            )
        }
        val output = ByteArrayOutputStream()
        translated.encode(output)
        return stroke.copy(
            input = StrokePayload.of(output.toByteArray()),
            bounds = stroke.bounds.translated(dx, dy)
        )
    }

    fun brush(colorArgb: Int = BrushSpec.DEFAULT_INK_COLOR, sizePt: Float = 2.5f): Brush = Brush.createWithColorIntArgb(
        family = StockBrushes.pressurePen(),
        colorIntArgb = colorArgb,
        size = sizePt,
        epsilon = BrushSpec.DEFAULT_EPSILON_PT
    )

    private fun StrokeInputBatch.encodeToByteArray(): ByteArray {
        val output = ByteArrayOutputStream()
        encode(output)
        return output.toByteArray()
    }
}
