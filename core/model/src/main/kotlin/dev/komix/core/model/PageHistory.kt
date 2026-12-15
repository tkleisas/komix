package dev.komix.core.model

/**
 * A bounded, page-scoped undo/redo timeline. Commands are pure functions over
 * the immutable page, so a failed command leaves the history untouched.
 */
class PageHistory(initialPage: ComicPage, private val maxDepth: Int = DEFAULT_MAX_DEPTH) {
    init {
        require(maxDepth > 0) { "History depth must be positive" }
    }

    var current: ComicPage = initialPage
        private set

    private val undoStack = ArrayDeque<PageEdit>()
    private val redoStack = ArrayDeque<PageEdit>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoDepth: Int get() = undoStack.size
    val redoDepth: Int get() = redoStack.size

    fun execute(edit: PageEdit): ComicPage {
        val next = edit.apply(current)
        undoStack.addLast(edit)
        while (undoStack.size > maxDepth) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        current = next
        return next
    }

    fun undo(): ComicPage? {
        val edit = undoStack.removeLastOrNull() ?: return null
        val previous = edit.inverse().apply(current)
        redoStack.addLast(edit)
        current = previous
        return previous
    }

    fun redo(): ComicPage? {
        val edit = redoStack.removeLastOrNull() ?: return null
        val next = edit.apply(current)
        undoStack.addLast(edit)
        current = next
        return next
    }

    companion object {
        const val DEFAULT_MAX_DEPTH: Int = 200
    }
}
