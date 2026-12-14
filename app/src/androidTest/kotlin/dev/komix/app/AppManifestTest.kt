package dev.komix.app

import android.content.pm.ApplicationInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppManifestTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun launcherIconIsConfigured() {
        val applicationInfo = context.packageManager.getApplicationInfo(context.packageName, 0)

        assertNotEquals(0, applicationInfo.icon)
    }

    @Test
    fun projectDataDoesNotUseCloudBackup() {
        val applicationInfo = context.packageManager.getApplicationInfo(context.packageName, 0)

        assertFalse(applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP != 0)
    }
}
