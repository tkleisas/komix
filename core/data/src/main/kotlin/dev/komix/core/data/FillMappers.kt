package dev.komix.core.data

import dev.komix.core.model.ColorFill
import dev.komix.core.model.FillShape
import dev.komix.core.model.ItemId
import dev.komix.core.model.Point
import dev.komix.core.model.ToneChannel
import dev.komix.core.model.ToneFill
import dev.komix.core.model.ToneGradient
import dev.komix.core.model.ToneKind
import dev.komix.core.model.ToneSpec

internal fun ColorFill.colorFillDto(): ItemDto = ItemDto(
    type = "colorFill",
    id = id.value,
    z = z,
    locked = locked,
    bounds = bounds.toDto(),
    fillShape = shape.toDto(),
    colorFill = ColorFillDto(colorArgb, opacity, blendMode.name, expandPt, featherPt)
)

internal fun ToneFill.toneFillDto(): ItemDto = ItemDto(
    type = "toneFill",
    id = id.value,
    z = z,
    locked = locked,
    bounds = bounds.toDto(),
    fillShape = shape.toDto(),
    toneFill = ToneFillDto(tone.toDto(), opacity, blendMode.name, expandPt, featherPt)
)

internal fun ItemDto.colorFillItem(): ColorFill {
    val dto = requireNotNull(colorFill) { "Colour fill $id is missing fill data" }
    return ColorFill(
        id = ItemId(id),
        z = z,
        bounds = bounds.toDomain(),
        locked = locked,
        shape = fillShape?.toDomain() ?: FillShape.Bounds,
        colorArgb = dto.colorArgb,
        opacity = dto.opacity,
        blendMode = enumValue(dto.blendMode, "fill blend mode"),
        expandPt = dto.expandPt,
        featherPt = dto.featherPt
    )
}

internal fun ItemDto.toneFillItem(): ToneFill {
    val dto = requireNotNull(toneFill) { "Tone fill $id is missing tone data" }
    return ToneFill(
        id = ItemId(id),
        z = z,
        bounds = bounds.toDomain(),
        locked = locked,
        shape = fillShape?.toDomain() ?: FillShape.Bounds,
        tone = dto.tone.toDomain(),
        opacity = dto.opacity,
        blendMode = enumValue(dto.blendMode, "fill blend mode"),
        expandPt = dto.expandPt,
        featherPt = dto.featherPt
    )
}

private fun FillShape.toDto(): FillShapeDto = when (this) {
    FillShape.Bounds -> FillShapeDto(type = "bounds")

    is FillShape.Polygon -> FillShapeDto(
        type = "polygon",
        points = points.map { PointDto(it.x, it.y) }
    )

    is FillShape.Mask -> FillShapeDto(type = "mask", pngBase64 = pngBase64)
}

private fun FillShapeDto.toDomain(): FillShape = when (type) {
    "bounds" -> FillShape.Bounds

    "polygon" -> FillShape.Polygon(points.map { Point(it.x, it.y) })

    "mask" -> FillShape.Mask(
        requireNotNull(pngBase64) { "Mask fill shape is missing PNG data" }
    )

    else -> throw IllegalArgumentException("Unknown fill shape: $type")
}

private fun ToneSpec.toDto(): ToneSpecDto = ToneSpecDto(
    kind = kind.name,
    foregroundArgb = foregroundArgb,
    backgroundArgb = backgroundArgb,
    coverage = coverage,
    frequencyLpi = frequencyLpi,
    angleDegrees = angleDegrees,
    dotGain = dotGain,
    softness = softness,
    minDotRatio = minDotRatio,
    maxDotRatio = maxDotRatio,
    channel = channel.name,
    gradient = gradient?.let { ToneGradientDto(it.start, it.end, it.angleDegrees, it.radial) }
)

private fun ToneSpecDto.toDomain(): ToneSpec = ToneSpec(
    kind = enumValue<ToneKind>(kind, "tone kind"),
    foregroundArgb = foregroundArgb,
    backgroundArgb = backgroundArgb,
    coverage = coverage,
    frequencyLpi = frequencyLpi,
    angleDegrees = angleDegrees,
    dotGain = dotGain,
    softness = softness,
    minDotRatio = minDotRatio,
    maxDotRatio = maxDotRatio,
    channel = enumValue<ToneChannel>(channel, "tone channel"),
    gradient = gradient?.let { ToneGradient(it.start, it.end, it.angleDegrees, it.radial) }
)
