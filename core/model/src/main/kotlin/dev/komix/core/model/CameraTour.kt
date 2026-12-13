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
    val easing: CameraEasing = CameraEasing.SMOOTH
) {
    init {
        require(travelMs >= 0) { "Camera travel time must not be negative" }
        require(holdMs >= 0) { "Camera hold time must not be negative" }
    }
}

/** A deterministic silent camera tour over a page or a set of page focuses. */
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

    fun focusAt(timeMs: Int): RectPt {
        var remaining = timeMs.coerceIn(0, durationMs)
        phases().forEach { phase ->
            if (remaining <= phase.durationMs) return phase.focusAt(remaining)
            remaining -= phase.durationMs
        }
        return keyframes.last().focus
    }

    private fun phases(): List<CameraPhase> = buildList {
        add(CameraPhase.Hold(keyframes.first().focus, keyframes.first().holdMs))
        var previous = keyframes.first().focus
        keyframes.drop(1).forEach { keyframe ->
            if (keyframe.travelMs > 0) {
                add(CameraPhase.Travel(previous, keyframe.focus, keyframe.easing, keyframe.travelMs))
            }
            if (keyframe.holdMs > 0) {
                add(CameraPhase.Hold(keyframe.focus, keyframe.holdMs))
            }
            previous = keyframe.focus
        }
    }.filter { it.durationMs > 0 }

    private sealed interface CameraPhase {
        val durationMs: Int
        fun focusAt(elapsedMs: Int): RectPt

        data class Hold(val focus: RectPt, override val durationMs: Int) : CameraPhase {
            override fun focusAt(elapsedMs: Int): RectPt = focus
        }

        data class Travel(val from: RectPt, val to: RectPt, val easing: CameraEasing, override val durationMs: Int) :
            CameraPhase {
            override fun focusAt(elapsedMs: Int): RectPt {
                val progress = elapsedMs.toFloat() / durationMs
                return lerp(from, to, ease(progress, easing))
            }
        }
    }

    companion object {
        private const val MAX_FPS = 120
        private const val PANEL_PADDING_PT = 12f
        private const val INTRO_HOLD_MS = 800
        private const val TRAVEL_MS = 850
        private const val PANEL_HOLD_MS = 1400
        private const val OUTRO_TRAVEL_MS = 950
        private const val OUTRO_HOLD_MS = 1100

        fun autoForPage(page: ComicPage): CameraTour {
            val pageRect = RectPt(0f, 0f, page.spec.widthPt, page.spec.heightPt)
            val panels = page.panels.sortedBy { it.readingOrder }
            val keyframes = buildList {
                add(CameraKeyframe(pageRect, travelMs = 0, holdMs = INTRO_HOLD_MS))
                panels.forEach { panel ->
                    val focus = panel.frame.expanded(PANEL_PADDING_PT).clampedTo(pageRect)
                    add(CameraKeyframe(focus, travelMs = TRAVEL_MS, holdMs = PANEL_HOLD_MS))
                }
                add(
                    CameraKeyframe(
                        pageRect,
                        travelMs = OUTRO_TRAVEL_MS,
                        holdMs = OUTRO_HOLD_MS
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
