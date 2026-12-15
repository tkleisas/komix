package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Session-local recent colour history shared by ink and fill pickers. */
class RecentColorStore {
    var colors: List<Int> by mutableStateOf(emptyList())
        private set

    fun record(colorArgb: Int) {
        colors = (listOf(colorArgb) + colors.filterNot { it == colorArgb })
            .take(MAX_RECENT_COLORS)
    }

    private companion object {
        const val MAX_RECENT_COLORS = 16
    }
}
