package dev.komix.app.editor

import dev.komix.core.model.RectPt
import dev.komix.core.model.ReferenceImageBlock
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldTransform
import dev.komix.scaffold.ScaffoldEngine

/** Shared move, resize, and rotate mutations for references and scaffolds. */
class ConstructionTransformController(
    private val selectedReference: () -> ReferenceImageBlock?,
    private val selectedScaffold: () -> ScaffoldBlock?,
    private val selectedScaffoldSelection: () -> EditorStateHolder.ScaffoldSelection?,
    private val referenceImages: () -> ReferenceImageController,
    private val updateScaffold: (EditorStateHolder.ScaffoldSelection, ScaffoldBlock) -> Unit
) {
    val bounds: RectPt? get() = selectedReference()?.bounds ?: selectedScaffold()?.bounds

    fun move(dx: Float, dy: Float) {
        require(dx.isFinite() && dy.isFinite()) { "Construction movement must be finite" }
        selectedReference()?.takeUnless { it.locked }?.let { image ->
            referenceImages().update(image, image.copy(bounds = image.bounds.translated(dx, dy)))
        }
        mutateScaffold { it.copy(xPt = it.xPt + dx, yPt = it.yPt + dy) }
    }

    fun resize(factor: Float) {
        if (!factor.isFinite() || factor <= 0f) return
        selectedReference()?.takeUnless { it.locked }?.let { image ->
            referenceImages().update(image, image.copy(bounds = image.bounds.scaledAroundCenter(factor)))
        }
        mutateScaffold {
            it.copy(scale = (it.scale * factor).coerceIn(MIN_CONSTRUCTION_SCALE, MAX_CONSTRUCTION_SCALE))
        }
    }

    fun rotate(deltaDegrees: Float) {
        if (!deltaDegrees.isFinite()) return
        selectedReference()?.takeUnless { it.locked }?.let { image ->
            referenceImages().update(image, image.copy(rotationDegrees = image.rotationDegrees + deltaDegrees))
        }
        mutateScaffold { it.copy(rotationDegrees = it.rotationDegrees + deltaDegrees) }
    }

    fun toggleDim() {
        val selection = selectedScaffoldSelection()
        val block = selectedScaffold()
        if (selection == null || block == null) return
        val opacity = if (isDimmed(block)) NORMAL_GUIDE_OPACITY else DIM_GUIDE_OPACITY
        updateScaffold(selection, block.copy(style = block.style.copy(opacity = opacity)))
    }

    private fun mutateScaffold(change: (ScaffoldTransform) -> ScaffoldTransform) {
        val selection = selectedScaffoldSelection()
        val block = selectedScaffold()
        if (selection == null || block == null || block.locked) return
        updateScaffold(selection, block.withTransform(change(block.transform)))
    }

    companion object {
        fun isDimmed(block: ScaffoldBlock?): Boolean =
            (block?.style?.opacity ?: NORMAL_GUIDE_OPACITY) <= DIM_GUIDE_OPACITY + DIM_EPSILON
    }
}

private const val MIN_CONSTRUCTION_SCALE = 0.05f
private const val MAX_CONSTRUCTION_SCALE = 20f
private const val MIN_CONSTRUCTION_EXTENT_PT = 0.01f
private const val DIM_GUIDE_OPACITY = 0.25f
private const val NORMAL_GUIDE_OPACITY = 0.55f
private const val DIM_EPSILON = 0.001f

private fun RectPt.scaledAroundCenter(factor: Float): RectPt {
    val width = (width * factor).coerceAtLeast(MIN_CONSTRUCTION_EXTENT_PT)
    val height = (height * factor).coerceAtLeast(MIN_CONSTRUCTION_EXTENT_PT)
    return RectPt(centerX - width / 2f, centerY - height / 2f, width, height)
}

internal fun ScaffoldBlock.withTransform(newTransform: ScaffoldTransform): ScaffoldBlock {
    val updated = copy(transform = newTransform)
    val display = ScaffoldEngine.build(updated)
    return updated.copy(bounds = display.bounds)
}
