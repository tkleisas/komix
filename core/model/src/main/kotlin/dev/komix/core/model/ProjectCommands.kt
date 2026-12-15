package dev.komix.core.model

/** A project-scoped, invertible document mutation. */
sealed interface ProjectEdit {
    val projectId: ProjectId
    fun apply(project: ComicProject): ComicProject
    fun inverse(): ProjectEdit
}

/** Wraps a page content edit in the project timeline. */
data class EditPage(override val projectId: ProjectId, val pageId: PageId, val edit: PageEdit) : ProjectEdit {
    init {
        require(edit.pageId == pageId) { "Nested page edit must target $pageId" }
    }

    override fun apply(project: ComicProject): ComicProject {
        require(project.id == projectId) { "Edit targets project $projectId, got ${project.id}" }
        val page = requireNotNull(project.page(pageId)) { "Unknown page $pageId" }
        val next = edit.apply(page)
        return project.mapPage(pageId) { next }
    }

    override fun inverse(): ProjectEdit = EditPage(projectId, pageId, edit.inverse())
}

data class ReplacePagePanels(override val pageId: PageId, val oldPanels: List<Panel>, val newPanels: List<Panel>) :
    PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        require(page.panels == oldPanels) { "ReplacePagePanels old panels do not match" }
        require(newPanels.isNotEmpty()) { "A page must keep at least one panel" }
        require(newPanels.map { it.id }.toSet().size == newPanels.size) {
            "Replacement panel ids must be unique"
        }
        return page.copy(panels = newPanels)
    }

    override fun inverse(): PageEdit = ReplacePagePanels(pageId, newPanels, oldPanels)
}

data class UpdatePageBackground(
    override val pageId: PageId,
    val oldBackground: PageBackground,
    val newBackground: PageBackground
) : PageEdit {
    override fun apply(page: ComicPage): ComicPage {
        require(page.id == pageId) { "Edit targets page $pageId, got ${page.id}" }
        require(page.background == oldBackground) {
            "UpdatePageBackground payload does not match the current background"
        }
        return page.copy(background = newBackground)
    }

    override fun inverse(): PageEdit = UpdatePageBackground(pageId, newBackground, oldBackground)
}

data class AddPage(override val projectId: ProjectId, val page: ComicPage, val index: Int) : ProjectEdit {
    init {
        require(index >= 0) { "Page index must not be negative" }
        require(page.projectId == projectId) { "Page must belong to the project" }
    }

    override fun apply(project: ComicProject): ComicProject {
        require(project.id == projectId) { "Edit targets project $projectId, got ${project.id}" }
        require(page.id !in project.pages.map { it.id }) { "Page ${page.id} already exists" }
        require(index <= project.pages.size) { "Page index $index is out of bounds" }
        val pages = project.pages.toMutableList()
        pages.add(index, page)
        return project.copy(pages = pages)
    }

    override fun inverse(): ProjectEdit = RemovePage(projectId, page, index)
}

data class RemovePage(override val projectId: ProjectId, val page: ComicPage, val index: Int) : ProjectEdit {
    override fun apply(project: ComicProject): ComicProject {
        require(project.id == projectId) { "Edit targets project $projectId, got ${project.id}" }
        val current = requireNotNull(project.page(page.id)) { "Unknown page ${page.id}" }
        require(current == page) { "RemovePage payload does not match the current page" }
        return project.copy(pages = project.pages.filterNot { it.id == page.id })
    }

    override fun inverse(): ProjectEdit = AddPage(projectId, page, index)
}

data class UpdateProjectSettings(
    override val projectId: ProjectId,
    val oldSettings: ProjectSettings,
    val newSettings: ProjectSettings
) : ProjectEdit {
    override fun apply(project: ComicProject): ComicProject {
        require(project.id == projectId) { "Edit targets project $projectId, got ${project.id}" }
        require(project.settings == oldSettings) {
            "UpdateProjectSettings payload does not match the current settings"
        }
        return project.copy(settings = newSettings)
    }

    override fun inverse(): ProjectEdit = UpdateProjectSettings(projectId, newSettings, oldSettings)
}

class ProjectHistory(initialProject: ComicProject, private val maxDepth: Int = DEFAULT_MAX_DEPTH) {
    init {
        require(maxDepth > 0) { "History depth must be positive" }
    }

    var current: ComicProject = initialProject
        private set

    private val undoStack = ArrayDeque<ProjectEdit>()
    private val redoStack = ArrayDeque<ProjectEdit>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoDepth: Int get() = undoStack.size
    val redoDepth: Int get() = redoStack.size
    var lastUndoneEdit: ProjectEdit? = null
        private set
    var lastRedoneEdit: ProjectEdit? = null
        private set

    fun execute(edit: ProjectEdit): ComicProject {
        val next = edit.apply(current)
        undoStack.addLast(edit)
        while (undoStack.size > maxDepth) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        lastUndoneEdit = null
        lastRedoneEdit = null
        current = next
        return next
    }

    fun undo(): ComicProject? {
        val edit = undoStack.removeLastOrNull() ?: return null
        val previous = edit.inverse().apply(current)
        redoStack.addLast(edit)
        lastUndoneEdit = edit
        lastRedoneEdit = null
        current = previous
        return previous
    }

    fun redo(): ComicProject? {
        val edit = redoStack.removeLastOrNull() ?: return null
        val next = edit.apply(current)
        undoStack.addLast(edit)
        lastRedoneEdit = edit
        lastUndoneEdit = null
        current = next
        return next
    }

    companion object {
        const val DEFAULT_MAX_DEPTH: Int = 200
    }
}
