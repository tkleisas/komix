@file:Suppress("MagicNumber")

package dev.komix.render

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.Layout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.BubbleStyle
import dev.komix.core.model.BubbleTail
import dev.komix.core.model.BubbleTailStyle
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import kotlin.math.min

/** Draws editable speech bubbles, captions, tails, and their text. */
object BubblePainter {
    private const val TEXT_PADDING_FRACTION = 0.12f
    private const val MIN_TEXT_SIZE_PT = 8f
    private const val TEXT_SIZE_STEP_PT = 1f
    private const val LINE_SPACING_MULTIPLIER = 1.05f
    private const val DASH_ON_PT = 6f
    private const val DASH_OFF_PT = 4f
    private const val CLOUD_TAIL_CIRCLES = 3
    private const val CURVE_CONTROL_FRACTION = 0.35f

    fun draw(canvas: Canvas, bubble: BubbleBlock, outlineText: Boolean = false) {
        canvas.save()
        bubble.tail?.let { drawTail(canvas, bubble.bounds, it, bubble.style) }
        val path = BubblePaths.path(bubble)
        drawShape(canvas, path, bubble.style, bubble.kind)
        drawText(canvas, bubble, outlineText)
        canvas.restore()
    }

    private fun drawShape(canvas: Canvas, path: Path, style: BubbleStyle, kind: BubbleKind) {
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
                color = style.fillArgb
            }
        )
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            color = style.outlineArgb
            strokeWidth = style.outlineWidthPt
            strokeJoin = Paint.Join.ROUND
            if (style.dashedOutline || kind == BubbleKind.WHISPER) {
                pathEffect = DashPathEffect(floatArrayOf(DASH_ON_PT, DASH_OFF_PT), 0f)
            }
        }
        canvas.drawPath(path, outline)
    }

    private fun drawTail(canvas: Canvas, bounds: RectPt, tail: BubbleTail, style: BubbleStyle) {
        if (tail.style == BubbleTailStyle.NONE) return
        if (tail.style == BubbleTailStyle.CLOUD_CHAIN) {
            drawCloudTail(canvas, bounds, tail, style)
            return
        }
        val half = min(tail.baseWidthPt / 2f, bounds.width / 3f)
        val baseY = bounds.bottom - style.outlineWidthPt
        val left = Point(bounds.centerX - half, baseY)
        val right = Point(bounds.centerX + half, baseY)
        val path = Path().apply {
            moveTo(left.x, left.y)
            if (tail.style == BubbleTailStyle.CURVED) {
                val control = controlPoint(left, tail.anchor, tail.curve)
                quadTo(control.x, control.y, tail.anchor.x, tail.anchor.y)
                val back = controlPoint(right, tail.anchor, -tail.curve)
                quadTo(back.x, back.y, right.x, right.y)
            } else {
                lineTo(tail.anchor.x, tail.anchor.y)
                lineTo(right.x, right.y)
            }
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.fillArgb })
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = style.outlineArgb
                strokeWidth = style.outlineWidthPt
                strokeJoin = Paint.Join.ROUND
            }
        )
    }

    private fun controlPoint(from: Point, to: Point, curve: Float): Point {
        val midX = (from.x + to.x) / 2f
        val midY = (from.y + to.y) / 2f
        return Point(
            x = midX + (to.y - from.y) * CURVE_CONTROL_FRACTION + curve,
            y = midY - (to.x - from.x) * CURVE_CONTROL_FRACTION
        )
    }

    private fun drawCloudTail(canvas: Canvas, bounds: RectPt, tail: BubbleTail, style: BubbleStyle) {
        val start = Point(bounds.centerX, bounds.bottom)
        repeat(CLOUD_TAIL_CIRCLES) { index ->
            val fraction = (index + 1f) / (CLOUD_TAIL_CIRCLES + 1f)
            val center = Point(
                x = start.x + (tail.anchor.x - start.x) * fraction,
                y = start.y + (tail.anchor.y - start.y) * fraction
            )
            val radius = tail.baseWidthPt * (1f - fraction) * 0.5f + 2f
            canvas.drawCircle(
                center.x,
                center.y,
                radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.fillArgb }
            )
            canvas.drawCircle(
                center.x,
                center.y,
                radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    color = style.outlineArgb
                    strokeWidth = style.outlineWidthPt
                }
            )
        }
    }

    private fun drawText(canvas: Canvas, bubble: BubbleBlock, outlineText: Boolean) {
        val text = bubbleText(bubble)
        if (text.isEmpty()) return
        val padding = min(bubble.bounds.width, bubble.bounds.height) * TEXT_PADDING_FRACTION
        val layoutWidth = (bubble.bounds.width - padding * 2f).toInt().coerceAtLeast(1)
        val layout = layoutText(bubble, text, layoutWidth, bubble.bounds.height - padding * 2f)
        canvas.save()
        canvas.translate(
            bubble.bounds.centerX - layoutWidth / 2f,
            bubble.bounds.centerY - layout.height / 2f
        )
        if (outlineText) {
            BubbleTextOutliner.draw(canvas, bubble, text, layout)
        } else {
            layout.draw(canvas)
        }
        canvas.restore()
    }

    private fun layoutText(bubble: BubbleBlock, text: CharSequence, width: Int, maxHeight: Float): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bubble.style.textColorArgb
            // StaticLayout centres each line; leave Paint alignment at LEFT so glyphs
            // are not horizontally centred twice (which shifts text left by half a line).
            textAlign = Paint.Align.LEFT
            typeface = BubbleFonts.typeface(bubble.style.fontId) ?: Typeface.DEFAULT
        }
        var size = bubble.textSizePt
        var layout = buildLayout(text, paint, width, size)
        while (layout.height > maxHeight && size > MIN_TEXT_SIZE_PT) {
            size -= TEXT_SIZE_STEP_PT
            layout = buildLayout(text, paint, width, size)
        }
        return layout
    }

    private fun bubbleText(bubble: BubbleBlock): CharSequence {
        if (bubble.runs.isEmpty()) return bubble.text
        val builder = SpannableStringBuilder()
        bubble.runs.forEach { appendRun(builder, it) }
        return builder
    }

    private fun appendRun(builder: SpannableStringBuilder, run: dev.komix.core.model.TextRun) {
        val start = builder.length
        builder.append(run.text)
        val end = builder.length
        if (run.bold || run.italic) {
            val style = when {
                run.bold && run.italic -> Typeface.BOLD_ITALIC
                run.bold -> Typeface.BOLD
                else -> Typeface.ITALIC
            }
            builder.setSpan(StyleSpan(style), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        run.colorArgb?.let { color ->
            builder.setSpan(
                ForegroundColorSpan(color),
                start,
                end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun buildLayout(text: CharSequence, paint: TextPaint, width: Int, size: Float): StaticLayout {
        paint.textSize = size
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, LINE_SPACING_MULTIPLIER)
            .setIncludePad(false)
            .build()
    }
}
