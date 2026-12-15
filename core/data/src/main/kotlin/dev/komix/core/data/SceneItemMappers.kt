@file:Suppress("TooManyFunctions", "CyclomaticComplexMethod")

package dev.komix.core.data

import dev.komix.core.model.BrushSpec
import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.ColorFill
import dev.komix.core.model.FootView
import dev.komix.core.model.HandView
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LimbSide
import dev.komix.core.model.LoomisView
import dev.komix.core.model.MannequinBodyType
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose
import dev.komix.core.model.PlanarHeadView
import dev.komix.core.model.RectPt
import dev.komix.core.model.ReferenceImageBlock
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldKind
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldStyle
import dev.komix.core.model.ScaffoldTransform
import dev.komix.core.model.SceneItem
import dev.komix.core.model.StrokePayload
import dev.komix.core.model.ToneFill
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

    is ColorFill -> colorFillDto()

    is ToneFill -> toneFillDto()

    is BubbleBlock -> bubbleDto()

    is ReferenceImageBlock -> ItemDto(
        type = "referenceImage",
        id = id.value,
        z = z,
        locked = locked,
        bounds = bounds.toDto(),
        referenceImage = ReferenceImageDto(
            encodedImage = encodedImage,
            mimeType = mimeType,
            opacity = opacity,
            rotationDegrees = rotationDegrees,
            flipX = flipX,
            flipY = flipY
        )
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

    "colorFill" -> colorFillItem()

    "toneFill" -> toneFillItem()

    "bubble" -> bubbleItem()

    "referenceImage" -> referenceImageItem()

    else -> throw IllegalArgumentException("Unknown item type: $type")
}

private fun ItemDto.referenceImageItem(): ReferenceImageBlock {
    val dto = requireNotNull(referenceImage) { "Reference image item $id is missing image data" }
    return ReferenceImageBlock(
        id = ItemId(id),
        z = z,
        bounds = bounds.toDomain(),
        locked = locked,
        encodedImage = dto.encodedImage,
        mimeType = dto.mimeType,
        opacity = dto.opacity,
        rotationDegrees = dto.rotationDegrees,
        flipX = dto.flipX,
        flipY = dto.flipY
    )
}

internal fun RectPt.toDto(): RectDto = RectDto(x, y, width, height)

internal fun RectDto.toDomain(): RectPt = RectPt(x, y, width, height)

@Suppress("LongMethod") // One branch per persisted scaffold variant.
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

    is ScaffoldSpec.Hand -> ScaffoldDto(
        kind = current.kind.name,
        handView = current.view.name,
        showFingers = current.showFingers,
        transform = transform.toDto(),
        style = style.toDto()
    )

    is ScaffoldSpec.Foot -> ScaffoldDto(
        kind = current.kind.name,
        footView = current.view.name,
        showToes = current.showToes,
        transform = transform.toDto(),
        style = style.toDto()
    )

    is ScaffoldSpec.LoomisHead3D -> ScaffoldDto(
        kind = current.kind.name,
        yawDegrees = current.yawDegrees,
        pitchDegrees = current.pitchDegrees,
        showFacets = current.showFacets,
        transform = transform.toDto(),
        style = style.toDto()
    )

    is ScaffoldSpec.Hand3D -> ScaffoldDto(
        kind = current.kind.name,
        yawDegrees = current.yawDegrees,
        pitchDegrees = current.pitchDegrees,
        showFacets = current.showFacets,
        side = current.side.name,
        transform = transform.toDto(),
        style = style.toDto()
    )

    is ScaffoldSpec.Foot3D -> ScaffoldDto(
        kind = current.kind.name,
        yawDegrees = current.yawDegrees,
        pitchDegrees = current.pitchDegrees,
        showFacets = current.showFacets,
        side = current.side.name,
        transform = transform.toDto(),
        style = style.toDto()
    )

    is ScaffoldSpec.PlanarHead3D -> ScaffoldDto(
        kind = current.kind.name,
        yawDegrees = current.yawDegrees,
        pitchDegrees = current.pitchDegrees,
        showFacets = current.showFacets,
        transform = transform.toDto(),
        style = style.toDto()
    )

    is ScaffoldSpec.Mannequin3D -> ScaffoldDto(
        kind = current.kind.name,
        mannequinPose = current.pose.name,
        bodyType = current.bodyType.name,
        yawDegrees = current.yawDegrees,
        pitchDegrees = current.pitchDegrees,
        rollDegrees = current.rollDegrees,
        heightHeadUnits = current.heightHeadUnits,
        showCrossContours = current.showCrossContours,
        showGroundGrid = current.showGroundGrid,
        jointAdjustments = current.jointAdjustments.map { (joint, degrees) ->
            JointAdjustmentDto(joint.name, degrees)
        },
        showAnatomy = current.showAnatomy,
        showPerspectiveGrid = current.showPerspectiveGrid,
        transform = transform.toDto(),
        style = style.toDto()
    )

    is ScaffoldSpec.PlanarHead -> ScaffoldDto(
        kind = current.kind.name,
        planarView = current.view.name,
        showPlanes = current.showPlanes,
        transform = transform.toDto(),
        style = style.toDto()
    )
}

