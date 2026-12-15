package dev.komix.app.ui.editor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.core.model.ToneKind
import dev.komix.core.model.ToneSpec

private const val MIN_COVERAGE = 0.05f
private const val MAX_COVERAGE = 0.95f
private const val MIN_FREQUENCY_LPI = 20f
private const val MAX_FREQUENCY_LPI = 100f
private const val MAX_ANGLE_DEGREES = 180f
private const val DEFAULT_COVERAGE = 0.4f
private const val DEFAULT_FREQUENCY_LPI = 60f
private const val DEFAULT_ANGLE_DEGREES = 45f
private const val PERCENT_SCALE = 100
private const val MAX_EDGE_PT = 24f

@Composable
fun FillDialog(
    initialColor: Int,
    initialExpandPt: Float,
    initialFeatherPt: Float,
    recentColors: List<Int>,
    onColorSelected: (Int) -> Unit,
    onFillColor: (Int, Float, Float) -> Unit,
    onApplyTone: (ToneSpec, Float, Float) -> Unit,
    onBucket: (Int, Float, Float) -> Unit,
    onLassoFill: (Int, Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedColor = initialColor
    var kind by remember { mutableStateOf(ToneKind.DOTS) }
    var coverage by remember { mutableFloatStateOf(DEFAULT_COVERAGE) }
    var frequency by remember { mutableFloatStateOf(DEFAULT_FREQUENCY_LPI) }
    var angle by remember { mutableFloatStateOf(DEFAULT_ANGLE_DEGREES) }
    var expandPt by remember { mutableFloatStateOf(initialExpandPt) }
    var featherPt by remember { mutableFloatStateOf(initialFeatherPt) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fill_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.fill_colour))
                EditorColorSwatches(
                    selected = selectedColor,
                    descriptionRes = R.string.fill_swatch,
                    tagPrefix = EditorTestTags.FILL_SWATCH,
                    recentColors = recentColors,
                    onSelected = onColorSelected
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            onBucket(selectedColor, expandPt, featherPt)
                            onDismiss()
                        },
                        modifier = Modifier.testTag(EditorTestTags.FILL_BUCKET)
                    ) {
                        Text(stringResource(R.string.fill_bucket))
                    }
                    TextButton(
                        onClick = {
                            onLassoFill(selectedColor, expandPt, featherPt)
                            onDismiss()
                        },
                        modifier = Modifier.testTag(EditorTestTags.FILL_LASSO)
                    ) {
                        Text(stringResource(R.string.fill_lasso))
                    }
                }
                Text(stringResource(R.string.fill_expand, expandPt))
                Slider(
                    value = expandPt,
                    onValueChange = { expandPt = it },
                    valueRange = 0f..MAX_EDGE_PT,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.fill_feather, featherPt))
                Slider(
                    value = featherPt,
                    onValueChange = { featherPt = it },
                    valueRange = 0f..MAX_EDGE_PT,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.tone_kind))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToneKind.entries.forEach { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = { kind = option },
                            label = { Text(stringResource(option.labelRes())) }
                        )
                    }
                }
                Text(stringResource(R.string.tone_coverage, (coverage * PERCENT_SCALE).toInt()))
                Slider(
                    value = coverage,
                    onValueChange = { coverage = it },
                    valueRange = MIN_COVERAGE..MAX_COVERAGE,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.tone_frequency, frequency))
                Slider(
                    value = frequency,
                    onValueChange = { frequency = it },
                    valueRange = MIN_FREQUENCY_LPI..MAX_FREQUENCY_LPI,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.tone_angle, angle.toInt()))
                Slider(
                    value = angle,
                    onValueChange = { angle = it },
                    valueRange = 0f..MAX_ANGLE_DEGREES,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.fill_bucket_hint),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.fill_hint),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        onFillColor(selectedColor, expandPt, featherPt)
                        onDismiss()
                    },
                    modifier = Modifier.testTag(EditorTestTags.FILL_APPLY)
                ) {
                    Text(stringResource(R.string.fill_apply))
                }
                TextButton(
                    onClick = {
                        onApplyTone(
                            ToneSpec(
                                kind = kind,
                                foregroundArgb = selectedColor,
                                coverage = coverage,
                                frequencyLpi = frequency,
                                angleDegrees = angle
                            ),
                            expandPt,
                            featherPt
                        )
                        onDismiss()
                    },
                    modifier = Modifier.testTag(EditorTestTags.TONE_APPLY)
                ) {
                    Text(stringResource(R.string.tone_apply))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun ToneKind.labelRes(): Int = when (this) {
    ToneKind.DOTS -> R.string.tone_dots
    ToneKind.LINES -> R.string.tone_lines
    ToneKind.CROSSHATCH -> R.string.tone_crosshatch
    ToneKind.SOLID -> R.string.tone_solid
    ToneKind.NOISE -> R.string.tone_noise
}
