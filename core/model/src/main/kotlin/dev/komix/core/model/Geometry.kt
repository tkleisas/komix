package dev.komix.core.model

import kotlin.math.max
import kotlin.math.min

/** A point in points. Document coordinates are always finite. */
data class Point(val x: Float, val y: Float) {
    init {
        require(x.isFinite() && y.isFinite()) { "Point must be finite, was ($x, $y)" }
    }

    companion object {
        val Zero = Point(0f, 0f)
    }
}

/**
 * A page-space or scene-space rectangle. The origin is the top-left corner.
 * Width and height are positive so an empty rectangle cannot enter the document.
 */
data class RectPt(val x: Float, val y: Float, val width: Float, val height: Float) {
    init {
        require(x.isFinite() && y.isFinite() && width.isFinite() && height.isFinite()) {
            "Rect must be finite, was ($x, $y, $width, $height)"
        }
        require(width > 0f) { "Rect width must be positive, was $width" }
        require(height > 0f) { "Rect height must be positive, was $height" }
    }

    val right: Float get() = x + width
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f
    val center: Point get() = Point(centerX, centerY)

    fun contains(point: Point): Boolean = point.x >= x && point.x <= right && point.y >= y && point.y <= bottom

    fun translated(dx: Float, dy: Float): RectPt = copy(x = x + dx, y = y + dy)

    fun intersects(other: RectPt): Boolean = x < other.right && right > other.x && y < other.bottom && bottom > other.y

    fun expanded(amount: Float): RectPt {
        require(amount.isFinite() && amount >= 0f) { "Expansion must be finite and non-negative" }
        return RectPt(
            x = x - amount,
            y = y - amount,
            width = width + amount * 2f,
            height = height + amount * 2f
        )
    }

    fun union(other: RectPt): RectPt {
        val left = min(x, other.x)
        val top = min(y, other.y)
        val right = max(right, other.right)
        val bottom = max(bottom, other.bottom)
        return RectPt(left, top, right - left, bottom - top)
    }

    /** Shrinks the rect on every side. Returns null when the inset collapses it. */
    fun inset(amount: Float): RectPt? {
        require(amount >= 0f) { "Inset must not be negative" }
        val newWidth = width - amount * 2f
        val newHeight = height - amount * 2f
        if (newWidth <= 0f || newHeight <= 0f) return null
        return RectPt(x + amount, y + amount, newWidth, newHeight)
    }
}
