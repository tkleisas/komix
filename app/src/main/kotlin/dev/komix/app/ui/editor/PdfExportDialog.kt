package dev.komix.app.ui.editor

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
import dev.komix.app.export.PdfExportOptions
import kotlin.math.roundToInt

private const val MAX_PDF_MARGIN_PT = 36f
private const val MAX_PDF_BLEED_PT = 18f

@Composable
fun PdfExportDialog(initial: PdfExportOptions, onExport: (PdfExportOptions) -> Unit, onDismiss: () -> Unit) {
    var margin by remember { mutableFloatStateOf(initial.marginPt) }
    var bleed by remember { mutableFloatStateOf(initial.bleedPt) }
    var cropMarks by remember { mutableStateOf(initial.cropMarks) }
    var includeGuides by remember { mutableStateOf(initial.includeGuides) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pdf_settings_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(stringResource(R.string.pdf_margin, margin.roundToInt()))
                Slider(
                    value = margin,
                    onValueChange = { margin = it },
                    valueRange = 0f..MAX_PDF_MARGIN_PT,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(EditorTestTags.PDF_MARGIN)
                )
                Text(stringResource(R.string.pdf_bleed, bleed.roundToInt()))
                Slider(
                    value = bleed,
                    onValueChange = { bleed = it },
                    valueRange = 0f..MAX_PDF_BLEED_PT,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(EditorTestTags.PDF_BLEED)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = cropMarks,
                        onClick = { cropMarks = !cropMarks },
                        label = { Text(stringResource(R.string.pdf_crop_marks)) },
                        modifier = Modifier.testTag(EditorTestTags.PDF_CROP_MARKS)
                    )
                    FilterChip(
                        selected = includeGuides,
                        onClick = { includeGuides = !includeGuides },
                        label = { Text(stringResource(R.string.pdf_include_guides)) },
                        modifier = Modifier.testTag(EditorTestTags.PDF_INCLUDE_GUIDES)
                    )
                }
                Text(
                    text = stringResource(R.string.pdf_hint),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onExport(
                        PdfExportOptions(
                            includeGuides = includeGuides,
                            bleedPt = bleed,
                            cropMarks = cropMarks,
                            marginPt = margin
                        )
                    )
                },
                modifier = Modifier.testTag(EditorTestTags.PDF_EXPORT)
            ) {
                Text(stringResource(R.string.pdf_export_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
