package dev.komix.app.ui.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.settings.AppSettings
import dev.komix.app.settings.OrientationLock
import dev.komix.app.ui.editor.EditorTestTags
import dev.komix.core.model.PageBackground
import dev.komix.core.model.PaperTexture

@Composable
fun SettingsDialog(
    settings: AppSettings,
    pageBackground: PageBackground,
    onOrientationChange: (OrientationLock) -> Unit,
    onPaperChange: (PaperTexture, Float) -> Unit,
    onExportArchive: () -> Unit,
    onExportBookArchive: () -> Unit,
    onImportArchive: () -> Unit,
    onRestoreLatestBackup: () -> Unit,
    backupFolderSelected: Boolean,
    onChooseBackupFolder: () -> Unit,
    onClearBackupFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val paper = pageBackground as? PageBackground.Paper
    val texture = paper?.texture ?: PaperTexture.NONE
    val grain = paper?.grainStrength ?: 0f
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.screen_orientation))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrientationChip(
                        label = stringResource(R.string.orientation_auto),
                        selected = settings.orientationLock == OrientationLock.AUTO,
                        onClick = { onOrientationChange(OrientationLock.AUTO) },
                        tag = EditorTestTags.ORIENTATION_AUTO
                    )
                    OrientationChip(
                        label = stringResource(R.string.orientation_portrait),
                        selected = settings.orientationLock == OrientationLock.PORTRAIT,
                        onClick = { onOrientationChange(OrientationLock.PORTRAIT) },
                        tag = EditorTestTags.ORIENTATION_PORTRAIT
                    )
                    OrientationChip(
                        label = stringResource(R.string.orientation_landscape),
                        selected = settings.orientationLock == OrientationLock.LANDSCAPE,
                        onClick = { onOrientationChange(OrientationLock.LANDSCAPE) },
                        tag = EditorTestTags.ORIENTATION_LANDSCAPE
                    )
                }
                Text(
                    text = stringResource(R.string.orientation_hint),
                    style = MaterialTheme.typography.bodySmall
                )

                Text(stringResource(R.string.page_paper))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaperChip(
                        label = stringResource(R.string.paper_none),
                        selected = texture == PaperTexture.NONE,
                        onClick = { onPaperChange(PaperTexture.NONE, grain) },
                        tag = EditorTestTags.PAPER_NONE
                    )
                    PaperChip(
                        label = stringResource(R.string.paper_grain),
                        selected = texture == PaperTexture.GRAIN,
                        onClick = { onPaperChange(PaperTexture.GRAIN, grain.coerceAtLeast(MIN_GRAIN)) },
                        tag = EditorTestTags.PAPER_GRAIN
                    )
                    PaperChip(
                        label = stringResource(R.string.paper_fiber),
                        selected = texture == PaperTexture.FIBER,
                        onClick = { onPaperChange(PaperTexture.FIBER, grain.coerceAtLeast(MIN_GRAIN)) },
                        tag = EditorTestTags.PAPER_FIBER
                    )
                    PaperChip(
                        label = stringResource(R.string.paper_canvas),
                        selected = texture == PaperTexture.CANVAS,
                        onClick = { onPaperChange(PaperTexture.CANVAS, grain.coerceAtLeast(MIN_GRAIN)) },
                        tag = EditorTestTags.PAPER_CANVAS
                    )
                }
                Text(stringResource(R.string.paper_grain_strength, (grain * PERCENT_SCALE).toInt()))
                Slider(
                    value = grain,
                    onValueChange = { onPaperChange(texture, it) },
                    valueRange = 0f..PageBackground.Paper.MAX_GRAIN,
                    enabled = texture != PaperTexture.NONE
                )

                Text(stringResource(R.string.project_archive))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onExportArchive) {
                        Text(stringResource(R.string.export_archive))
                    }
                    TextButton(onClick = onImportArchive) {
                        Text(stringResource(R.string.import_archive))
                    }
                }
                TextButton(onClick = onExportBookArchive) {
                    Text(stringResource(R.string.export_book_archive))
                }
                TextButton(onClick = onRestoreLatestBackup) {
                    Text(stringResource(R.string.restore_latest_backup))
                }
                Text(stringResource(R.string.backup_folder))
                Text(
                    text = stringResource(
                        if (backupFolderSelected) {
                            R.string.backup_folder_selected
                        } else {
                            R.string.backup_folder_none
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = onChooseBackupFolder,
                        modifier = Modifier.testTag(EditorTestTags.BACKUP_FOLDER_CHOOSE)
                    ) {
                        Text(stringResource(R.string.choose_backup_folder))
                    }
                    if (backupFolderSelected) {
                        TextButton(
                            onClick = onClearBackupFolder,
                            modifier = Modifier.testTag(EditorTestTags.BACKUP_FOLDER_CLEAR)
                        ) {
                            Text(stringResource(R.string.clear_backup_folder))
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.backup_hint),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

private const val MIN_GRAIN = 0.08f
private const val PERCENT_SCALE = 100

@Composable
private fun PaperChip(label: String, selected: Boolean, onClick: () -> Unit, tag: String) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier.testTag(tag)
    )
}

@Composable
private fun OrientationChip(label: String, selected: Boolean, onClick: () -> Unit, tag: String) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier.testTag(tag)
    )
}
