package dev.komix.core.model

/**
 * Immutable wrapper around the opaque AndroidX Ink `StrokeInputBatch` bytes.
 * The source array is defensively copied and every read returns a copy, so a
 * persisted stroke cannot be mutated through a shared ByteArray reference.
 */
class StrokePayload private constructor(private val bytes: ByteArray) {
    val size: Int get() = bytes.size

    fun toByteArray(): ByteArray = bytes.copyOf()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StrokePayload) return false
        return bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int = bytes.contentHashCode()

    override fun toString(): String = "StrokePayload(size=$size)"

    companion object {
        fun of(bytes: ByteArray): StrokePayload {
            require(bytes.isNotEmpty()) { "Stroke payload must not be empty" }
            return StrokePayload(bytes.copyOf())
        }
    }
}
