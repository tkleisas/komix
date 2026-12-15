package dev.komix.app.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "komix_settings")

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { preferences ->
        AppSettings(
            orientationLock = preferences[ORIENTATION_KEY]
                ?.let { raw -> OrientationLock.entries.firstOrNull { it.name == raw } }
                ?: OrientationLock.AUTO,
            paletteX = preferences[PALETTE_X_KEY] ?: 0.72f,
            paletteY = preferences[PALETTE_Y_KEY] ?: 0.02f,
            paletteCollapsed = preferences[PALETTE_COLLAPSED_KEY] ?: true,
            paletteVertical = preferences[PALETTE_VERTICAL_KEY] ?: false,
            backupTreeUri = preferences[BACKUP_TREE_URI_KEY]
        )
    }

    suspend fun setOrientationLock(lock: OrientationLock) {
        context.settingsDataStore.edit { preferences ->
            preferences[ORIENTATION_KEY] = lock.name
        }
    }

    suspend fun setPalettePlacement(x: Float, y: Float) {
        context.settingsDataStore.edit { preferences ->
            preferences[PALETTE_X_KEY] = x.coerceIn(0f, 1f)
            preferences[PALETTE_Y_KEY] = y.coerceIn(0f, 1f)
        }
    }

    suspend fun setPaletteVertical(vertical: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[PALETTE_VERTICAL_KEY] = vertical
        }
    }

    suspend fun setPaletteCollapsed(collapsed: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[PALETTE_COLLAPSED_KEY] = collapsed
        }
    }

    suspend fun setBackupTreeUri(uri: String?) {
        context.settingsDataStore.edit { preferences ->
            if (uri == null) {
                preferences.remove(BACKUP_TREE_URI_KEY)
            } else {
                preferences[BACKUP_TREE_URI_KEY] = uri
            }
        }
    }

    private companion object {
        val ORIENTATION_KEY = stringPreferencesKey("orientation_lock")
        val PALETTE_X_KEY = floatPreferencesKey("palette_x")
        val PALETTE_Y_KEY = floatPreferencesKey("palette_y")
        val PALETTE_COLLAPSED_KEY = booleanPreferencesKey("palette_collapsed")
        val PALETTE_VERTICAL_KEY = booleanPreferencesKey("palette_vertical")
        val BACKUP_TREE_URI_KEY = stringPreferencesKey("backup_tree_uri")
    }
}
