package dev.komix.app.editor

import dev.komix.core.model.ComicProject
import dev.komix.core.model.InkStroke

internal fun nextStrokeNumber(restored: ComicProject): Int = restored.pages
    .flatMap { it.panels }
    .flatMap { it.scene.layers }
    .flatMap { it.items }
    .filterIsInstance<InkStroke>()
    .mapNotNull { it.id.value.removePrefix("stroke-").toIntOrNull() }
    .maxOrNull()
    ?.plus(1)
    ?: 0
