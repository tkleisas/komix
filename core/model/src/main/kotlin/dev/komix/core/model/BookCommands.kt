package dev.komix.core.model

/** An atomic replacement of publication structure and its ordered pages. */
data class UpdateBookStructure(
    override val projectId: ProjectId,
    val oldBooks: List<Book>,
    val newBooks: List<Book>,
    val oldPages: List<ComicPage>,
    val newPages: List<ComicPage>
) : ProjectEdit {
    override fun apply(project: ComicProject): ComicProject {
        require(project.id == projectId) { "Edit targets project $projectId, got ${project.id}" }
        require(project.books == oldBooks) { "Book structure has changed since the edit was created" }
        require(project.pages == oldPages) { "Page structure has changed since the edit was created" }
        return project.copy(books = newBooks, pages = newPages)
    }

    override fun inverse(): ProjectEdit = UpdateBookStructure(projectId, newBooks, oldBooks, newPages, oldPages)
}

/** Creates a book and its initial page as one undoable project mutation. */
data class CreateBook(
    override val projectId: ProjectId,
    val book: Book,
    val page: ComicPage,
    val pageIndex: Int,
    val previousBooks: List<Book>
) : ProjectEdit {
    init {
        require(pageIndex >= 0) { "Page index must not be negative" }
        require(page.projectId == projectId) { "Page must belong to the project" }
        require(book.stories.any { page.id in it.pageIds }) { "The book's initial story must contain its page" }
    }

    override fun apply(project: ComicProject): ComicProject {
        require(project.id == projectId) { "Edit targets project $projectId, got ${project.id}" }
        require(pageIndex <= project.pages.size) { "Page index $pageIndex is out of bounds" }
        require(project.page(page.id) == null) { "Page ${page.id} already exists" }
        val books = project.structuredBooks()
        require(books.none { it.id == book.id }) { "Book ${book.id} already exists" }
        val storyIds = books.flatMap { it.stories }.map { it.id }.toSet()
        require(book.stories.none { it.id in storyIds }) { "A story id already exists" }
        val pages = project.pages.toMutableList()
        pages.add(pageIndex, page)
        return project.copy(pages = pages, books = books + book)
    }

    override fun inverse(): ProjectEdit = RemoveCreatedBook(projectId, book, page, pageIndex, previousBooks)
}

/** Inverse of [CreateBook], retaining every value needed for redo. */
data class RemoveCreatedBook(
    override val projectId: ProjectId,
    val book: Book,
    val page: ComicPage,
    val pageIndex: Int,
    val previousBooks: List<Book>
) : ProjectEdit {
    override fun apply(project: ComicProject): ComicProject {
        require(project.id == projectId) { "Edit targets project $projectId, got ${project.id}" }
        require(project.page(page.id) == page) { "Created page payload does not match the current page" }
        require(project.structuredBooks().firstOrNull { it.id == book.id } == book) {
            "Created book payload does not match the current book"
        }
        return project.copy(
            pages = project.pages.filterNot { it.id == page.id },
            books = previousBooks
        )
    }

    override fun inverse(): ProjectEdit = CreateBook(projectId, book, page, pageIndex, previousBooks)
}
