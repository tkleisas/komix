@file:Suppress("MagicNumber") // Standard LRU load factor and initial capacity.

package dev.komix.render

import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldTransform
import dev.komix.scaffold.ScaffoldDisplayList
import dev.komix.scaffold.ScaffoldEngine

/**
 * Small LRU cache of resolved scaffold display lists. Posing changes the spec
 * and therefore the key; unchanged guides on other panels are reused.
 */
object ScaffoldRenderCache {
    private const val MAX_ENTRIES = 64
    private val cache = object : LinkedHashMap<Key, ScaffoldDisplayList>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, ScaffoldDisplayList>?): Boolean =
            size > MAX_ENTRIES
    }

    fun displayList(block: ScaffoldBlock): ScaffoldDisplayList {
        val key = Key(block.spec, block.transform)
        synchronized(cache) {
            cache[key]?.let { return it }
            val display = ScaffoldEngine.build(block)
            cache[key] = display
            return display
        }
    }

    fun clear() {
        synchronized(cache) { cache.clear() }
    }

    private data class Key(val spec: ScaffoldSpec, val transform: ScaffoldTransform)
}
