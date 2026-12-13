package dev.komix.core.model

/** Stable identifiers. Value classes prevent mixing pages, panels, layers, and items. */
@JvmInline
value class ProjectId(val value: String) {
    init {
        require(value.isNotBlank()) { "Project id must not be blank" }
    }
}

@JvmInline
value class BookId(val value: String) {
    init {
        require(value.isNotBlank()) { "Book id must not be blank" }
    }
}

@JvmInline
value class StoryId(val value: String) {
    init {
        require(value.isNotBlank()) { "Story id must not be blank" }
    }
}

@JvmInline
value class PageId(val value: String) {
    init {
        require(value.isNotBlank()) { "Page id must not be blank" }
    }
}

@JvmInline
value class PanelId(val value: String) {
    init {
        require(value.isNotBlank()) { "Panel id must not be blank" }
    }
}

@JvmInline
value class LayerId(val value: String) {
    init {
        require(value.isNotBlank()) { "Layer id must not be blank" }
    }
}

@JvmInline
value class ItemId(val value: String) {
    init {
        require(value.isNotBlank()) { "Item id must not be blank" }
    }
}
