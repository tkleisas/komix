package dev.komix.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.komix.app.settings.SettingsRepository
import dev.komix.app.ui.KomixApp
import dev.komix.app.ui.theme.KomixTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val settingsRepository by lazy { SettingsRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                settingsRepository.settings.collect { settings ->
                    requestedOrientation = settings.orientationLock.requestedOrientation()
                }
            }
        }
        setContent {
            KomixTheme {
                KomixApp(settingsRepository = settingsRepository)
            }
        }
    }
}
