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
import dev.komix.core.model.UpdateBookStructure

/** Undoable book operations and ID allocation for the library. */
@Suppress("TooManyFunctions", "LargeClass") // Publication structure operations share one atomic edit helper.
class BookController(
    private val project: () -> ComicProject,
    private val commit: (ProjectEdit) -> Unit,
    private val onCreated: (BookId, PageId) -> Unit,
    private val onChanged: () -> Unit
) {
    private var bookSequence = 0
    private var storySequence = 0
    private var pageSequence = 0

    fun createBook(title: String) {
        val trimmed = title.requireTitle()
        val current = project()
        val bookId = nextBookId(current)
        val storyId = nextStoryId(current)
        val pageId = nextPageId(current)
        val page = blankPage(current, pageId)
        val book = Book(
            id = bookId,
            title = trimmed,
            stories = listOf(Story(storyId, trimmed, listOf(pageId)))
        )
        commit(CreateBook(current.id, book, page, current.pages.size, current.books))
        onCreated(bookId, pageId)
    }

    fun renameBook(bookId: BookId, title: String) {
        val current = project()
        val books = current.structuredBooks().map { book ->
            if (book.id == bookId) book.copy(title = title.requireTitle()) else book
        }
        commitStructure(current, books, current.pages)
    }

    fun duplicateBook(bookId: BookId) {
        val current = project()
        val source = current.book(bookId)
        val referencedPages = (source.stories.flatMap { it.pageIds } + listOfNotNull(source.coverPageId))
            .distinct()
        val pageIds = mutableMapOf<PageId, PageId>()
        val duplicatedPages = referencedPages.map { oldId ->
            val newId = nextPageId(current)
            pageIds[oldId] = newId
            requireNotNull(current.page(oldId)).copy(id = newId, position = 0)
        }
        val duplicate = source.copy(
            id = nextBookId(current),
            title = "${source.title} copy",
            coverPageId = source.coverPageId?.let(pageIds::getValue),
            stories = source.stories.map { story ->
                story.copy(
                    id = nextStoryId(current),
                    pageIds = story.pageIds.map(pageIds::getValue)
                )
            }
        )
        commitStructure(current, current.structuredBooks() + duplicate, current.pages + duplicatedPages)
    }

    fun moveBook(bookId: BookId, delta: Int) {
        val current = project()
        val books = current.structuredBooks()
        val index = books.indexOfFirst { it.id == bookId }
        require(index >= 0) { "Unknown book $bookId" }
        if (index + delta !in books.indices) return
        commitStructure(current, books.moved(index, delta), current.pages)
    }

    fun deleteBook(bookId: BookId) {
        val current = project()
        val books = current.structuredBooks()
        require(books.size > 1) { "A project must keep at least one book" }
        val removed = current.book(bookId)
        val remaining = books.filterNot { it.id == bookId }
        val retainedPageIds = remaining.flatMap { book ->
            book.stories.flatMap { it.pageIds } + listOfNotNull(book.coverPageId)
        }.toSet()
        val ownedPageIds = (
            removed.stories.flatMap { it.pageIds } + listOfNotNull(removed.coverPageId)
            ).toSet() - retainedPageIds
        val cleanedBooks = remaining.map { book ->
            if (book.coverPageId in ownedPageIds) book.copy(coverPageId = null) else book
        }
        commitStructure(current, cleanedBooks, current.pages.filterNot { it.id in ownedPageIds })
    }

    fun addStory(bookId: BookId, title: String) {
        val current = project()
        current.book(bookId)
        val pageId = nextPageId(current)
        val story = Story(nextStoryId(current), title.requireTitle(), listOf(pageId))
        val books = current.structuredBooks().map { book ->
            if (book.id == bookId) book.copy(stories = book.stories + story) else book
        }
        commitStructure(current, books, current.pages + blankPage(current, pageId))
    }

    fun renameStory(bookId: BookId, storyId: StoryId, title: String) {
        val current = project()
        current.story(bookId, storyId)
        val books = current.structuredBooks().map { book ->
            if (book.id != bookId) return@map book
            book.copy(
                stories = book.stories.map { story ->
                    if (story.id == storyId) story.copy(title = title.requireTitle()) else story
                }
            )
        }
        commitStructure(current, books, current.pages)
    }

    fun moveStory(bookId: BookId, storyId: StoryId, delta: Int) {
        val current = project()
        val book = current.book(bookId)
        val index = book.stories.indexOfFirst { it.id == storyId }
        require(index >= 0) { "Unknown story $storyId" }
        if (index + delta !in book.stories.indices) return
        val books = current.structuredBooks().map { candidate ->
            if (candidate.id == bookId) {
                candidate.copy(stories = candidate.stories.moved(index, delta))
            } else {
                candidate
            }
        }
        commitStructure(current, books, current.pages)
    }

    fun deleteStory(bookId: BookId, storyId: StoryId) {
        val current = project()
        val book = current.book(bookId)
        require(book.stories.size > 1) { "A book must keep at least one story" }
        val removed = requireNotNull(book.stories.firstOrNull { it.id == storyId })
        val removedPages = removed.pageIds.toSet()
        val books = current.structuredBooks().map { candidate ->
            val stories = candidate.stories.filterNot { it.id == storyId }
            candidate.copy(
                coverPageId = candidate.coverPageId.takeUnless { it in removedPages },
                stories = stories
            )
        }
        commitStructure(current, books, current.pages.filterNot { it.id in removedPages })
    }

    fun addPage(bookId: BookId, storyId: StoryId) {
        val current = project()
        current.story(bookId, storyId)
        val pageId = nextPageId(current)
        val books = current.structuredBooks().map { book ->
            if (book.id != bookId) return@map book
            book.copy(
                stories = book.stories.map { story ->
                    if (story.id == storyId) story.copy(pageIds = story.pageIds + pageId) else story
                }
            )
        }
        commitStructure(current, books, current.pages + blankPage(current, pageId))
    }

    fun duplicatePage(bookId: BookId, storyId: StoryId, pageId: PageId) {
        val current = project()
        val story = current.story(bookId, storyId)
        val storyIndex = story.pageIds.indexOf(pageId)
        require(storyIndex >= 0) { "Page $pageId is not in story $storyId" }
        val newId = nextPageId(current)
        val sourceIndex = current.pages.indexOfFirst { it.id == pageId }
        require(sourceIndex >= 0) { "Unknown page $pageId" }
        val duplicate = current.pages[sourceIndex].copy(id = newId)
        val pages = current.pages.toMutableList().apply { add(sourceIndex + 1, duplicate) }
        val books = current.structuredBooks().map { book ->
            if (book.id != bookId) return@map book
            book.copy(
                stories = book.stories.map { candidate ->
                    if (candidate.id != storyId) return@map candidate
                    candidate.copy(
                        pageIds = candidate.pageIds.toMutableList().apply {
                            add(storyIndex + 1, newId)
                        }
                    )
                }
            )
        }
        commitStructure(current, books, pages)
        onCreated(bookId, newId)
    }

    fun movePage(bookId: BookId, storyId: StoryId, pageId: PageId, delta: Int) {
        val current = project()
        val story = current.story(bookId, storyId)
        val index = story.pageIds.indexOf(pageId)
        require(index >= 0) { "Page $pageId is not in story $storyId" }
        if (index + delta !in story.pageIds.indices) return
        val newStoryPageIds = story.pageIds.moved(index, delta)
        val books = current.structuredBooks().map { book ->
            if (book.id != bookId) return@map book
            book.copy(
                stories = book.stories.map { candidate ->
                    if (candidate.id == storyId) {
                        candidate.copy(pageIds = newStoryPageIds)
                    } else {
                        candidate
                    }
                }
            )
        }
        commitStructure(current, books, reorderStoryPages(current.pages, newStoryPageIds))
    }

    fun movePageToStory(
        sourceBookId: BookId,
        sourceStoryId: StoryId,
        pageId: PageId,
        targetBookId: BookId,
        targetStoryId: StoryId
    ) {
        if (sourceBookId == targetBookId && sourceStoryId == targetStoryId) return
        val current = project()
        val sourceStory = current.story(sourceBookId, sourceStoryId)
        require(pageId in sourceStory.pageIds) { "Page $pageId is not in story $sourceStoryId" }
        current.story(targetBookId, targetStoryId)
        val books = current.structuredBooks().map { book ->
            val stories = book.stories.map { story ->
                when (story.id) {
                    sourceStoryId -> story.copy(pageIds = story.pageIds.filterNot { it == pageId })
                    targetStoryId -> story.copy(pageIds = story.pageIds + pageId)
                    else -> story
                }
            }
            val moved = book.copy(stories = stories)
            if (
                book.id == sourceBookId &&
                sourceBookId != targetBookId &&
                book.coverPageId == pageId
            ) {
                moved.copy(coverPageId = null)
            } else {
                moved
            }
        }
        val assignments = books.flatMap { it.stories }.count { pageId in it.pageIds }
        require(assignments == 1) { "Page $pageId must remain assigned to one story" }
        commitStructure(current, books, current.pages)
    }

    fun deletePage(bookId: BookId, storyId: StoryId, pageId: PageId) {
        val current = project()
        val story = current.story(bookId, storyId)
        require(pageId in story.pageIds) { "Page $pageId is not in story $storyId" }
        require(story.pageIds.size > 1) { "A story must keep at least one page" }
        require(current.pages.size > 1) { "A project must keep at least one page" }
        val books = current.structuredBooks().map { book ->
            book.copy(
                coverPageId = book.coverPageId.takeUnless { it == pageId },
                stories = book.stories.map { candidate ->
                    candidate.copy(pageIds = candidate.pageIds.filterNot { it == pageId })
                }
            )
        }
        commitStructure(current, books, current.pages.filterNot { it.id == pageId })
    }

    fun setCover(bookId: BookId, pageId: PageId) {
        val current = project()
        val book = current.book(bookId)
        requireNotNull(current.page(pageId)) { "Unknown page $pageId" }
        require(pageId in book.stories.flatMap { it.pageIds } || pageId == book.coverPageId) {
            "Page $pageId does not belong to book $bookId"
        }
        val books = current.structuredBooks().map { candidate ->
            if (candidate.id == bookId) candidate.copy(coverPageId = pageId) else candidate
        }
        commitStructure(current, books, current.pages)
    }

    fun projectForBook(bookId: BookId): ComicProject {
        val current = project()
        val book = current.book(bookId)
        val pageIds = (book.stories.flatMap { it.pageIds } + listOfNotNull(book.coverPageId)).toSet()
        return current.copy(
            title = book.title,
            pages = current.pages.filter { it.id in pageIds },
            books = listOf(book)
        )
    }

    private fun commitStructure(current: ComicProject, books: List<Book>, pages: List<dev.komix.core.model.ComicPage>) {
        val normalizedPages = pages.mapIndexed { index, page -> page.copy(position = index) }
        commit(
            UpdateBookStructure(
                projectId = current.id,
                oldBooks = current.books,
                newBooks = books,
                oldPages = current.pages,
                newPages = normalizedPages
            )
        )
        onChanged()
    }

    private fun blankPage(project: ComicProject, pageId: PageId) = SampleDocument.createBlankPage(
        projectId = project.id,
        pageId = pageId,
        position = project.pages.size,
        spec = project.settings.defaultPageSpec
    )

    private fun ComicProject.book(id: BookId): Book = requireNotNull(
        structuredBooks().firstOrNull { it.id == id }
    ) { "Unknown book $id" }

    private fun ComicProject.story(bookId: BookId, storyId: StoryId): Story = requireNotNull(
        book(bookId).stories.firstOrNull { it.id == storyId }
    ) { "Unknown story $storyId" }

    private fun reorderStoryPages(
        pages: List<dev.komix.core.model.ComicPage>,
        storyPageIds: List<PageId>
    ): List<dev.komix.core.model.ComicPage> {
        val byId = pages.associateBy { it.id }
        val storySet = storyPageIds.toSet()
        val slots = pages.indices.filter { pages[it].id in storySet }
        require(slots.size == storyPageIds.size) {
            "Story page ids must all exist in the project"
        }
        val reordered = pages.toMutableList()
        storyPageIds.forEachIndexed { index, pageId ->
            reordered[slots[index]] = requireNotNull(byId[pageId]) {
                "Unknown story page $pageId"
            }
        }
        return reordered
    }

    private fun <T> List<T>.moved(index: Int, delta: Int): List<T> {
        val target = index + delta
        require(index in indices && target in indices) { "Move is out of bounds" }
        return toMutableList().apply {
            val item = removeAt(index)
            add(target, item)
        }
    }

    private fun String.requireTitle(): String {
        val trimmed = trim()
        require(trimmed.isNotEmpty()) { "Title must not be blank" }
        return trimmed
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
