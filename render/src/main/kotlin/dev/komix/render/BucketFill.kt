package dev.komix.render

/** Flood fill and boundary dilation used by the bucket fill tool. */
object BucketFill {
    @Suppress("CyclomaticComplexMethod", "NestedBlockDepth")
    fun dilate(blocked: BooleanArray, width: Int, height: Int, radius: Int): BooleanArray {
        if (radius <= 0) return blocked.copyOf()
        val horizontal = BooleanArray(blocked.size)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                if (blocked[row + x]) {
                    val start = (x - radius).coerceAtLeast(0)
                    val end = (x + radius).coerceAtMost(width - 1)
                    for (neighbor in start..end) horizontal[row + neighbor] = true
                }
            }
        }
        val result = BooleanArray(blocked.size)
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (horizontal[y * width + x]) {
                    val start = (y - radius).coerceAtLeast(0)
                    val end = (y + radius).coerceAtMost(height - 1)
                    for (neighbor in start..end) result[neighbor * width + x] = true
                }
            }
        }
        return result
    }

    @Suppress("NestedBlockDepth")
    fun fill(blocked: BooleanArray, width: Int, height: Int, startX: Int, startY: Int): BooleanArray {
        val filled = BooleanArray(blocked.size)
        if (startX in 0 until width && startY in 0 until height) {
            val start = startY * width + startX
            if (!blocked[start]) {
                val queue = IntArray(blocked.size)
                var head = 0
                var tail = 0
                queue[tail++] = start
                filled[start] = true
                while (head < tail) {
                    val index = queue[head++]
                    val x = index % width
                    val y = index / width
                    if (x > 0) tail = enqueue(index - 1, blocked, filled, queue, tail)
                    if (x < width - 1) tail = enqueue(index + 1, blocked, filled, queue, tail)
                    if (y > 0) tail = enqueue(index - width, blocked, filled, queue, tail)
                    if (y < height - 1) tail = enqueue(index + width, blocked, filled, queue, tail)
                }
            }
        }
        return filled
    }

    private fun enqueue(index: Int, blocked: BooleanArray, filled: BooleanArray, queue: IntArray, tail: Int): Int {
        if (blocked[index] || filled[index]) return tail
        filled[index] = true
        queue[tail] = index
        return tail + 1
    }
}
