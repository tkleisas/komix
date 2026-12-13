package dev.komix.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onOrientationChange: (OrientationLock) -> Unit,
    onExportArchive: () -> Unit,
    onImportArchive: () -> Unit,
    onRestoreLatestBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

                Text(stringResource(R.string.project_archive))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onExportArchive) {
                        Text(stringResource(R.string.export_archive))
                    }
                    TextButton(onClick = onImportArchive) {
                        Text(stringResource(R.string.import_archive))
                    }
                }
                TextButton(onClick = onRestoreLatestBackup) {
                    Text(stringResource(R.string.restore_latest_backup))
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

@Composable
private fun OrientationChip(label: String, selected: Boolean, onClick: () -> Unit, tag: String) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier.testTag(tag)
    )
}
