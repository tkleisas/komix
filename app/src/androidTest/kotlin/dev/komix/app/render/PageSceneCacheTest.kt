package dev.komix.app.render

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.komix.app.data.SampleDocument
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import dev.komix.render.PageSceneCache
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageSceneCacheTest {
    @After
    fun clearCache() {
        PageSceneCache.clear()
    }

    @Test
    fun cachedReplayMatchesDirectRendering() {
        val page = SampleDocument.create()
        val view = PageRenderView(scale = 0.8f, offsetX = 12f, offsetY = 8f)
        val direct = Bitmap.createBitmap(540, 760, Bitmap.Config.ARGB_8888)
        val cached = Bitmap.createBitmap(540, 760, Bitmap.Config.ARGB_8888)
        try {
            PageRenderer.draw(Canvas(direct), page, view)
            PageSceneCache.clear()
            PageSceneCache.draw(Canvas(cached), page, view)

            assertEquals(1, PageSceneCache.misses)
            val difference = averageDifference(direct, cached)
            assertTrue("Cached/direct average difference was $difference", difference < 12.0)
            PageSceneCache.draw(Canvas(cached), page, view.copy(scale = 0.9f))
            assertEquals(1, PageSceneCache.hits)
        } finally {
            direct.recycle()
            cached.recycle()
        }
    }

    @Test
    fun pageEditInvalidatesTheCache() {
        val page = SampleDocument.create()
        val view = PageRenderView(scale = 1f, offsetX = 0f, offsetY = 0f)
        val bitmap = Bitmap.createBitmap(600, 850, Bitmap.Config.ARGB_8888)
        try {
            PageSceneCache.clear()
            PageSceneCache.draw(Canvas(bitmap), page, view)
            PageSceneCache.draw(Canvas(bitmap), page, view)
            assertEquals(1, PageSceneCache.misses)

            val edited = page.copy(notes = "edited")
            PageSceneCache.draw(Canvas(bitmap), edited, view)

            assertEquals(2, PageSceneCache.misses)
        } finally {
            bitmap.recycle()
        }
    }

    private fun averageDifference(first: Bitmap, second: Bitmap): Double {
        var total = 0L
        var samples = 0
        var x = 0
        while (x < first.width) {
            var y = 0
            while (y < first.height) {
                val a = first.getPixel(x, y)
                val b = second.getPixel(x, y)
                total += abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF))
                total += abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF))
                total += abs((a and 0xFF) - (b and 0xFF))
                samples += 3
                y += 8
            }
            x += 8
        }
        return total.toDouble() / samples.coerceAtLeast(1)
    }
}
