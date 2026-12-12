package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ValidationTest {
    @Test
    fun `page rejects duplicate panel ids and z-orders`() {
        val base = testPage()
        val panel = base.panels.single()

        assertFailsWith<IllegalArgumentException> {
            base.copy(panels = listOf(panel, panel.copy(z = 1, readingOrder = 1)))
        }
        assertFailsWith<IllegalArgumentException> {
            base.copy(panels = listOf(panel, panel.copy(id = PanelId("other"), readingOrder = 1)))
        }
        assertFailsWith<IllegalArgumentException> {
            base.copy(panels = listOf(panel, panel.copy(id = PanelId("other"), z = 1)))
        }
    }

    @Test
    fun `scene layer rejects duplicate item ids and z-orders`() {
        val first = testStroke(id = "a", z = 0)
        val second = testStroke(id = "b", z = 1)

        assertFailsWith<IllegalArgumentException> {
            SceneLayer(
                id = inkLayerId,
                name = "Ink",
                kind = LayerKind.INK,
                z = 0,
                items = listOf(first, first.copy(z = 1))
            )
        }
        assertFailsWith<IllegalArgumentException> {
            SceneLayer(
                id = inkLayerId,
                name = "Ink",
                kind = LayerKind.INK,
                z = 0,
                items = listOf(first, second.copy(z = 0))
            )
        }
    }

    @Test
    fun `scene rejects duplicate layer ids and z-orders`() {
        val layer = SceneLayer(LayerId("a"), "A", LayerKind.INK, 0)
        val sameId = layer.copy(z = 1)
        val sameZ = layer.copy(id = LayerId("b"))

        assertFailsWith<IllegalArgumentException> {
            PanelScene(layers = listOf(layer, sameId))
        }
        assertFailsWith<IllegalArgumentException> {
            PanelScene(layers = listOf(layer, sameZ))
        }
    }

    @Test
    fun `brush and layer values are validated`() {
        assertFailsWith<IllegalArgumentException> { BrushSpec(sizePt = 0f) }
        assertFailsWith<IllegalArgumentException> { BrushSpec(sizePt = 1f, epsilonPt = 2f) }
        assertFailsWith<IllegalArgumentException> {
            SceneLayer(LayerId("a"), "", LayerKind.INK, 0)
        }
        assertFailsWith<IllegalArgumentException> {
            SceneLayer(LayerId("a"), "A", LayerKind.INK, 0, opacity = 1.1f)
        }
        assertFailsWith<IllegalArgumentException> {
            PanelBorder(widthPt = 0f)
        }
    }

    @Test
    fun `scaffold defaults are locked and transforms are finite`() {
        val scaffold = testScaffold()

        assertTrue(scaffold.locked)
        assertEquals(ScaffoldKind.LOOMIS_HEAD, scaffold.spec.kind)
        assertFailsWith<IllegalArgumentException> {
            ScaffoldTransform(scale = 0f)
        }
        assertFailsWith<IllegalArgumentException> {
            ScaffoldSpec.BodyProportions(headUnits = 2)
        }
    }

    @Test
    fun `ink equality compares byte content`() {
        val first = testStroke()
        val second = testStroke()

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun `stroke payload is immutable and content-addressed`() {
        val source = byteArrayOf(1, 2, 3)
        val payload = StrokePayload.of(source)
        source[0] = 9
        assertEquals(1, payload.toByteArray()[0])

        val read = payload.toByteArray()
        read[1] = 8
        assertEquals(2, payload.toByteArray()[1])
        assertEquals(StrokePayload.of(byteArrayOf(1, 2, 3)), payload)
    }

    @Test
    fun `ids and page specs reject invalid values`() {
        assertFailsWith<IllegalArgumentException> { PageId(" ") }
        assertFailsWith<IllegalArgumentException> { ItemId("") }
        assertFailsWith<IllegalArgumentException> { PageSpec(0f, 100f) }
        assertFailsWith<IllegalArgumentException> { PageSpec(100f, Float.NaN) }
    }
}
