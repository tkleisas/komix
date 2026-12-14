package dev.komix.app.ui.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import dev.komix.core.model.Book
import dev.komix.core.model.Story

private data class PendingDelete(val message: String, val action: () -> Unit)

@Composable
fun BookLibraryDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    var newTitle by remember { mutableStateOf("") }
    var newStoryTitle by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<PendingDelete?>(null) }

    if (pendingDelete != null) {
        val pending = requireNotNull(pendingDelete)
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(pending.message) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pending.action()
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag(EditorTestTags.CONFIRM_DELETE)
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
        return
    }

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
                val books = editor.project.structuredBooks()
                books.forEachIndexed { index, book ->
                    FilterChip(
                        selected = book.id == editor.activeBookId,
                        onClick = { editor.selectBook(book.id) },
                        label = { Text(book.title) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(EditorTestTags.bookChip(book.id.value))
                    )
                    if (book.id == editor.activeBookId) {
                        ActiveBookActions(
                            editor = editor,
                            book = book,
                            bookIndex = index,
                            bookCount = books.size,
                            onDelete = { pendingDelete = it }
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                val activeBook = editor.activeBook
                activeBook.stories.forEachIndexed { index, story ->
                    StoryEditor(
                        editor = editor,
                        book = activeBook,
                        story = story,
                        storyIndex = index,
                        storyCount = activeBook.stories.size,
                        onDismiss = onDismiss,
                        onDelete = { pendingDelete = it }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newStoryTitle,
                        onValueChange = { newStoryTitle = it },
                        label = { Text(stringResource(R.string.new_story_title)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            editor.bookManager.addStory(activeBook.id, newStoryTitle)
                            newStoryTitle = ""
                        },
                        enabled = newStoryTitle.isNotBlank(),
                        modifier = Modifier.testTag(EditorTestTags.STORY_ADD)
                    ) {
                        Text(stringResource(R.string.add_story))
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

@Composable
private fun ActiveBookActions(
    editor: EditorStateHolder,
    book: Book,
    bookIndex: Int,
    bookCount: Int,
    onDelete: (PendingDelete) -> Unit
) {
    var title by remember(book.id, book.title) { mutableStateOf(book.title) }
    val pageCount = (book.stories.flatMap { it.pageIds } + listOfNotNull(book.coverPageId))
        .distinct()
        .size
    val deleteMessage = stringResource(R.string.delete_book_confirmation, book.title, pageCount)
    OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(stringResource(R.string.book_title)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    FlowRow {
        TextButton(
            onClick = { editor.bookManager.renameBook(book.id, title) },
            enabled = title.isNotBlank(),
            modifier = Modifier.testTag(EditorTestTags.BOOK_RENAME)
        ) {
            Text(stringResource(R.string.rename_pose))
        }
        TextButton(
            onClick = { editor.bookManager.duplicateBook(book.id) },
            modifier = Modifier.testTag(EditorTestTags.BOOK_DUPLICATE)
        ) {
            Text(stringResource(R.string.duplicate))
        }
        TextButton(
            onClick = { editor.bookManager.moveBook(book.id, -1) },
            enabled = bookIndex > 0
        ) {
            Text(stringResource(R.string.move_up))
        }
        TextButton(
            onClick = { editor.bookManager.moveBook(book.id, 1) },
            enabled = bookIndex < bookCount - 1
        ) {
            Text(stringResource(R.string.move_down))
        }
        TextButton(
            onClick = {
                onDelete(
                    PendingDelete(deleteMessage) {
                        editor.bookManager.deleteBook(book.id)
                    }
                )
            },
            enabled = bookCount > 1,
            modifier = Modifier.testTag(EditorTestTags.BOOK_DELETE)
        ) {
            Text(stringResource(R.string.delete))
        }
    }
}

@Composable
private fun StoryEditor(
    editor: EditorStateHolder,
    book: Book,
    story: Story,
    storyIndex: Int,
    storyCount: Int,
    onDismiss: () -> Unit,
    onDelete: (PendingDelete) -> Unit
) {
    var title by remember(story.id, story.title) { mutableStateOf(story.title) }
    val deleteMessage = stringResource(R.string.delete_story_confirmation, story.title)
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.story_title)) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = { editor.bookManager.renameStory(book.id, story.id, title) },
            enabled = title.isNotBlank()
        ) {
            Text(stringResource(R.string.rename_pose))
        }
    }
    FlowRow {
        TextButton(
            onClick = { editor.bookManager.moveStory(book.id, story.id, -1) },
            enabled = storyIndex > 0
        ) {
            Text(stringResource(R.string.move_up))
        }
        TextButton(
            onClick = { editor.bookManager.moveStory(book.id, story.id, 1) },
            enabled = storyIndex < storyCount - 1
        ) {
            Text(stringResource(R.string.move_down))
        }
        TextButton(onClick = { editor.bookManager.addPage(book.id, story.id) }) {
            Text(stringResource(R.string.add_page))
        }
        TextButton(
            onClick = {
                onDelete(
                    PendingDelete(deleteMessage) {
                        editor.bookManager.deleteStory(book.id, story.id)
                    }
                )
            },
            enabled = storyCount > 1
        ) {
            Text(stringResource(R.string.delete))
        }
    }
    story.pageIds.mapNotNull(editor.project::page).forEachIndexed { index, page ->
        PageEditorRow(
            editor = editor,
            book = book,
            story = story,
            pageId = page.id.value,
            index = index,
            pageCount = story.pageIds.size,
            onDismiss = onDismiss,
            onDelete = onDelete
        )
    }
}

@Composable
private fun PageEditorRow(
    editor: EditorStateHolder,
    book: Book,
    story: Story,
    pageId: String,
    index: Int,
    pageCount: Int,
    onDismiss: () -> Unit,
    onDelete: (PendingDelete) -> Unit
) {
    var showMoves by remember { mutableStateOf(false) }
    val id = dev.komix.core.model.PageId(pageId)
    val totalStories = editor.project.structuredBooks().sumOf { it.stories.size }
    val deleteMessage = stringResource(R.string.delete_page_confirmation)
    FlowRow {
        TextButton(
            onClick = {
                editor.selectPage(id)
                onDismiss()
            },
            modifier = Modifier.testTag(EditorTestTags.bookPage(pageId))
        ) {
            Text(stringResource(R.string.tour_page, index + 1))
        }
        TextButton(
            onClick = { editor.bookManager.movePage(book.id, story.id, id, -1) },
            enabled = index > 0
        ) {
            Text(stringResource(R.string.move_up))
        }
        TextButton(
            onClick = { editor.bookManager.movePage(book.id, story.id, id, 1) },
            enabled = index < pageCount - 1
        ) {
            Text(stringResource(R.string.move_down))
        }
        TextButton(onClick = { editor.bookManager.setCover(book.id, id) }) {
            Text(stringResource(R.string.set_cover))
        }
        if (totalStories > 1) {
            TextButton(onClick = { showMoves = true }) {
                Text(stringResource(R.string.move_to))
            }
        }
        TextButton(
            onClick = {
                onDelete(
                    PendingDelete(deleteMessage) {
                        editor.bookManager.deletePage(book.id, story.id, id)
                    }
                )
            },
            enabled = pageCount > 1 && editor.project.pages.size > 1
        ) {
            Text(stringResource(R.string.delete))
        }
    }
    DropdownMenu(expanded = showMoves, onDismissRequest = { showMoves = false }) {
        editor.project.structuredBooks().forEach { targetBook ->
            targetBook.stories.filter { it.id != story.id }.forEach { targetStory ->
                DropdownMenuItem(
                    text = { Text("${targetBook.title}: ${targetStory.title}") },
                    onClick = {
                        editor.bookManager.movePageToStory(book.id, story.id, id, targetBook.id, targetStory.id)
                        showMoves = false
                    }
                )
            }
        }
    }
}
