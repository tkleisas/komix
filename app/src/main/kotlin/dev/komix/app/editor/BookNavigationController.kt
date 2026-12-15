package dev.komix.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.komix.core.model.BookId
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.PageId

/** Active book/page selection, which is navigation state rather than document state. */
class BookNavigationController(
    initialProject: ComicProject,
    private val onPageChanged: (ComicPage) -> Unit,
    private val onEnsureLocation: (ComicPage) -> Unit
) {
    var activeBookId: BookId by mutableStateOf(initialProject.structuredBooks().first().id)
    var activePageId: PageId by mutableStateOf(initialProject.pages.first().id)

    fun selectBook(project: ComicProject, bookId: BookId) {
        val book = project.structuredBooks().firstOrNull { it.id == bookId }
        requireNotNull(book) { "Unknown book $bookId" }
        val target = book.stories.flatMap { it.pageIds }.firstNotNullOfOrNull(project::page)
            ?: project.pages.first()
        activeBookId = book.id
        selectPage(project, target.id)
    }

    fun selectPage(project: ComicProject, pageId: PageId) {
        val target = requireNotNull(project.page(pageId)) { "Unknown page $pageId" }
        activePageId = target.id
        activeBookId = project.bookForPage(target.id)?.id ?: activeBookId
        onPageChanged(target)
    }

    fun ensureActiveLocation(project: ComicProject) {
        val previousPageId = activePageId
        val currentPage = project.page(activePageId) ?: project.pages.first()
        activePageId = currentPage.id
        activeBookId = project.bookForPage(currentPage.id)?.id ?: project.structuredBooks().first().id
        if (currentPage.id != previousPageId) {
            onPageChanged(currentPage)
        } else {
            onEnsureLocation(currentPage)
        }
    }

    fun restore(restored: ComicProject) {
        activeBookId = restored.structuredBooks().first().id
        activePageId = restored.pages.first().id
        onPageChanged(restored.pages.first())
    }
}
