package dev.komix.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.komix.app.R

private const val SWATCH_SIZE_DP = 38
private const val SWATCH_BORDER_DP = 3
private const val CUSTOM_DOT_DP = 18

@Composable
fun EditorColorSwatches(
    selected: Int,
    descriptionRes: Int,
    tagPrefix: String,
    recentColors: List<Int>,
    onSelected: (Int) -> Unit
) {
    var preset by remember { mutableStateOf(ColorPalettePreset.ESSENTIALS) }
    var showCustomPicker by remember { mutableStateOf(false) }
    val colors = if (preset == ColorPalettePreset.RECENT) recentColors else preset.colors

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ColorPalettePreset.entries.forEach { option ->
                FilterChip(
                    selected = preset == option,
                    onClick = { preset = option },
                    label = { Text(stringResource(option.labelRes)) },
                    modifier = Modifier.testTag(EditorTestTags.paletteGroup(tagPrefix, option.name))
                )
            }
        }
        if (colors.isEmpty()) {
            Text(
                text = stringResource(R.string.recent_colors_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                colors.forEachIndexed { index, colorArgb ->
                    ColorSwatch(
                        colorArgb = colorArgb,
                        selected = colorArgb == selected,
                        description = stringResource(descriptionRes, index + 1),
                        tag = "$tagPrefix-$index",
                        onSelected = { onSelected(colorArgb) }
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            val description = stringResource(R.string.color_custom)
            TextButton(
                onClick = { showCustomPicker = true },
                modifier = Modifier
                    .semantics { contentDescription = description }
                    .testTag(EditorTestTags.paletteCustom(tagPrefix))
            ) {
                Box(
                    modifier = Modifier
                        .size(CUSTOM_DOT_DP.dp)
                        .clip(CircleShape)
                        .background(Color(selected))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(description)
            }
        }
    }

    if (showCustomPicker) {
        ColorPickerDialog(
            initialColor = selected,
            onConfirm = { colorArgb ->
                showCustomPicker = false
                onSelected(colorArgb)
            },
            onDismiss = { showCustomPicker = false }
        )
    }
}

@Composable
private fun ColorSwatch(colorArgb: Int, selected: Boolean, description: String, tag: String, onSelected: () -> Unit) {
    val borderColor = if (selected) {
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
            .clickable { onSelected() }
            .testTag(tag)
    )
}
