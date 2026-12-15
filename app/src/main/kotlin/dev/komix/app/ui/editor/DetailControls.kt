package dev.komix.app.ui.editor

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import kotlin.math.roundToInt

private const val MIN_INK_SIZE_PT = 0.5f
private const val MAX_INK_SIZE_PT = 24f
private const val BRUSH_SIZE_STEP = 0.5f
private const val PERCENT_SCALE = 100
private const val SIZE_EPSILON = 0.001f

/** Compact brush-size and zoom controls for detailed work. */
@Composable
fun DetailControls(editor: EditorStateHolder, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val brushDescription = stringResource(R.string.ink_brush_size, editor.inkSizePt)
            IconButton(
                onClick = {
                    editor.setInkSize((editor.inkSizePt - BRUSH_SIZE_STEP).coerceAtLeast(MIN_INK_SIZE_PT))
                },
                enabled = editor.inkSizePt > MIN_INK_SIZE_PT + SIZE_EPSILON,
                modifier = Modifier.testTag(EditorTestTags.BRUSH_SIZE_DECREASE)
            ) {
                Icon(
                    Icons.Outlined.Remove,
                    contentDescription = stringResource(R.string.brush_size_decrease)
                )
            }
            Text(
                text = stringResource(R.string.brush_size_short, editor.inkSizePt),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(min = 52.dp)
                    .semantics { contentDescription = brushDescription }
                    .testTag(EditorTestTags.BRUSH_SIZE_VALUE)
            )
            IconButton(
                onClick = {
                    editor.setInkSize((editor.inkSizePt + BRUSH_SIZE_STEP).coerceAtMost(MAX_INK_SIZE_PT))
                },
                enabled = editor.inkSizePt < MAX_INK_SIZE_PT - SIZE_EPSILON,
                modifier = Modifier.testTag(EditorTestTags.BRUSH_SIZE_INCREASE)
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.brush_size_increase)
                )
            }
            VerticalDivider(modifier = Modifier.height(28.dp))
            val zoomPercent = (editor.viewports.zoomRatio(editor.mode) * PERCENT_SCALE).roundToInt()
            IconButton(
                onClick = { editor.viewports.zoomOut(editor.mode) },
                enabled = editor.viewports.canZoomOut(editor.mode),
                modifier = Modifier.testTag(EditorTestTags.ZOOM_OUT)
            ) {
                Icon(
                    Icons.Outlined.ZoomOut,
                    contentDescription = stringResource(R.string.zoom_out)
                )
            }
            TextButton(
                onClick = { editor.viewports.resetZoom(editor.mode) },
                modifier = Modifier.testTag(EditorTestTags.ZOOM_RESET)
            ) {
                Text(
                    text = stringResource(R.string.zoom_percent, zoomPercent),
                    modifier = Modifier.testTag(EditorTestTags.ZOOM_VALUE)
                )
            }
            IconButton(
                onClick = { editor.viewports.zoomIn(editor.mode) },
                enabled = editor.viewports.canZoomIn(editor.mode),
                modifier = Modifier.testTag(EditorTestTags.ZOOM_IN)
            ) {
                Icon(
                    Icons.Outlined.ZoomIn,
                    contentDescription = stringResource(R.string.zoom_in)
                )
            }
        }
    }
}
