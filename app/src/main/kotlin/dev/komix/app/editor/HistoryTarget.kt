package dev.komix.app.editor

import dev.komix.core.model.AddPage
import dev.komix.core.model.AddPanel
import dev.komix.core.model.AddSceneItem
import dev.komix.core.model.CompositeEdit
import dev.komix.core.model.CreateBook
import dev.komix.core.model.EditPage
import dev.komix.core.model.PageEdit
import dev.komix.core.model.PageId
import dev.komix.core.model.PanelId
import dev.komix.core.model.ProjectEdit
import dev.komix.core.model.RemoveCreatedBook
import dev.komix.core.model.RemovePage
import dev.komix.core.model.RemovePanel
import dev.komix.core.model.RemoveSceneItem
import dev.komix.core.model.UpdatePanel

data class HistoryTarget(val pageId: PageId? = null, val panelId: PanelId? = null)

internal fun ProjectEdit?.historyTarget(): HistoryTarget? = when (this) {
    null -> null
    is EditPage -> HistoryTarget(pageId, edit.targetPanelId())
    is AddPage -> HistoryTarget(page.id)
    is RemovePage -> HistoryTarget(page.id)
    is CreateBook -> HistoryTarget(page.id)
    is RemoveCreatedBook -> HistoryTarget(page.id)
    else -> null
}

private fun PageEdit.targetPanelId(): PanelId? = when (this) {
    is AddSceneItem -> panelId
    is RemoveSceneItem -> panelId
    is UpdatePanel -> newPanel.id
    is AddPanel -> panel.id
    is RemovePanel -> panel.id
    is CompositeEdit -> edits.firstNotNullOfOrNull { it.targetPanelId() }
    else -> null
}
