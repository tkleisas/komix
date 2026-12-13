package dev.komix.core.data

import dev.komix.core.model.BubbleBlock
import dev.komix.core.model.BubbleKind
import dev.komix.core.model.BubbleStyle
import dev.komix.core.model.BubbleTail
import dev.komix.core.model.BubbleTailStyle
import dev.komix.core.model.ItemId
import dev.komix.core.model.Point

internal fun BubbleBlock.bubbleDto(): ItemDto = ItemDto(
    type = "bubble",
    id = id.value,
    z = z,
    locked = locked,
    bounds = bounds.toDto(),
    bubble = BubbleDto(
        kind = kind.name,
        text = text,
        textSizePt = textSizePt,
        style = style.toDto(),
        tail = tail?.let {
            BubbleTailDto(it.anchor.x, it.anchor.y, it.baseWidthPt, it.curve, it.style.name)
        }
    )
)

internal fun ItemDto.bubbleItem(): BubbleBlock {
    val dto = requireNotNull(bubble) { "Bubble $id is missing bubble data" }
    return BubbleBlock(
        id = ItemId(id),
        z = z,
        bounds = bounds.toDomain(),
        locked = locked,
        kind = enumValue<BubbleKind>(dto.kind, "bubble kind"),
        text = dto.text,
        textSizePt = dto.textSizePt,
        style = dto.style.toDomain(),
        tail = dto.tail?.let {
            BubbleTail(
                anchor = Point(it.anchorX, it.anchorY),
                baseWidthPt = it.baseWidthPt,
                curve = it.curve,
                style = enumValue<BubbleTailStyle>(it.style, "bubble tail style")
            )
        }
    )
}

private fun BubbleStyle.toDto(): BubbleStyleDto = BubbleStyleDto(
    fillArgb = fillArgb,
    outlineArgb = outlineArgb,
    outlineWidthPt = outlineWidthPt,
    textColorArgb = textColorArgb,
    dashedOutline = dashedOutline
)

private fun BubbleStyleDto.toDomain(): BubbleStyle = BubbleStyle(
    fillArgb = fillArgb,
    outlineArgb = outlineArgb,
    outlineWidthPt = outlineWidthPt,
    textColorArgb = textColorArgb,
    dashedOutline = dashedOutline
)
