package dev.komix.app.settings

import android.content.pm.ActivityInfo
import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

class OrientationLockTest {
    @Test
    fun `orientation settings map to Android requests`() {
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
            OrientationLock.AUTO.requestedOrientation()
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            OrientationLock.PORTRAIT.requestedOrientation()
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
            OrientationLock.LANDSCAPE.requestedOrientation()
        )
    }
}
