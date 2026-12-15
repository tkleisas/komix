package dev.komix.app.settings

import android.content.pm.ActivityInfo

/** App preference; never part of the project document or its archive. */
enum class OrientationLock {
    AUTO,
    PORTRAIT,
    LANDSCAPE;

    fun requestedOrientation(): Int = when (this) {
        AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    }
}

data class AppSettings(
    val orientationLock: OrientationLock = OrientationLock.AUTO,
    val paletteX: Float = 0.72f,
    val paletteY: Float = 0.02f,
    val paletteCollapsed: Boolean = true,
    val paletteVertical: Boolean = false,
    val backupTreeUri: String? = null
)
