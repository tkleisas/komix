package dev.komix.app.editor

import dev.komix.app.data.SampleDocument
import dev.komix.core.model.Book
import dev.komix.core.model.BookId
import dev.komix.core.model.ComicProject
import dev.komix.core.model.CreateBook
import dev.komix.core.model.PageId
import dev.komix.core.model.ProjectEdit
import dev.komix.core.model.Story
import dev.komix.core.model.StoryId

/** Undoable book operations and ID allocation for the library. */
class BookController(
    private val project: () -> ComicProject,
    private val commit: (ProjectEdit) -> Unit,
    private val onCreated: (BookId, PageId) -> Unit
) {
    private var bookSequence = 0
    private var storySequence = 0
    private var pageSequence = 0

    fun createBook(title: String) {
        val trimmed = title.trim()
        require(trimmed.isNotEmpty()) { "Book title must not be blank" }
        val current = project()
        val bookId = nextBookId(current)
        val storyId = nextStoryId(current)
        val pageId = nextPageId(current)
        val page = SampleDocument.createBlankPage(
            projectId = current.id,
            pageId = pageId,
            position = (current.pages.maxOfOrNull { it.position } ?: -1) + 1,
            spec = current.settings.defaultPageSpec
        )
        val book = Book(
            id = bookId,
            title = trimmed,
            stories = listOf(Story(storyId, trimmed, listOf(pageId)))
        )
        commit(CreateBook(current.id, book, page, current.pages.size, current.books))
        onCreated(bookId, pageId)
    }

    private fun nextBookId(project: ComicProject): BookId {
        var candidate: BookId
        do {
            candidate = BookId("book-${bookSequence++}")
        } while (project.structuredBooks().any { it.id == candidate })
        return candidate
    }

    private fun nextStoryId(project: ComicProject): StoryId {
        var candidate: StoryId
        do {
            candidate = StoryId("story-${storySequence++}")
        } while (project.structuredBooks().flatMap { it.stories }.any { it.id == candidate })
        return candidate
    }

    private fun nextPageId(project: ComicProject): PageId {
        var candidate: PageId
        do {
            candidate = PageId("page-${pageSequence++}")
        } while (project.pages.any { it.id == candidate })
        return candidate
    }
}
