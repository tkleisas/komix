package dev.komix.core.data

import dev.komix.core.model.ComicPage
import dev.komix.core.model.LayerId
import dev.komix.core.model.PageBackground
import dev.komix.core.model.PageId
import dev.komix.core.model.PageSpec
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelBorder
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.PaperTexture
import dev.komix.core.model.ProjectId
import dev.komix.core.model.RectPt
import dev.komix.core.model.SceneBackground
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.SceneView

internal fun ComicPage.toDto(): PageDto = PageDto(
    id = id.value,
    projectId = projectId.value,
    position = position,
    widthPt = spec.widthPt,
    heightPt = spec.heightPt,
    background = background.toDto(),
    notes = notes,
    panels = panels.map { it.toDto() },
    pageLayers = pageLayers.map { it.toDto() }
)

internal fun PageDto.toDomain(): ComicPage = ComicPage(
    id = PageId(id),
    projectId = ProjectId(projectId),
    position = position,
    spec = PageSpec(widthPt, heightPt),
    background = background.toDomain(),
    notes = notes,
    panels = panels.map { it.toDomain() },
    pageLayers = pageLayers.map { it.toDomain() }
)

private fun PageBackground.toDto(): PageBackgroundDto = when (this) {
    is PageBackground.Paper -> PageBackgroundDto(
        type = "PAPER",
        colorArgb = colorArgb,
        texture = texture.name,
        grainStrength = grainStrength
    )

    PageBackground.Transparent -> PageBackgroundDto("TRANSPARENT")
}

private fun PageBackgroundDto.toDomain(): PageBackground = when (type) {
    "PAPER" -> PageBackground.Paper(
        colorArgb = colorArgb ?: 0xFFFFFFFF.toInt(),
        texture = enumValue<PaperTexture>(texture, "paper texture"),
        grainStrength = grainStrength
    )

    "TRANSPARENT" -> PageBackground.Transparent

    else -> throw IllegalArgumentException("Unknown page background type: $type")
}

private fun Panel.toDto(): PanelDto = PanelDto(
    id = id.value,
    x = frame.x,
    y = frame.y,
    width = frame.width,
    height = frame.height,
    z = z,
    readingOrder = readingOrder,
    border = border.toDto(),
    scene = scene.toDto(),
    locked = locked
)

private fun PanelDto.toDomain(): Panel = Panel(
    id = PanelId(id),
    frame = RectPt(x, y, width, height),
    z = z,
    readingOrder = readingOrder,
    border = border.toDomain(),
    scene = scene.toDomain(),
    locked = locked
)

private fun PanelBorder.toDto(): BorderDto = BorderDto(
    style = style.name,
    widthPt = widthPt,
    colorArgb = colorArgb,
    insetPt = insetPt
)

private fun BorderDto.toDomain(): PanelBorder = PanelBorder(
    style = enumValue(style, "border style"),
    widthPt = widthPt,
    colorArgb = colorArgb,
    insetPt = insetPt
)

private fun PanelScene.toDto(): SceneDto = SceneDto(
    background = background.toDto(),
    view = SceneViewDto(view.originXpt, view.originYpt, view.scale),
    layers = layers.map { it.toDto() }
)

private fun SceneDto.toDomain(): PanelScene = PanelScene(
    background = background.toDomain(),
    view = SceneView(view.originXpt, view.originYpt, view.scale),
    layers = layers.map { it.toDomain() }
)

private fun SceneBackground.toDto(): SceneBackgroundDto = when (this) {
    SceneBackground.White -> SceneBackgroundDto("WHITE")
    is SceneBackground.Solid -> SceneBackgroundDto("SOLID", colorArgb)
    SceneBackground.Transparent -> SceneBackgroundDto("TRANSPARENT")
}

private fun SceneBackgroundDto.toDomain(): SceneBackground = when (type) {
    "WHITE" -> SceneBackground.White
    "SOLID" -> SceneBackground.Solid(colorArgb ?: throw IllegalArgumentException("Missing solid colour"))
    "TRANSPARENT" -> SceneBackground.Transparent
    else -> throw IllegalArgumentException("Unknown scene background type: $type")
}

private fun SceneLayer.toDto(): LayerDto = LayerDto(
    id = id.value,
    name = name,
    kind = kind.name,
    z = z,
    visible = visible,
    locked = locked,
    opacity = opacity,
    blendMode = blendMode.name,
    exportable = exportable,
    items = items.map { it.toDto() }
)

private fun LayerDto.toDomain(): SceneLayer = SceneLayer(
    id = LayerId(id),
    name = name,
    kind = enumValue(kind, "layer kind"),
    z = z,
    visible = visible,
    locked = locked,
    opacity = opacity,
    blendMode = enumValue(blendMode, "layer blend mode"),
    exportable = exportable,
    items = items.map { it.toDomain() }
)
