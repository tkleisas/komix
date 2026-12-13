package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageLayoutPresetsTest {
    private val page = PageSpec(600f, 800f)

    @Test
    fun `grid presets produce the expected panel counts`() {
        assertEquals(4, PageLayoutPresets.frames(page, PageLayoutPreset.GRID_2X2).size)
        assertEquals(6, PageLayoutPresets.frames(page, PageLayoutPreset.GRID_3X2).size)
        assertEquals(1, PageLayoutPresets.frames(page, PageLayoutPreset.SPLASH).size)
        assertEquals(3, PageLayoutPresets.frames(page, PageLayoutPreset.TOP_SPLASH).size)
    }

    @Test
    fun `preset frames stay inside the page and do not overlap`() {
        PageLayoutPreset.entries.forEach { preset ->
            val frames = PageLayoutPresets.frames(page, preset, marginPt = 30f, gutterPt = 12f)
            frames.forEach { frame ->
                assertTrue(frame.x >= 30f && frame.y >= 30f)
                assertTrue(frame.right <= page.widthPt - 30f + 0.01f)
                assertTrue(frame.bottom <= page.heightPt - 30f + 0.01f)
            }
            frames.forEachIndexed { first, a ->
                frames.drop(first + 1).forEach { b ->
                    assertTrue(!a.intersects(b))
                }
            }
        }
    }
}