private fun ScaffoldDto.toSpec(): ScaffoldSpec = when (enumValue<ScaffoldKind>(kind, "scaffold kind")) {
    ScaffoldKind.LOOMIS_HEAD -> loomisSpec()
    ScaffoldKind.FACE_GRID -> faceGridSpec()
    ScaffoldKind.BODY_PROPORTIONS -> bodyProportionsSpec()
    ScaffoldKind.HAND -> handSpec()
    ScaffoldKind.FOOT -> footSpec()
    ScaffoldKind.LOOMIS_HEAD_3D -> loomis3DSpec()
    ScaffoldKind.HAND_3D -> hand3DSpec()
    ScaffoldKind.FOOT_3D -> foot3DSpec()
    ScaffoldKind.PLANAR_HEAD_3D -> planarHead3DSpec()
    ScaffoldKind.MANNEQUIN_3D -> mannequinSpec()
    ScaffoldKind.PLANAR_HEAD -> planarHeadSpec()
}

private fun ScaffoldDto.loomisSpec(): ScaffoldSpec.LoomisHead = ScaffoldSpec.LoomisHead(
    view = enumValue(view ?: LoomisView.FRONT.name, "loomis view"),
    showFeatureLines = showFeatureLines ?: true
)

private fun ScaffoldDto.faceGridSpec(): ScaffoldSpec.FaceGrid = ScaffoldSpec.FaceGrid(
    showEyeColumns = showEyeColumns ?: true,
    showEarLines = showEarLines ?: true
)

private fun ScaffoldDto.bodyProportionsSpec(): ScaffoldSpec.BodyProportions = ScaffoldSpec.BodyProportions(
    headUnits = headUnits ?: ScaffoldSpec.BodyProportions.DEFAULT_HEAD_UNITS
)

private fun ScaffoldDto.handSpec(): ScaffoldSpec.Hand = ScaffoldSpec.Hand(
    view = enumValue(handView ?: HandView.PALM.name, "hand view"),
    showFingers = showFingers ?: true
)

private fun ScaffoldDto.footSpec(): ScaffoldSpec.Foot = ScaffoldSpec.Foot(
    view = enumValue(footView ?: FootView.FRONT.name, "foot view"),
    showToes = showToes ?: true
)

private fun ScaffoldDto.loomis3DSpec(): ScaffoldSpec.LoomisHead3D = ScaffoldSpec.LoomisHead3D(
    yawDegrees = yawDegrees ?: 0f,
    pitchDegrees = pitchDegrees ?: 0f,
    showFacets = showFacets ?: true
)

private fun ScaffoldDto.hand3DSpec(): ScaffoldSpec.Hand3D = ScaffoldSpec.Hand3D(
    yawDegrees = yawDegrees ?: 0f,
    pitchDegrees = pitchDegrees ?: 0f,
    showFacets = showFacets ?: true,
    side = enumValue(side ?: LimbSide.RIGHT.name, "limb side")
)

private fun ScaffoldDto.foot3DSpec(): ScaffoldSpec.Foot3D = ScaffoldSpec.Foot3D(
    yawDegrees = yawDegrees ?: 0f,
    pitchDegrees = pitchDegrees ?: 0f,
    showFacets = showFacets ?: true,
    side = enumValue(side ?: LimbSide.LEFT.name, "limb side")
)

private fun ScaffoldDto.planarHead3DSpec(): ScaffoldSpec.PlanarHead3D = ScaffoldSpec.PlanarHead3D(
    yawDegrees = yawDegrees ?: 0f,
    pitchDegrees = pitchDegrees ?: 0f,
    showFacets = showFacets ?: true
)

private fun ScaffoldDto.planarHeadSpec(): ScaffoldSpec.PlanarHead = ScaffoldSpec.PlanarHead(
    view = enumValue(planarView ?: PlanarHeadView.FRONT.name, "planar head view"),
    showPlanes = showPlanes ?: true
)

@Suppress("CyclomaticComplexMethod")
private fun ScaffoldDto.mannequinSpec(): ScaffoldSpec.Mannequin3D = ScaffoldSpec.Mannequin3D(
    pose = enumValue(mannequinPose ?: MannequinPose.STANDING.name, "mannequin pose"),
    bodyType = enumValue(bodyType ?: MannequinBodyType.NEUTRAL.name, "body type"),
    yawDegrees = yawDegrees ?: 0f,
    pitchDegrees = pitchDegrees ?: 0f,
    rollDegrees = rollDegrees ?: 0f,
    heightHeadUnits = heightHeadUnits ?: ScaffoldSpec.Mannequin3D.DEFAULT_HEIGHT_HEAD_UNITS,
    showCrossContours = showCrossContours ?: true,
    showGroundGrid = showGroundGrid ?: true,
    jointAdjustments = jointAdjustments.associate {
        enumValue<MannequinJoint>(it.joint, "mannequin joint") to it.degrees
    },
    showAnatomy = showAnatomy ?: false,
    showPerspectiveGrid = showPerspectiveGrid ?: false
)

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
