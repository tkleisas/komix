package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PageLayerCommandsTest {
    @Test
    fun `page layer item commands apply and invert`() {
        val page = testPage()
        val layer = SceneLayer(
            id = LayerId("page-lettering"),
            name = "Page lettering",
            kind = LayerKind.LETTERING,
            z = 0
        )
        val withLayer = AddPageLayer(page.id, layer).apply(page)
        val bubble = BubbleBlock(
            id = ItemId("page-bubble"),
            z = 0,
            bounds = RectPt(100f, 200f, 300f, 80f),
            text = "Caption"
        )
        val withBubble = AddPageSceneItem(page.id, layer.id, bubble).apply(withLayer)

        assertEquals(bubble, withBubble.pageLayer(layer.id)?.item(bubble.id))

        val moved = bubble.copy(bounds = bubble.bounds.translated(10f, 20f))
        val update = UpdatePageSceneItem(page.id, layer.id, bubble, moved)
        val updated = update.apply(withBubble)
        assertEquals(moved, updated.pageLayer(layer.id)?.item(bubble.id))
        assertEquals(bubble, update.inverse().apply(updated).pageLayer(layer.id)?.item(bubble.id))

        val withoutBubble = RemovePageSceneItem(page.id, layer.id, bubble).apply(withBubble)
        assertNull(withoutBubble.pageLayer(layer.id)?.item(bubble.id))

        val withoutLayer = RemovePageLayer(page.id, layer).apply(withLayer)
        assertNull(withoutLayer.pageLayer(layer.id))
    }
}
