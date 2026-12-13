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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.TextRun

@Composable
fun BubbleDialog(onAdd: (BubbleKind, String, Boolean, List<TextRun>) -> Unit, onDismiss: () -> Unit) {
    var kind by remember { mutableStateOf(BubbleKind.SPEECH) }
    var text by remember { mutableStateOf("") }
    var pageScoped by remember { mutableStateOf(false) }
    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bubble_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.bubble_text)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(EditorTestTags.BUBBLE_TEXT)
                )
                Text(stringResource(R.string.bubble_scope))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !pageScoped,
                        onClick = { pageScoped = false },
                        label = { Text(stringResource(R.string.bubble_scope_panel)) },
                        modifier = Modifier.testTag(EditorTestTags.BUBBLE_SCOPE_PANEL)
                    )
                    FilterChip(
                        selected = pageScoped,
                        onClick = { pageScoped = true },
                        label = { Text(stringResource(R.string.bubble_scope_page)) },
                        modifier = Modifier.testTag(EditorTestTags.BUBBLE_SCOPE_PAGE)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = bold,
                        onClick = { bold = !bold },
                        label = { Text(stringResource(R.string.bubble_bold)) }
                    )
                    FilterChip(
                        selected = italic,
                        onClick = { italic = !italic },
                        label = { Text(stringResource(R.string.bubble_italic)) }
                    )
                }
                Text(stringResource(R.string.bubble_shape))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BubbleKind.entries.forEach { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = { kind = option },
                            label = { Text(stringResource(option.labelRes())) }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.bubble_hint),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val runs = if (text.isBlank()) {
                        emptyList()
                    } else {
                        listOf(TextRun(text = text, bold = bold, italic = italic))
                    }
                    onAdd(kind, text, pageScoped, runs)
                    onDismiss()
                },
                modifier = Modifier.testTag(EditorTestTags.BUBBLE_ADD)
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun BubbleKind.labelRes(): Int = when (this) {
    BubbleKind.SPEECH -> R.string.bubble_speech
    BubbleKind.THOUGHT -> R.string.bubble_thought
    BubbleKind.WHISPER -> R.string.bubble_whisper
    BubbleKind.BURST -> R.string.bubble_burst
    BubbleKind.CAPTION -> R.string.bubble_caption
}
