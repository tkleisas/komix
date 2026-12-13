package dev.komix.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CameraTourTest {
    @Test
    fun `auto tour visits the page and every panel in reading order`() {
        val page = testPage()
        val tour = CameraTour.autoForPage(page)

        assertEquals(3, tour.keyframes.size)
        assertEquals(0f, tour.focusAt(0).x)
        assertEquals(0f, tour.focusAt(0).y)
        assertEquals(page.spec.widthPt, tour.focusAt(0).width)

        val panelFocus = tour.focusAt(800 + 850 + 10)
        val frame = page.panels.first().frame
        assertEquals(0f, panelFocus.x)
        assertEquals(frame.y - 12f, panelFocus.y)
        assertEquals(frame.width + 24f, panelFocus.width)
        assertTrue(tour.durationMs > 4000)
    }

    @Test
    fun `linear interpolation reaches the midpoint between focuses`() {
        val tour = CameraTour(
            keyframes = listOf(
                CameraKeyframe(RectPt(0f, 0f, 100f, 100f), travelMs = 0, holdMs = 0),
                CameraKeyframe(
                    RectPt(100f, 50f, 50f, 25f),
                    travelMs = 100,
                    holdMs = 0,
                    easing = CameraEasing.LINEAR
                )
            )
        )

        val midpoint = tour.focusAt(50)
        assertEquals(50f, midpoint.x)
        assertEquals(25f, midpoint.y)
        assertEquals(75f, midpoint.width)
        assertEquals(62.5f, midpoint.height)
    }

    @Test
    fun `tour rejects empty and invalid keyframes`() {
        assertFailsWith<IllegalArgumentException> { CameraTour(emptyList()) }
        assertFailsWith<IllegalArgumentException> {
            CameraTour(listOf(CameraKeyframe(RectPt(0f, 0f, 10f, 10f), travelMs = -1)))
        }
        assertFailsWith<IllegalArgumentException> {
            CameraTour(listOf(CameraKeyframe(RectPt(0f, 0f, 10f, 10f))), fps = 0)
        }
    }
}
