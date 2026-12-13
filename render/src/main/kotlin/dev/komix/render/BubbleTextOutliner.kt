package dev.komix.render

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.Spanned
import android.text.StaticLayout
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import dev.komix.core.model.BubbleBlock

/** Optional PDF fallback that converts text glyphs to vector outlines. */
internal object BubbleTextOutliner {
    fun draw(canvas: Canvas, bubble: BubbleBlock, text: CharSequence, layout: StaticLayout) {
        val base = BubbleFonts.typeface(bubble.style.fontId) ?: Typeface.DEFAULT
        for (line in 0 until layout.lineCount) {
            drawLine(canvas, bubble, text, layout, line, base)
        }
    }

    private fun drawLine(
        canvas: Canvas,
        bubble: BubbleBlock,
        text: CharSequence,
        layout: StaticLayout,
        line: Int,
        base: Typeface
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            textSize = bubble.textSizePt
            typeface = base
        }
        val start = layout.getLineStart(line)
        val end = layout.getLineEnd(line)
        val baseline = layout.getLineBaseline(line).toFloat()
        for (index in start until end) {
            if (text[index] == '\n') continue
            drawGlyph(canvas, text, layout, index, baseline, paint, bubble.style.textColorArgb)
        }
    }

    @Suppress("LongParameterList")
    private fun drawGlyph(
        canvas: Canvas,
        text: CharSequence,
        layout: StaticLayout,
        index: Int,
        baseline: Float,
        paint: Paint,
        textColorArgb: Int
    ) {
        paint.typeface = Typeface.create(paint.typeface, spanStyle(text, index))
        paint.color = spanColor(text, index) ?: textColorArgb
        val path = Path()
        val glyph = text.subSequence(index, index + 1).toString()
        paint.getTextPath(glyph, 0, glyph.length, layout.getPrimaryHorizontal(index), baseline, path)
        canvas.drawPath(path, paint)
    }

    private fun spanStyle(text: CharSequence, index: Int): Int {
        val spans = (text as? Spanned)?.getSpans(index, index + 1, StyleSpan::class.java)
            .orEmpty()
        return spans.lastOrNull()?.style ?: Typeface.NORMAL
    }

    private fun spanColor(text: CharSequence, index: Int): Int? {
        val spans = (text as? Spanned)
            ?.getSpans(index, index + 1, ForegroundColorSpan::class.java)
            .orEmpty()
        return spans.lastOrNull()?.foregroundColor
    }
}
