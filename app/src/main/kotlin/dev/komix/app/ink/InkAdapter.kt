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
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import dev.komix.core.model.StrokePayload
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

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
        return boundsOf(batch, stroke.brush)
    }

    fun translate(stroke: InkStroke, dx: Float, dy: Float): InkStroke = transform(stroke) { point ->
        Point(point.x + dx, point.y + dy)
    }

    /** Rebuilds the encoded input with [transform] applied to every input point. */
    fun transform(stroke: InkStroke, transform: (Point) -> Point): InkStroke {
        val batch = StrokeInputBatch.decode(ByteArrayInputStream(stroke.input.toByteArray()))
        require(batch.size > 0) { "An ink stroke must contain at least one point" }
        val outputBatch = MutableStrokeInputBatch()
        for (index in 0 until batch.size) {
            val point = batch[index]
            val mapped = transform(Point(point.x, point.y))
            outputBatch.add(
                point.toolType,
                mapped.x,
                mapped.y,
                point.elapsedTimeMillis,
                point.strokeUnitLengthCm,
                point.pressure,
                point.tiltRadians,
                point.orientationRadians
            )
        }
        val output = ByteArrayOutputStream()
        outputBatch.encode(output)
        return stroke.copy(
            input = StrokePayload.of(output.toByteArray()),
            bounds = boundsOf(outputBatch, stroke.brush)
        )
    }

    fun rotate(stroke: InkStroke, pivot: Point, degrees: Float): InkStroke {
        if (degrees == 0f) return stroke
        val radians = Math.toRadians(degrees.toDouble())
        val cosine = cos(radians).toFloat()
        val sine = sin(radians).toFloat()
        return transform(stroke) { point ->
            val dx = point.x - pivot.x
            val dy = point.y - pivot.y
            Point(
                x = pivot.x + dx * cosine - dy * sine,
                y = pivot.y + dx * sine + dy * cosine
            )
        }
    }

    private fun boundsOf(batch: StrokeInputBatch, brush: BrushSpec): RectPt {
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

        val padding = brush.sizePt
        val width = max(maxX - minX, MIN_STROKE_EXTENT_PT) + padding
        val height = max(maxY - minY, MIN_STROKE_EXTENT_PT) + padding
        return RectPt(
            x = minX - padding / 2f,
            y = minY - padding / 2f,
            width = width,
            height = height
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
