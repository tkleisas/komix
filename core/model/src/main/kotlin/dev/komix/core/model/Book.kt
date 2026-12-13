package dev.komix.core.model

/** An ordered story inside a book, owning a subset of the project pages. */
data class Story(val id: StoryId, val title: String, val pageIds: List<PageId> = emptyList()) {
    init {
        require(title.isNotBlank()) { "Story title must not be blank" }
        require(pageIds.toSet().size == pageIds.size) {
            "Story page ids must be unique"
        }
    }
}

/** A book or issue with an optional cover page and one or more stories. */
data class Book(
    val id: BookId,
    val title: String,
    val coverPageId: PageId? = null,
    val stories: List<Story> = emptyList()
) {
    init {
        require(title.isNotBlank()) { "Book title must not be blank" }
        require(stories.map { it.id }.toSet().size == stories.size) {
            "Story ids must be unique within a book"
        }
    }
}
