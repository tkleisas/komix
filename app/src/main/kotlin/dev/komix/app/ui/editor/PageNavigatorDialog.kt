package dev.komix.app.ui.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.ComicPage
import dev.komix.core.model.PageId
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import kotlin.math.roundToInt

private const val THUMBNAIL_WIDTH_PX = 180

@Composable
fun PageNavigatorDialog(editor: EditorStateHolder, onDismiss: () -> Unit) {
    val book = editor.activeBook
    var selectedStoryId by remember(book.id) {
        mutableStateOf(editor.activeStory?.id ?: book.stories.first().id)
    }
    var pendingDelete by remember { mutableStateOf<PageId?>(null) }
    val story = book.stories.firstOrNull { it.id == selectedStoryId } ?: book.stories.first()
    val deleteMessage = stringResource(R.string.delete_page_confirmation)

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(deleteMessage) },
            confirmButton = {
                TextButton(onClick = {
                    editor.bookManager.deletePage(book.id, story.id, requireNotNull(pendingDelete))
                    pendingDelete = null
                }) {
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
        title = { Text(stringResource(R.string.page_navigator_title, book.title)) },
        text = {
            Column {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    book.stories.forEach { candidate ->
                        FilterChip(
                            selected = candidate.id == story.id,
                            onClick = {
                                selectedStoryId = candidate.id
                                editor.selectStory(book.id, candidate.id)
                            },
                            label = { Text(candidate.title) },
                            modifier = Modifier.testTag(EditorTestTags.storyChip(candidate.id.value))
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.heightIn(max = 560.dp)
                ) {
                    items(story.pageIds.mapNotNull(editor.project::page), key = { it.id.value }) { page ->
                        val pageIndex = story.pageIds.indexOf(page.id)
                        PageCard(
                            editor = editor,
                            bookId = book.id,
                            storyId = story.id,
                            page = page,
                            pageIndex = pageIndex,
                            pageCount = story.pageIds.size,
                            onDismiss = onDismiss,
                            onDelete = { pendingDelete = it }
                        )
                    }
                }
                TextButton(
                    onClick = { editor.bookManager.addPage(book.id, story.id) },
                    modifier = Modifier.testTag(EditorTestTags.ADD_PAGE)
                ) {
                    Text(stringResource(R.string.add_page))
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
private fun PageCard(
    editor: EditorStateHolder,
    bookId: dev.komix.core.model.BookId,
    storyId: dev.komix.core.model.StoryId,
    page: ComicPage,
    pageIndex: Int,
    pageCount: Int,
    onDismiss: () -> Unit,
    onDelete: (PageId) -> Unit
) {
    Card(
        onClick = {
            editor.selectPage(page.id)
            onDismiss()
        },
        modifier = Modifier
            .padding(4.dp)
            .testTag(EditorTestTags.pageNavigatorChip(page.id.value))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PageThumbnail(page)
            Text(stringResource(R.string.tour_page, pageIndex + 1))
            FlowRow {
                TextButton(
                    onClick = { editor.bookManager.movePage(bookId, storyId, page.id, -1) },
                    enabled = pageIndex > 0
                ) {
                    Text(stringResource(R.string.move_up))
                }
                TextButton(
                    onClick = { editor.bookManager.movePage(bookId, storyId, page.id, 1) },
                    enabled = pageIndex < pageCount - 1
                ) {
                    Text(stringResource(R.string.move_down))
                }
                TextButton(
                    onClick = { editor.bookManager.duplicatePage(bookId, storyId, page.id) },
                    modifier = Modifier.testTag(EditorTestTags.DUPLICATE_PAGE)
                ) {
                    Text(stringResource(R.string.duplicate))
                }
                TextButton(
                    onClick = { onDelete(page.id) },
                    enabled = pageCount > 1 && editor.project.pages.size > 1
                ) {
                    Text(stringResource(R.string.delete))
                }
            }
        }
    }
}

@Composable
private fun PageThumbnail(page: ComicPage) {
    val bitmap = remember(page) {
        val width = THUMBNAIL_WIDTH_PX
        val height = (width * page.spec.heightPt / page.spec.widthPt).roundToInt()
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
            PageRenderer.draw(
                canvas = Canvas(bitmap),
                page = page,
                view = PageRenderView(
                    scale = width / page.spec.widthPt,
                    offsetX = 0f,
                    offsetY = 0f,
                    showGuides = false,
                    activePanelId = null
                )
            )
        }
    }
    DisposableEffect(bitmap) {
        onDispose {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = stringResource(R.string.page_thumbnail),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(page.spec.widthPt / page.spec.heightPt)
            .testTag(EditorTestTags.pageThumbnail(page.id.value))
    )
}
