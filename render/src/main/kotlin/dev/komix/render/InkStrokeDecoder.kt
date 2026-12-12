package dev.komix.render

import androidx.ink.brush.Brush
import androidx.ink.brush.BrushFamily
import androidx.ink.brush.StockBrushes
import androidx.ink.storage.decode
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInputBatch
import dev.komix.core.model.BrushFamilyId
import dev.komix.core.model.InkStroke
import java.io.ByteArrayInputStream

/** Decodes persisted vector ink for the shared dry-stroke renderer. */
object InkStrokeDecoder {
    fun decode(stroke: InkStroke): Stroke? = runCatching {
        val inputs = StrokeInputBatch.decode(ByteArrayInputStream(stroke.input.toByteArray()))
        val brush = Brush.createWithColorIntArgb(
            family = stroke.brush.family.toInkFamily(),
            colorIntArgb = stroke.brush.colorArgb,
            size = stroke.brush.sizePt,
            epsilon = stroke.brush.epsilonPt
        )
        Stroke(brush = brush, inputs = inputs)
    }.getOrNull()

    private fun BrushFamilyId.toInkFamily(): BrushFamily = when (this) {
        BrushFamilyId.PRESSURE_PEN -> StockBrushes.pressurePen()
        BrushFamilyId.HIGHLIGHTER -> StockBrushes.highlighter()
    }
}
