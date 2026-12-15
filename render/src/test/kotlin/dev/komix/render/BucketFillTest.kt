package dev.komix.render

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class BucketFillTest {
    @Test
    fun `fill stops at blocked pixels`() {
        val width = 7
        val height = 5
        val blocked = BooleanArray(width * height)
        for (y in 0 until height) blocked[y * width + 3] = true

        val filled = BucketFill.fill(blocked, width, height, startX = 1, startY = 2)

        assertEquals(15, filled.count { it })
        assertTrue(filled[2 * width + 2])
        assertFalse(filled[2 * width + 3])
        assertFalse(filled[2 * width + 4])
    }

    @Test
    fun `fill from a blocked pixel does nothing`() {
        val blocked = BooleanArray(9)
        blocked[4] = true

        val filled = BucketFill.fill(blocked, 3, 3, startX = 1, startY = 1)

        assertFalse(filled.any { it })
    }

    @Test
    fun `dilation closes a one-pixel gap`() {
        val width = 7
        val height = 5
        val blocked = BooleanArray(width * height)
        for (y in 0 until height) {
            blocked[y * width + 3] = true
        }
        blocked[2 * width + 3] = false

        val dilated = BucketFill.dilate(blocked, width, height, radius = 1)
        val filled = BucketFill.fill(dilated, width, height, startX = 1, startY = 2)

        assertEquals(10, filled.count { it })
        assertFalse(filled[2 * width + 4])
    }

    @Test
    fun `expanded fill reaches the ink boundary without crossing it`() {
        val width = 10
        val height = 5
        val boundary = BooleanArray(width * height)
        for (y in 0 until height) boundary[y * width + 6] = true
        val blocked = BucketFill.dilate(boundary, width, height, radius = 2)
        val filled = BucketFill.fill(blocked, width, height, startX = 0, startY = 2)
        val reached = BucketFill.dilate(filled, width, height, radius = 3)

        assertTrue(reached[2 * width + 6])
        assertFalse(reached[2 * width + 7])
        assertTrue(reached[2 * width + 5])
    }

    @Test
    fun `dilation expands a single boundary pixel`() {
        val dilated = BucketFill.dilate(
            booleanArrayOf(false, false, false, false, true, false, false, false, false),
            3,
            3,
            1
        )

        assertEquals(9, dilated.count { it })
    }
}
