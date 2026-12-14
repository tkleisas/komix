package dev.komix.app.ui.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder

@Composable
fun BookLibraryDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    var newTitle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.books)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text(stringResource(R.string.new_book_title)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(EditorTestTags.BOOK_TITLE_INPUT)
                    )
                    TextButton(
                        onClick = {
                            editor.bookManager.createBook(newTitle)
                            newTitle = ""
                        },
                        enabled = newTitle.isNotBlank(),
                        modifier = Modifier.testTag(EditorTestTags.CREATE_BOOK)
                    ) {
                        Text(stringResource(R.string.create_book))
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                editor.project.structuredBooks().forEach { book ->
                    FilterChip(
                        selected = book.id == editor.activeBookId,
                        onClick = { editor.selectBook(book.id) },
                        label = { Text(book.title) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(EditorTestTags.bookChip(book.id.value))
                    )
                    if (book.id == editor.activeBookId) {
                        val pages = book.stories.flatMap { it.pageIds }.mapNotNull(editor.project::page)
                        Column(modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)) {
                            pages.forEachIndexed { index, page ->
                                TextButton(
                                    onClick = {
                                        editor.selectPage(page.id)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag(EditorTestTags.bookPage(page.id.value))
                                ) {
                                    Text(stringResource(R.string.tour_page, index + 1))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}
