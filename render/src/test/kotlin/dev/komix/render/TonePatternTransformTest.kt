package dev.komix.render

import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.RectPt
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.SceneView
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Test

class TonePatternTransformTest {
    @Test
    fun `panel transform anchors page-space cells in scene coordinates`() {
        val panel = Panel(
            id = PanelId("panel"),
            frame = RectPt(10f, 20f, 200f, 150f),
            z = 0,
            readingOrder = 0,
            scene = PanelScene(
                view = SceneView(originXpt = 5f, originYpt = 6f, scale = 2f),
                layers = listOf(
                    SceneLayer(
                        id = LayerId("ink"),
                        name = "Ink",
                        kind = LayerKind.INK,
                        z = 0
                    )
                )
            )
        )

        val transform = TonePatternTransform.fromPanel(panel)

        assertEquals(0.5f, transform.scale)
        assertEquals(0f, transform.offsetX)
        assertEquals(-4f, transform.offsetY)
    }

    @Test
    fun `transform rejects invalid values`() {
        assertFailsWith<IllegalArgumentException> { TonePatternTransform(scale = 0f) }
        assertFailsWith<IllegalArgumentException> { TonePatternTransform(offsetX = Float.NaN) }
    }
}
