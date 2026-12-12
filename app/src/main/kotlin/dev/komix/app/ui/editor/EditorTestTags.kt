package dev.komix.app.ui.editor

object EditorTestTags {
    const val PAGE_CANVAS = "page-canvas"
    const val INK_SURFACE = "ink-surface"
    const val ERASER_SURFACE = "eraser-surface"
    const val PEN_TOOL = "pen-tool"
    const val ERASER_TOOL = "eraser-tool"
    const val UNDO = "undo"
    const val REDO = "redo"
    const val GUIDES = "guides"
    const val PANEL_SELECTOR = "panel-selector"

    fun panelChip(panelId: String): String = "panel-chip-$panelId"
}
