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
    fun `multi-page auto tour cuts to the next page and ends there`() {
        val first = testPage()
        val secondPanel = first.panels.first().copy(id = PanelId("panel-2"), z = 1)
        val second = first.copy(
            id = PageId("page-2"),
            position = 1,
            panels = listOf(secondPanel)
        )

        val tour = CameraTour.autoForPages(listOf(first, second))

        assertEquals(5, tour.keyframes.size)
        assertEquals(3, tour.keyframes.count { it.pageIndex == 1 })
        assertEquals(1, tour.frameAt(tour.durationMs).pageIndex)
        val pageTwoStart = 800 + 850 + 1400 + 1
        val cut = tour.frameAt(pageTwoStart)
        assertEquals(1, cut.pageIndex)
        assertEquals(0f, cut.focus.x)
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
    fun `dragging a shot focus is clamped inside the page`() {
        val page = RectPt(0f, 0f, 500f, 400f)
        val shot = CameraKeyframe(focus = RectPt(100f, 100f, 200f, 150f))

        val moved = shot.shiftedFocus(40f, -30f, page)
        assertEquals(RectPt(140f, 70f, 200f, 150f), moved.focus)

        val clamped = shot.shiftedFocus(-500f, 900f, page)
        assertEquals(0f, clamped.focus.x)
        assertEquals(250f, clamped.focus.y)
        assertEquals(2560f, CameraTour(listOf(shot), fps = 60, widthPx = 2560, heightPx = 1440).widthPx.toFloat())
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
