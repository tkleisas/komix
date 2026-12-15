package dev.komix.app.editor

import dev.komix.core.model.Point
import dev.komix.render.BucketMasker

/** Bucket tap: recolour an existing fill, or mask a new region from the ink boundary. */
fun EditorStateHolder.fillBucket(scenePoint: Point) {
    val panel = activePanel ?: return
    if (fillSelection.selectAt(panel, scenePoint)) return
    BucketMasker.createMask(panel, scenePoint)?.let { mask ->
        panels.fillShape(mask, fillColorArgb, fillExpandPt, fillFeatherPt)
    }
}
