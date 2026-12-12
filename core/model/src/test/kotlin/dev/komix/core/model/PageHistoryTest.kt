package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PageHistoryTest {
    private fun items(page: ComicPage): List<SceneItem> = page.panel(panelId)?.scene?.layer(inkLayerId)?.items.orEmpty()

    @Test
    fun `add stroke is undoable and redoable`() {
        val history = PageHistory(testPage())
        val stroke = testStroke()

        history.execute(AddSceneItem(pageId, panelId, inkLayerId, stroke))
        assertEquals(listOf(stroke), items(history.current))
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)

        history.undo()
        assertTrue(items(history.current).isEmpty())
        assertTrue(history.canRedo)

        history.redo()
        assertEquals(listOf(stroke), items(history.current))
    }

    @Test
    fun `a new edit clears redo`() {
        val history = PageHistory(testPage())
        history.execute(AddSceneItem(pageId, panelId, inkLayerId, testStroke("a", 0)))
        history.undo()
        assertTrue(history.canRedo)

        history.execute(AddSceneItem(pageId, panelId, inkLayerId, testStroke("b", 0)))
        assertFalse(history.canRedo)
        assertEquals(listOf("b"), items(history.current).map { it.id.value })
    }

    @Test
    fun `composite edits undo as one step`() {
        val history = PageHistory(testPage())
        val first = testStroke("a", 0)
        val second = testStroke("b", 1)
        val edit = CompositeEdit(
            pageId,
            listOf(
                AddSceneItem(pageId, panelId, inkLayerId, first),
                AddSceneItem(pageId, panelId, inkLayerId, second)
            )
        )

        history.execute(edit)
        assertEquals(2, items(history.current).size)
        assertEquals(1, history.undoDepth)

        history.undo()
        assertTrue(items(history.current).isEmpty())
    }

    @Test
    fun `history is bounded and drops the oldest edit`() {
        val history = PageHistory(testPage(), maxDepth = 2)
        history.execute(AddSceneItem(pageId, panelId, inkLayerId, testStroke("a", 0)))
        history.execute(AddSceneItem(pageId, panelId, inkLayerId, testStroke("b", 1)))
        history.execute(AddSceneItem(pageId, panelId, inkLayerId, testStroke("c", 2)))

        assertEquals(2, history.undoDepth)
        history.undo()
        history.undo()
        assertFalse(history.canUndo)
        assertEquals(listOf("a"), items(history.current).map { it.id.value })
    }

    @Test
    fun `wrong page and duplicate items fail without changing history`() {
        val history = PageHistory(testPage())
        val stroke = testStroke()
        history.execute(AddSceneItem(pageId, panelId, inkLayerId, stroke))
        val before = history.current

        assertFailsWith<IllegalArgumentException> {
            history.execute(
                AddSceneItem(PageId("other"), panelId, inkLayerId, testStroke("b", 1))
            )
        }
        assertFailsWith<IllegalArgumentException> {
            history.execute(
                AddSceneItem(pageId, panelId, inkLayerId, testStroke("stroke-1", 1))
            )
        }
        assertEquals(before, history.current)
        assertEquals(1, history.undoDepth)
    }

    @Test
    fun `locked panels and layers reject edits`() {
        val lockedPanel = testPage().mapPanel(panelId) { it.copy(locked = true) }
        val panelHistory = PageHistory(lockedPanel)
        assertFailsWith<IllegalArgumentException> {
            panelHistory.execute(AddSceneItem(pageId, panelId, inkLayerId, testStroke()))
        }

        val lockedLayerPage = testPage().mapPanel(panelId) { panel ->
            panel.withLayer(inkLayerId) { it.copy(locked = true) }
        }
        val layerHistory = PageHistory(lockedLayerPage)
        assertFailsWith<IllegalArgumentException> {
            layerHistory.execute(AddSceneItem(pageId, panelId, inkLayerId, testStroke()))
        }
    }

    @Test
    fun `remove scene item has an additive inverse`() {
        val stroke = testStroke()
        val pageWithStroke = AddSceneItem(pageId, panelId, inkLayerId, stroke).apply(testPage())
        val remove = RemoveSceneItem(pageId, panelId, inkLayerId, stroke)
        val removed = remove.apply(pageWithStroke)

        assertTrue(items(removed).isEmpty())
        val restored = remove.inverse().apply(removed)
        assertEquals(listOf(stroke), items(restored))
    }

    @Test
    fun `history validates depth and empty composites`() {
        assertFailsWith<IllegalArgumentException> { PageHistory(testPage(), maxDepth = 0) }
        assertFailsWith<IllegalArgumentException> { CompositeEdit(pageId, emptyList()) }
    }

    @Test
    fun `undo and redo return null when empty`() {
        val history = PageHistory(testPage())
        assertNull(history.undo())
        assertNull(history.redo())
        assertNotNull(history.current)
    }
}
