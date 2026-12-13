package dev.komix.core.model

enum class ToneKind {
    DOTS,
    LINES,
    CROSSHATCH,
    NOISE,
    SOLID
}

/** Print channel metadata for a later CMYK separation pass. */
enum class ToneChannel {
    KEY,
    CYAN,
    MAGENTA,
    YELLOW,
    COMPOSITE
}

enum class FillBlendMode {
    NORMAL,
    MULTIPLY,
    SCREEN
}

data class ToneGradient(val start: Float, val end: Float, val angleDegrees: Float, val radial: Boolean = false) {
    init {
        require(start.isFinite() && end.isFinite()) { "Tone gradient bounds must be finite" }
        require(start in 0f..1f && end in 0f..1f) {
            "Tone gradient bounds must be between 0 and 1"
        }
        require(angleDegrees.isFinite()) { "Tone gradient angle must be finite" }
    }
}

data class ToneSpec(
    val kind: ToneKind = ToneKind.DOTS,
    val foregroundArgb: Int = 0xFF111111.toInt(),
    val backgroundArgb: Int? = null,
    val coverage: Float = 0.5f,
    val frequencyLpi: Float = 60f,
    val angleDegrees: Float = 45f,
    val dotGain: Float = 0f,
    val softness: Float = 0f,
    val minDotRatio: Float = 0.02f,
    val maxDotRatio: Float = 0.98f,
    val channel: ToneChannel = ToneChannel.KEY,
    val gradient: ToneGradient? = null
) {
    init {
        require(frequencyLpi.isFinite() && frequencyLpi > 0f) {
            "Tone frequency must be positive"
        }
        require(angleDegrees.isFinite()) { "Tone angle must be finite" }
        require(coverage.isFinite() && coverage in 0f..1f) {
            "Tone coverage must be between 0 and 1"
        }
        require(dotGain in -1f..1f) { "Tone dot gain must be between -1 and 1" }
        require(softness in 0f..1f) { "Tone softness must be between 0 and 1" }
        require(minDotRatio in 0f..1f && maxDotRatio in 0f..1f) {
            "Tone dot ratios must be between 0 and 1"
        }
        require(minDotRatio <= maxDotRatio) { "Tone min dot ratio must not exceed max" }
    }
}
