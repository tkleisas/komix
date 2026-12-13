package dev.komix.core.model

enum class CameraEasing {
    LINEAR,
    SMOOTH
}

/** A camera target and the time spent travelling to it and holding. */
data class CameraKeyframe(
    val focus: RectPt,
    val travelMs: Int = 700,
    val holdMs: Int = 1200,
    val easing: CameraEasing = CameraEasing.SMOOTH,
    val pageIndex: Int = 0,
    val label: String = ""
) {
    init {
        require(travelMs >= 0) { "Camera travel time must not be negative" }
        require(holdMs >= 0) { "Camera hold time must not be negative" }
        require(pageIndex >= 0) { "Camera page index must not be negative" }
    }
}

data class CameraFrame(val pageIndex: Int, val focus: RectPt)

/** Moves a shot focus by a page-space delta, clamped inside [pageBounds]. */
fun CameraKeyframe.shiftedFocus(dxPt: Float, dyPt: Float, pageBounds: RectPt): CameraKeyframe {
    val width = focus.width.coerceAtMost(pageBounds.width)
    val height = focus.height.coerceAtMost(pageBounds.height)
    val x = (focus.x + dxPt).coerceIn(pageBounds.x, pageBounds.right - width)
    val y = (focus.y + dyPt).coerceIn(pageBounds.y, pageBounds.bottom - height)
    return copy(focus = RectPt(x, y, width, height))
}

/** A deterministic silent camera tour over one or more project pages. */
data class CameraTour(
    val keyframes: List<CameraKeyframe>,
    val fps: Int = 30,
    val widthPx: Int = 1920,
    val heightPx: Int = 1080
) {
    init {
        require(keyframes.isNotEmpty()) { "A camera tour needs at least one keyframe" }
        require(fps in 1..MAX_FPS) { "Camera tour fps must be between 1 and $MAX_FPS" }
        require(widthPx > 0 && heightPx > 0) { "Camera tour size must be positive" }
    }

    val durationMs: Int
        get() = keyframes.first().holdMs + keyframes.drop(1).sumOf { it.travelMs + it.holdMs }

    fun frameAt(timeMs: Int): CameraFrame {
        var remaining = timeMs.coerceIn(0, durationMs)
        phases().forEach { phase ->
            if (remaining <= phase.durationMs) return phase.frameAt(remaining)
            remaining -= phase.durationMs
        }
        val last = keyframes.last()
        return CameraFrame(last.pageIndex, last.focus)
    }

    fun focusAt(timeMs: Int): RectPt = frameAt(timeMs).focus

    private fun phases(): List<CameraPhase> = buildList {
        val first = keyframes.first()
        add(CameraPhase.Hold(first.pageIndex, first.focus, first.holdMs))
        var previous = first
        keyframes.drop(1).forEach { keyframe ->
            if (keyframe.travelMs > 0) {
                add(
                    CameraPhase.Travel(
                        fromPage = previous.pageIndex,
                        from = previous.focus,
                        toPage = keyframe.pageIndex,
                        to = keyframe.focus,
                        easing = keyframe.easing,
                        durationMs = keyframe.travelMs
                    )
                )
            }
            if (keyframe.holdMs > 0) {
                add(CameraPhase.Hold(keyframe.pageIndex, keyframe.focus, keyframe.holdMs))
            }
            previous = keyframe
        }
    }.filter { it.durationMs > 0 }

    private sealed interface CameraPhase {
        val durationMs: Int
        fun frameAt(elapsedMs: Int): CameraFrame

        data class Hold(val pageIndex: Int, val focus: RectPt, override val durationMs: Int) : CameraPhase {
            override fun frameAt(elapsedMs: Int): CameraFrame = CameraFrame(pageIndex, focus)
        }

        data class Travel(
            val fromPage: Int,
            val from: RectPt,
            val toPage: Int,
            val to: RectPt,
            val easing: CameraEasing,
            override val durationMs: Int
        ) : CameraPhase {
            override fun frameAt(elapsedMs: Int): CameraFrame {
                if (fromPage != toPage) return CameraFrame(toPage, to)
                val progress = elapsedMs.toFloat() / durationMs
                return CameraFrame(toPage, lerp(from, to, ease(progress, easing)))
            }
        }
    }

    companion object {
        private const val MAX_FPS = 120
        private const val INTRO_HOLD_MS = 800
        private const val PAGE_TRAVEL_MS = 900
        private const val PANEL_TRAVEL_MS = 850
        private const val PANEL_HOLD_MS = 1400
        private const val OUTRO_TRAVEL_MS = 950
        private const val OUTRO_HOLD_MS = 1100
        private const val PANEL_PADDING_PT = 12f

        fun autoForPage(page: ComicPage): CameraTour = autoForPages(listOf(page))

        fun autoForPages(pages: List<ComicPage>): CameraTour {
            require(pages.isNotEmpty()) { "A camera tour needs at least one page" }
            val keyframes = buildList {
                pages.forEachIndexed { pageIndex, page ->
                    val pageRect = RectPt(0f, 0f, page.spec.widthPt, page.spec.heightPt)
                    add(
                        CameraKeyframe(
                            focus = pageRect,
                            travelMs = if (pageIndex == 0) 0 else PAGE_TRAVEL_MS,
                            holdMs = INTRO_HOLD_MS,
                            pageIndex = pageIndex,
                            label = "Page ${pageIndex + 1}"
                        )
                    )
                    page.panels.sortedBy { it.readingOrder }.forEachIndexed { panelIndex, panel ->
                        val focus = panel.frame.expanded(PANEL_PADDING_PT).clampedTo(pageRect)
                        add(
                            CameraKeyframe(
                                focus = focus,
                                travelMs = PANEL_TRAVEL_MS,
                                holdMs = PANEL_HOLD_MS,
                                pageIndex = pageIndex,
                                label = "Page ${pageIndex + 1} · panel ${panelIndex + 1}"
                            )
                        )
                    }
                }
                val lastPage = pages.lastIndex
                val lastPageRect = pages.last().let {
                    RectPt(0f, 0f, it.spec.widthPt, it.spec.heightPt)
                }
                add(
                    CameraKeyframe(
                        focus = lastPageRect,
                        travelMs = OUTRO_TRAVEL_MS,
                        holdMs = OUTRO_HOLD_MS,
                        pageIndex = lastPage,
                        label = "Page ${lastPage + 1} · outro"
                    )
                )
            }
            return CameraTour(keyframes)
        }

        private fun RectPt.clampedTo(page: RectPt): RectPt {
            val clampedWidth = width.coerceAtMost(page.width)
            val clampedHeight = height.coerceAtMost(page.height)
            val left = x.coerceIn(page.x, page.right - clampedWidth)
            val top = y.coerceIn(page.y, page.bottom - clampedHeight)
            return RectPt(left, top, clampedWidth, clampedHeight)
        }
    }
}

private const val SMOOTH_CURVE = 3f

private fun ease(value: Float, easing: CameraEasing): Float = when (easing) {
    CameraEasing.LINEAR -> value.coerceIn(0f, 1f)

    CameraEasing.SMOOTH -> {
        val t = value.coerceIn(0f, 1f)
        t * t * (SMOOTH_CURVE - 2f * t)
    }
}

private fun lerp(from: RectPt, to: RectPt, progress: Float): RectPt = RectPt(
    x = from.x + (to.x - from.x) * progress,
    y = from.y + (to.y - from.y) * progress,
    width = from.width + (to.width - from.width) * progress,
    height = from.height + (to.height - from.height) * progress
)
