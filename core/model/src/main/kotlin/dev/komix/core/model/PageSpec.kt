package dev.komix.core.model

/** Physical page size in PDF points (1/72 inch). */
data class PageSpec(val widthPt: Float, val heightPt: Float) {
    init {
        require(widthPt.isFinite() && heightPt.isFinite()) {
            "Page dimensions must be finite, was ($widthPt, $heightPt)"
        }
        require(widthPt > 0f && heightPt > 0f) {
            "Page dimensions must be positive, was ($widthPt, $heightPt)"
        }
    }

    companion object {
        val A4Portrait: PageSpec = PageSpec(widthPt = 595f, heightPt = 842f)
        val A4Landscape: PageSpec = PageSpec(widthPt = 842f, heightPt = 595f)
        val USLetter: PageSpec = PageSpec(widthPt = 612f, heightPt = 792f)
        val USComicTrim: PageSpec = PageSpec(widthPt = 477f, heightPt = 733f)
        val Widescreen16x10: PageSpec = PageSpec(widthPt = 960f, heightPt = 600f)
    }
}

/** Maps page points to screen pixels and back. */
data class PageViewport(val scale: Float, val offsetX: Float, val offsetY: Float) {
    init {
        require(scale.isFinite() && scale > 0f) { "Viewport scale must be positive" }
        require(offsetX.isFinite() && offsetY.isFinite()) { "Viewport offset must be finite" }
    }

    fun pageToScreen(pagePoint: Point): Point =
        Point(x = offsetX + pagePoint.x * scale, y = offsetY + pagePoint.y * scale)

    fun screenToPage(screenPoint: Point): Point =
        Point(x = (screenPoint.x - offsetX) / scale, y = (screenPoint.y - offsetY) / scale)

    fun zoomAndPan(focus: Point, zoomFactor: Float, pan: Point, minScale: Float, maxScale: Float): PageViewport {
        require(zoomFactor.isFinite() && zoomFactor > 0f) { "Zoom factor must be positive and finite" }
        require(minScale.isFinite() && minScale > 0f) { "Minimum scale must be positive and finite" }
        require(maxScale.isFinite() && maxScale >= minScale) { "Maximum scale must be at least the minimum" }

        val newScale = (scale * zoomFactor).coerceIn(minScale, maxScale)
        val scaleRatio = newScale / scale
        return PageViewport(
            scale = newScale,
            offsetX = focus.x - (focus.x - offsetX) * scaleRatio + pan.x,
            offsetY = focus.y - (focus.y - offsetY) * scaleRatio + pan.y
        )
    }

    companion object {
        fun fit(
            spec: PageSpec,
            containerWidthPx: Float,
            containerHeightPx: Float,
            paddingPx: Float = 0f
        ): PageViewport {
            require(containerWidthPx > 0f) { "Container width must be positive" }
            require(containerHeightPx > 0f) { "Container height must be positive" }
            require(paddingPx >= 0f) { "Padding must not be negative" }
            val availableWidth = (containerWidthPx - paddingPx * 2f).coerceAtLeast(1f)
            val availableHeight = (containerHeightPx - paddingPx * 2f).coerceAtLeast(1f)
            val scale = minOf(availableWidth / spec.widthPt, availableHeight / spec.heightPt)
            val scaledWidth = spec.widthPt * scale
            val scaledHeight = spec.heightPt * scale
            return PageViewport(
                scale = scale,
                offsetX = (containerWidthPx - scaledWidth) / 2f,
                offsetY = (containerHeightPx - scaledHeight) / 2f
            )
        }
    }
}
