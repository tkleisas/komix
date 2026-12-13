package dev.komix.app.ui.editor

object EditorTestTags {
    const val PAGE_CANVAS = "page-canvas"
    const val SCENE_CANVAS = "scene-canvas"
    const val FRAME_SURFACE = "frame-surface"
    const val TOOL_PALETTE = "tool-palette"
    const val PALETTE_DRAG = "palette-drag"
    const val PALETTE_EXPAND = "palette-expand"
    const val PALETTE_COLLAPSE = "palette-collapse"
    const val INK_SURFACE = "ink-surface"
    const val ERASER_SURFACE = "eraser-surface"
    const val PEN_TOOL = "pen-tool"
    const val ERASER_TOOL = "eraser-tool"
    const val PAGE_MODE = "page-mode"
    const val PANEL_MODE = "panel-mode"
    const val FRAME_TOOL = "frame-tool"
    const val UNDO = "undo"
    const val REDO = "redo"
    const val GUIDES = "guides"
    const val PANEL_SELECTOR = "panel-selector"
    const val SETTINGS = "settings"
    const val ORIENTATION_AUTO = "orientation-auto"
    const val ORIENTATION_PORTRAIT = "orientation-portrait"
    const val ORIENTATION_LANDSCAPE = "orientation-landscape"

    fun panelChip(panelId: String): String = "panel-chip-$panelId"
}
