package dev.komix.app.editor

import dev.komix.core.model.ComicPage
import dev.komix.core.model.LayerKind
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.Panel
import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.scaffold.MannequinScaffold

/** Scaffold hit-testing and mannequin handle projection. */
class ScaffoldSelectionController(
    private val page: () -> ComicPage,
    private val activePanel: () -> Panel?,
    private val select: (EditorStateHolder.ScaffoldSelection?) -> Unit,
    private val clearBubble: () -> Unit
) {
    fun selectAtScene(scenePoint: Point) {
        val panel = activePanel() ?: return
        val block = panel.scene.layerOfKind(LayerKind.GUIDES)?.items
            ?.filterIsInstance<ScaffoldBlock>()
            ?.sortedByDescending { it.z }
            ?.firstOrNull { it.bounds.contains(scenePoint) }
        clearBubble()
        select(
            block?.let {
                EditorStateHolder.ScaffoldSelection(
                    itemId = it.id,
                    layerId = requireNotNull(panel.scene.layerOfKind(LayerKind.GUIDES)).id,
                    panelId = panel.id
                )
            }
        )
    }

    fun item(selection: EditorStateHolder.ScaffoldSelection?): ScaffoldBlock? {
        selection ?: return null
        return page().panel(selection.panelId)
            ?.scene
            ?.layer(selection.layerId)
            ?.item(selection.itemId) as? ScaffoldBlock
    }

    fun mannequinHandles(block: ScaffoldBlock?): List<Pair<MannequinJoint, Point>> {
        val spec = block?.spec as? ScaffoldSpec.Mannequin3D
        if (block == null || spec == null || block.locked) return emptyList()
        val display = MannequinScaffold.build(spec)
        return MannequinScaffold.jointHandles(spec).map { handle ->
            handle.joint to display.mapPoint(handle.point, block.transform)
        }
    }
}
