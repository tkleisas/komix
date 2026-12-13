package dev.komix.app

import android.content.Context
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.komix.render.BubbleFonts
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BundledFontTest {
    @Test
    fun comicNeueFontAndLicenseAreBundled() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val typeface = ResourcesCompat.getFont(context, R.font.comic_neue_regular)
        assertNotNull(typeface)
        BubbleFonts.register("comic-neue-test", requireNotNull(typeface))
        assertNotNull(BubbleFonts.typeface("comic-neue-test"))

        val license = context.assets.open("licenses/ComicNeue-OFL.txt").use { it.readBytes() }
        assertTrue(license.isNotEmpty())
    }
}
