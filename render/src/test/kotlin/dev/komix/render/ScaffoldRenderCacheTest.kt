package dev.komix.render

import dev.komix.core.model.ItemId
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldTransform
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

class ScaffoldRenderCacheTest {
    @AfterEach
    fun clearCache() {
        ScaffoldRenderCache.clear()
    }

    @Test
    fun `unchanged scaffold geometry reuses its display list`() {
        val block = ScaffoldBlock(
            id = ItemId("guide"),
            z = 0,
            bounds = RectPt(0f, 0f, 100f, 120f),
            spec = ScaffoldSpec.Hand(),
            transform = ScaffoldTransform(xPt = 50f, yPt = 60f)
        )

        val first = ScaffoldRenderCache.displayList(block)
        val second = ScaffoldRenderCache.displayList(block)

        assertSame(first, second)
    }

    @Test
    fun `posing invalidates the cached display list`() {
        val block = ScaffoldBlock(
            id = ItemId("guide"),
            z = 0,
            bounds = RectPt(0f, 0f, 100f, 120f),
            spec = ScaffoldSpec.Foot(),
            transform = ScaffoldTransform()
        )
        val first = ScaffoldRenderCache.displayList(block)

        val posed = block.copy(
            spec = ScaffoldSpec.Foot(showToes = false),
            transform = ScaffoldTransform(rotationDegrees = 30f)
        )
        val second = ScaffoldRenderCache.displayList(posed)

        assertNotSame(first, second)
    }
}
