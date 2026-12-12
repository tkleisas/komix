package dev.komix.core.data

import dev.komix.core.model.ComicProject
import dev.komix.core.model.PageSpec
import dev.komix.core.model.ProjectId
import dev.komix.core.model.ProjectSettings

internal fun ComicProject.toDto(): ProjectDto = ProjectDto(
    id = id.value,
    title = title,
    settings = settings.toDto(),
    pages = pages.map { it.toDto() }
)

internal fun ProjectDto.toDomain(): ComicProject = ComicProject(
    id = ProjectId(id),
    title = title,
    pages = pages.map { it.toDomain() },
    settings = settings.toDomain()
)

private fun ProjectSettings.toDto(): ProjectSettingsDto = ProjectSettingsDto(
    defaultPageWidthPt = defaultPageSpec.widthPt,
    defaultPageHeightPt = defaultPageSpec.heightPt,
    paletteArgb = paletteArgb,
    fontIds = fontIds,
    customPoseIds = customPoseIds
)

private fun ProjectSettingsDto.toDomain(): ProjectSettings = ProjectSettings(
    defaultPageSpec = PageSpec(defaultPageWidthPt, defaultPageHeightPt),
    paletteArgb = paletteArgb,
    fontIds = fontIds,
    customPoseIds = customPoseIds
)
