package dev.komix.app

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalizationTest {
    @Test
    fun greekResourcesAreCompleteForCoreUi() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(Locale("el", "GR"))
        }
        val greek = context.createConfigurationContext(configuration)

        assertEquals("Αναίρεση", greek.getString(R.string.undo))
        assertEquals("Ρυθμίσεις", greek.getString(R.string.settings))
        assertEquals("Καρέ %1\$d", greek.getString(R.string.panel_label))
        assertEquals("Χρώμα και τόνος", greek.getString(R.string.fill_title))
    }
}
