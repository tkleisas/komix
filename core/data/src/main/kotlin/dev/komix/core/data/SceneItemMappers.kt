package dev.komix.core.data

import dev.komix.core.model.BrushSpec
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LoomisView
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldKind
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldStyle
import dev.komix.core.model.ScaffoldTransform
import dev.komix.core.model.SceneItem
import dev.komix.core.model.StrokePayload
import java.time.Instant
import java.util.Base64

internal fun SceneItem.toDto(): ItemDto = when (this) {
    is InkStroke -> ItemDto(
        type = "ink",
        id = id.value,
        z = z,
        locked = locked,
        bounds = bounds.toDto(),
        brush = BrushDto(brush.colorArgb, brush.sizePt, brush.epsilonPt, brush.family.name),
        createdAtEpochMs = createdAt.toEpochMilli(),
        inputBase64 = Base64.getEncoder().encodeToString(input.toByteArray())
    )

    is ScaffoldBlock -> ItemDto(
        type = "scaffold",
        id = id.value,
        z = z,
        locked = locked,
        bounds = bounds.toDto(),
        scaffold = scaffoldDto()
    )
}

internal fun ItemDto.toDomain(): SceneItem = when (type) {
    "ink" -> {
        val brushDto = requireNotNull(brush) { "Ink item $id is missing brush data" }
        val encoded = requireNotNull(inputBase64) { "Ink item $id is missing stroke data" }
        InkStroke(
            id = ItemId(id),
            z = z,
            bounds = bounds.toDomain(),
            locked = locked,
            input = StrokePayload.of(Base64.getDecoder().decode(encoded)),
            brush = BrushSpec(
                colorArgb = brushDto.colorArgb,
                sizePt = brushDto.sizePt,
                epsilonPt = brushDto.epsilonPt,
                family = enumValue(brushDto.family, "brush family")
            ),
            createdAt = Instant.ofEpochMilli(
                requireNotNull(createdAtEpochMs) { "Ink item $id is missing a timestamp" }
            )
        )
    }

    "scaffold" -> {
        val dto = requireNotNull(scaffold) { "Scaffold item $id is missing scaffold data" }
        ScaffoldBlock(
            id = ItemId(id),
            z = z,
            bounds = bounds.toDomain(),
            locked = locked,
            spec = dto.toSpec(),
            transform = dto.transform.toDomain(),
            style = dto.style.toDomain()
        )
    }

    else -> throw IllegalArgumentException("Unknown item type: $type")
}

private fun RectPt.toDto(): RectDto = RectDto(x, y, width, height)

private fun RectDto.toDomain(): RectPt = RectPt(x, y, width, height)

private fun ScaffoldBlock.scaffoldDto(): ScaffoldDto = when (val current = spec) {
    is ScaffoldSpec.LoomisHead -> ScaffoldDto(
        kind = current.kind.name,
        view = current.view.name,
        showFeatureLines = current.showFeatureLines,
        transform = transform.toDto(),
        style = style.toDto()
    )

    is ScaffoldSpec.FaceGrid -> ScaffoldDto(
        kind = current.kind.name,
        showEyeColumns = current.showEyeColumns,
        showEarLines = current.showEarLines,
        transform = transform.toDto(),
        style = style.toDto()
    )

    is ScaffoldSpec.BodyProportions -> ScaffoldDto(
        kind = current.kind.name,
        headUnits = current.headUnits,
        transform = transform.toDto(),
        style = style.toDto()
    )
}

private fun ScaffoldDto.toSpec(): ScaffoldSpec = when (enumValue<ScaffoldKind>(kind, "scaffold kind")) {
    ScaffoldKind.LOOMIS_HEAD -> ScaffoldSpec.LoomisHead(
        view = enumValue(view ?: LoomisView.FRONT.name, "loomis view"),
        showFeatureLines = showFeatureLines ?: true
    )

    ScaffoldKind.FACE_GRID -> ScaffoldSpec.FaceGrid(
        showEyeColumns = showEyeColumns ?: true,
        showEarLines = showEarLines ?: true
    )

    ScaffoldKind.BODY_PROPORTIONS -> ScaffoldSpec.BodyProportions(
        headUnits = headUnits ?: ScaffoldSpec.BodyProportions.DEFAULT_HEAD_UNITS
    )
}

private fun ScaffoldTransform.toDto(): ScaffoldTransformDto = ScaffoldTransformDto(
    xPt = xPt,
    yPt = yPt,
    scale = scale,
    rotationDegrees = rotationDegrees,
    flipX = flipX,
    flipY = flipY
)

private fun ScaffoldTransformDto.toDomain(): ScaffoldTransform = ScaffoldTransform(
    xPt = xPt,
    yPt = yPt,
    scale = scale,
    rotationDegrees = rotationDegrees,
    flipX = flipX,
    flipY = flipY
)

private fun ScaffoldStyle.toDto(): ScaffoldStyleDto = ScaffoldStyleDto(
    colorArgb = colorArgb,
    opacity = opacity,
    lineWidthPt = lineWidthPt,
    showLabels = showLabels
)

private fun ScaffoldStyleDto.toDomain(): ScaffoldStyle = ScaffoldStyle(
    colorArgb = colorArgb,
    opacity = opacity,
    lineWidthPt = lineWidthPt,
    showLabels = showLabels
)
