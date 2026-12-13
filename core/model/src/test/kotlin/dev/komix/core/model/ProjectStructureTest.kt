package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class ProjectStructureTest {
    @Test
    fun `legacy project normalizes to one book and story`() {
        val page = testPage()
        val project = ComicProject(
            id = ProjectId("book-project"),
            title = "Book",
            pages = listOf(page)
        )

        val normalized = project.normalized()

        assertEquals(1, normalized.books.size)
        assertEquals(1, normalized.books.single().stories.size)
        assertEquals(page.id, normalized.books.single().stories.single().pageIds.single())
        assertEquals(normalized.books.single().stories.single(), normalized.storyForPage(page.id))
    }

    @Test
    fun `book cover and story pages must reference existing pages`() {
        val page = testPage()
        assertFailsWith<IllegalArgumentException> {
            ComicProject(
                id = ProjectId("book-project"),
                title = "Book",
                pages = listOf(page),
                books = listOf(
                    Book(BookId("book"), "Book", coverPageId = PageId("missing"))
                )
            )
        }
        assertFailsWith<IllegalArgumentException> {
            ComicProject(
                id = ProjectId("book-project"),
                title = "Book",
                pages = listOf(page),
                books = listOf(
                    Book(
                        BookId("book"),
                        "Book",
                        stories = listOf(
                            Story(StoryId("story"), "Story", listOf(PageId("missing")))
                        )
                    )
                )
            )
        }
    }

    @Test
    fun `story page assignment is unique across the book`() {
        val page = testPage()
        assertFailsWith<IllegalArgumentException> {
            ComicProject(
                id = ProjectId("book-project"),
                title = "Book",
                pages = listOf(page),
                books = listOf(
                    Book(
                        BookId("book"),
                        "Book",
                        stories = listOf(
                            Story(StoryId("one"), "One", listOf(page.id)),
                            Story(StoryId("two"), "Two", listOf(page.id))
                        )
                    )
                )
            )
        }
        assertNotNull(ComicProject(ProjectId("p"), "P", listOf(page)).structuredBooks())
    }
}
