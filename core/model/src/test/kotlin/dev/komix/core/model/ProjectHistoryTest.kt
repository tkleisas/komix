package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProjectHistoryTest {
    private fun project(): ComicProject = ComicProject(
        id = projectId,
        title = "Test comic",
        pages = listOf(testPage())
    )

    private fun inkItems(page: ComicPage): List<SceneItem> =
        page.panel(panelId)?.scene?.layer(inkLayerId)?.items.orEmpty()

    @Test
    fun `page edits are stored in the project timeline and undo`() {
        val history = ProjectHistory(project())
        val edit = EditPage(
            projectId = projectId,
            pageId = pageId,
            edit = AddSceneItem(pageId, panelId, inkLayerId, testStroke())
        )

        history.execute(edit)
        assertEquals(1, inkItems(history.current.pages.single()).size)
        assertTrue(history.canUndo)

        history.undo()
        assertTrue(inkItems(history.current.pages.single()).isEmpty())
        assertTrue(history.canRedo)
        assertEquals(edit, history.lastUndoneEdit)

        history.redo()
        assertEquals(1, inkItems(history.current.pages.single()).size)
        assertEquals(edit, history.lastRedoneEdit)
        assertEquals(200, ProjectHistory.DEFAULT_MAX_DEPTH)
    }

    @Test
    fun `page add and remove are project scoped and invertible`() {
        val history = ProjectHistory(project())
        val secondPage = testPage().copy(
            id = PageId("page-2"),
            position = 1
        )

        history.execute(AddPage(projectId, secondPage, index = 1))
        assertEquals(2, history.current.pages.size)

        history.undo()
        assertEquals(1, history.current.pages.size)
        assertEquals(pageId, history.current.pages.single().id)

        history.redo()
        assertEquals(2, history.current.pages.size)

        history.execute(RemovePage(projectId, secondPage, index = 1))
        assertEquals(1, history.current.pages.size)
        history.undo()
        assertEquals(2, history.current.pages.size)
    }

    @Test
    fun `wrong project and page are rejected without mutation`() {
        val history = ProjectHistory(project())
        val before = history.current

        assertFailsWith<IllegalArgumentException> {
            history.execute(
                AddPage(ProjectId("other"), testPage().copy(id = PageId("page-2")), 1)
            )
        }
        assertFailsWith<IllegalArgumentException> {
            history.execute(
                EditPage(
                    projectId,
                    PageId("other"),
                    AddSceneItem(PageId("other"), panelId, inkLayerId, testStroke())
                )
            )
        }
        assertEquals(before, history.current)
        assertEquals(0, history.undoDepth)
    }

    @Test
    fun `project history is bounded and validates depth`() {
        val history = ProjectHistory(project(), maxDepth = 2)
        repeat(3) { index ->
            history.execute(
                EditPage(
                    projectId,
                    pageId,
                    AddSceneItem(pageId, panelId, inkLayerId, testStroke("s$index", index))
                )
            )
        }
        assertEquals(2, history.undoDepth)
        history.undo()
        history.undo()
        assertFalse(history.canUndo)

        assertFailsWith<IllegalArgumentException> { ProjectHistory(project(), maxDepth = 0) }
    }

    @Test
    fun `book creation adds its first page and undoes both changes`() {
        val history = ProjectHistory(project())
        val newPage = testPage().copy(id = PageId("page-2"), position = 1)
        val book = Book(
            id = BookId("book-2"),
            title = "Second book",
            stories = listOf(Story(StoryId("story-2"), "Second story", listOf(newPage.id)))
        )

        history.execute(CreateBook(projectId, book, newPage, pageIndex = 1, previousBooks = emptyList()))
        assertEquals(listOf("book-1", "book-2"), history.current.structuredBooks().map { it.id.value })
        assertEquals(listOf(pageId, newPage.id), history.current.pages.map { it.id })

        history.undo()
        assertEquals(project(), history.current)
        history.redo()
        assertEquals(listOf("book-1", "book-2"), history.current.structuredBooks().map { it.id.value })
        assertEquals(book, history.current.bookForPage(newPage.id))
    }

    @Test
    fun `book structure edits restore the complete previous representation`() {
        val initial = project()
        val history = ProjectHistory(initial)
        val renamed = initial.structuredBooks().map { it.copy(title = "Renamed book") }
        val edit = UpdateBookStructure(
            projectId = projectId,
            oldBooks = initial.books,
            newBooks = renamed,
            oldPages = initial.pages,
            newPages = initial.pages
        )

        history.execute(edit)
        assertEquals("Renamed book", history.current.structuredBooks().single().title)
        history.undo()
        assertEquals(initial, history.current)
        history.redo()
        assertEquals("Renamed book", history.current.structuredBooks().single().title)
    }

    @Test
    fun `project settings are document data`() {
        val settings = ProjectSettings(
            defaultPageSpec = PageSpec.USComicTrim,
            paletteArgb = listOf(0xFF112233.toInt()),
            fontIds = listOf("lettering-main"),
            customPoseIds = listOf("hero-pose")
        )
        val comic = project().copy(settings = settings)

        assertEquals(PageSpec.USComicTrim, comic.settings.defaultPageSpec)
        assertEquals(listOf("lettering-main"), comic.settings.fontIds)
    }
}
