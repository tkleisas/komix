package dev.komix.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

val EDITOR_COLOR_SWATCHES = listOf(
    0xFF1A1A1A.toInt(),
    0xFFE53935.toInt(),
    0xFFFB8C00.toInt(),
    0xFFFDD835.toInt(),
    0xFF43A047.toInt(),
    0xFF1E88E5.toInt(),
    0xFF8E24AA.toInt(),
    0xFFD81B60.toInt(),
    0xFF8D6E63.toInt(),
    0xFFF5F5F5.toInt()
)

private const val SWATCH_SIZE_DP = 38
private const val SWATCH_BORDER_DP = 3

@Composable
fun EditorColorSwatches(selected: Int, descriptionRes: Int, tagPrefix: String, onSelected: (Int) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EDITOR_COLOR_SWATCHES.forEachIndexed { index, colorArgb ->
            val description = stringResource(descriptionRes, index + 1)
            val borderColor = if (colorArgb == selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
            Box(
                modifier = Modifier
                    .size(SWATCH_SIZE_DP.dp)
                    .clip(CircleShape)
                    .background(Color(colorArgb))
                    .border(SWATCH_BORDER_DP.dp, borderColor, CircleShape)
                    .semantics(mergeDescendants = true) { contentDescription = description }
                    .clickable { onSelected(colorArgb) }
                    .testTag("$tagPrefix-$index")
            )
        }
    }
}
