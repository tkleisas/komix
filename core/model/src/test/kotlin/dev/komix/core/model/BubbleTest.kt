package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BubbleTest {
    @Test
    fun `bubble keeps editable text and shape parameters`() {
        val bubble = BubbleBlock(
            id = ItemId("bubble"),
            z = 0,
            bounds = RectPt(10f, 20f, 160f, 90f),
            kind = BubbleKind.THOUGHT,
            text = "Hold the line!",
            textSizePt = 16f,
            tail = BubbleTail(Point(20f, 140f), style = BubbleTailStyle.CLOUD_CHAIN)
        )

        assertEquals("Hold the line!", bubble.text)
        assertEquals(BubbleKind.THOUGHT, bubble.kind)
        assertEquals(BubbleTailStyle.CLOUD_CHAIN, bubble.tail?.style)
    }

    @Test
    fun `rich text runs and font ids are retained`() {
        val bubble = BubbleBlock(
            id = ItemId("bubble"),
            z = 0,
            bounds = RectPt(0f, 0f, 100f, 50f),
            text = "Hello!",
            runs = listOf(TextRun("Hello", bold = true), TextRun("!", italic = true)),
            style = BubbleStyle(fontId = "comic-neue")
        )

        assertEquals(2, bubble.runs.size)
        assertEquals(true, bubble.runs.first().bold)
        assertEquals("comic-neue", bubble.style.fontId)
    }

    @Test
    fun `bubble resize corners respect the minimum size`() {
        val bubble = BubbleBlock(
            id = ItemId("bubble"),
            z = 0,
            bounds = RectPt(10f, 20f, 100f, 60f)
        )

        assertEquals(RectPt(20f, 30f, 90f, 50f), bubble.resized(BubbleResizeCorner.TOP_LEFT, 10f, 10f).bounds)
        assertEquals(RectPt(10f, 20f, 80f, 40f), bubble.resized(BubbleResizeCorner.BOTTOM_RIGHT, -20f, -20f).bounds)
        assertEquals(
            RectPt(10f, 20f, 100f, BubbleBlock.MIN_SIZE_PT),
            bubble.resized(BubbleResizeCorner.BOTTOM_RIGHT, 0f, -500f).bounds
        )
    }

    @Test
    fun `bubble text size and tail geometry are validated`() {
        assertFailsWith<IllegalArgumentException> {
            BubbleBlock(
                id = ItemId("bubble"),
                z = 0,
                bounds = RectPt(0f, 0f, 100f, 50f),
                textSizePt = 0f
            )
        }
        assertFailsWith<IllegalArgumentException> { BubbleTail(Point.Zero, baseWidthPt = 0f) }
        assertFailsWith<IllegalArgumentException> {
            BubbleStyle(outlineWidthPt = -1f)
        }
    }
}
