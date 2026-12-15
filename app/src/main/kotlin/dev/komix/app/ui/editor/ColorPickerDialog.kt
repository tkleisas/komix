@file:Suppress("MagicNumber") // RGB channel bounds and masks.

package dev.komix.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import java.util.Locale

@Composable
fun ColorPickerDialog(initialColor: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    var red by remember(initialColor) { mutableIntStateOf((initialColor shr 16) and 0xFF) }
    var green by remember(initialColor) { mutableIntStateOf((initialColor shr 8) and 0xFF) }
    var blue by remember(initialColor) { mutableIntStateOf(initialColor and 0xFF) }
    var hexText by remember(initialColor) { mutableStateOf(hexOf(red, green, blue)) }

    fun setRgb(redValue: Int, greenValue: Int, blueValue: Int) {
        red = redValue.coerceIn(0, 255)
        green = greenValue.coerceIn(0, 255)
        blue = blueValue.coerceIn(0, 255)
        hexText = hexOf(red, green, blue)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.color_picker_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val previewDescription = stringResource(R.string.color_preview)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(argbOf(red, green, blue)))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .semantics { contentDescription = previewDescription }
                )
                Text(stringResource(R.string.color_red, red))
                Slider(
                    value = red.toFloat(),
                    onValueChange = { setRgb(it.toInt(), green, blue) },
                    valueRange = 0f..255f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(EditorTestTags.COLOR_RED)
                )
                Text(stringResource(R.string.color_green, green))
                Slider(
                    value = green.toFloat(),
                    onValueChange = { setRgb(red, it.toInt(), blue) },
                    valueRange = 0f..255f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(EditorTestTags.COLOR_GREEN)
                )
                Text(stringResource(R.string.color_blue, blue))
                Slider(
                    value = blue.toFloat(),
                    onValueChange = { setRgb(red, green, it.toInt()) },
                    valueRange = 0f..255f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(EditorTestTags.COLOR_BLUE)
                )
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
                            .take(HEX_LENGTH)
                            .uppercase(Locale.ROOT)
                        hexText = filtered
                        if (filtered.length == HEX_LENGTH) {
                            val parsed = filtered.toInt(16)
                            red = (parsed shr 16) and 0xFF
                            green = (parsed shr 8) and 0xFF
                            blue = parsed and 0xFF
                        }
                    },
                    singleLine = true,
                    label = { Text(stringResource(R.string.color_hex_label)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(EditorTestTags.COLOR_HEX)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(argbOf(red, green, blue)) },
                modifier = Modifier.testTag(EditorTestTags.COLOR_APPLY)
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private const val HEX_LENGTH = 6

private fun argbOf(red: Int, green: Int, blue: Int): Int = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue

private fun hexOf(red: Int, green: Int, blue: Int): String =
    String.format(Locale.ROOT, "%02X%02X%02X", red, green, blue)
