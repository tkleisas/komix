package dev.komix.core.data

import dev.komix.core.model.Book
import dev.komix.core.model.BookId
import dev.komix.core.model.CameraEasing
import dev.komix.core.model.CameraKeyframe
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ComicProject
import dev.komix.core.model.CustomPose
import dev.komix.core.model.MannequinBodyType
import dev.komix.core.model.MannequinJoint
import dev.komix.core.model.MannequinPose
import dev.komix.core.model.PageId
import dev.komix.core.model.PageSpec
import dev.komix.core.model.ProjectId
import dev.komix.core.model.ProjectSettings
import dev.komix.core.model.RectPt
import dev.komix.core.model.Story
import dev.komix.core.model.StoryId

internal fun ComicProject.toDto(): ProjectDto = ProjectDto(
    id = id.value,
    title = title,
    settings = settings.toDto(),
    pages = pages.map { it.toDto() },
    books = books.map { it.toDto() }
)

internal fun ProjectDto.toDomain(): ComicProject = ComicProject(
    id = ProjectId(id),
    title = title,
    pages = pages.map { it.toDomain() },
    settings = settings.toDomain(),
    books = books.map { it.toDomain() }
)

private fun ProjectSettings.toDto(): ProjectSettingsDto = ProjectSettingsDto(
    defaultPageWidthPt = defaultPageSpec.widthPt,
    defaultPageHeightPt = defaultPageSpec.heightPt,
    paletteArgb = paletteArgb,
    fontIds = fontIds,
    customPoseIds = customPoseIds,
    customPoses = customPoses.map { it.toDto() },
    cameraTour = cameraTour?.toDto()
)

private fun ProjectSettingsDto.toDomain(): ProjectSettings = ProjectSettings(
    defaultPageSpec = PageSpec(defaultPageWidthPt, defaultPageHeightPt),
    paletteArgb = paletteArgb,
    fontIds = fontIds,
    customPoseIds = customPoseIds,
    customPoses = customPoses.map { it.toDomain() },
    cameraTour = cameraTour?.toDomain()
)

private fun CameraTour.toDto(): CameraTourDto = CameraTourDto(
    keyframes = keyframes.map { keyframe ->
        CameraKeyframeDto(
            x = keyframe.focus.x,
            y = keyframe.focus.y,
            width = keyframe.focus.width,
            height = keyframe.focus.height,
            travelMs = keyframe.travelMs,
            holdMs = keyframe.holdMs,
            easing = keyframe.easing.name,
            pageIndex = keyframe.pageIndex,
            label = keyframe.label
        )
    },
    fps = fps,
    widthPx = widthPx,
    heightPx = heightPx
)

private fun CameraTourDto.toDomain(): CameraTour = CameraTour(
    keyframes = keyframes.map { keyframe ->
        CameraKeyframe(
            focus = RectPt(keyframe.x, keyframe.y, keyframe.width, keyframe.height),
            travelMs = keyframe.travelMs,
            holdMs = keyframe.holdMs,
            easing = enumValue<CameraEasing>(keyframe.easing, "camera easing"),
            pageIndex = keyframe.pageIndex,
            label = keyframe.label
        )
    },
    fps = fps,
    widthPx = widthPx,
    heightPx = heightPx
)

private fun CustomPose.toDto(): CustomPoseDto = CustomPoseDto(
    id = id,
    name = name,
    pose = pose.name,
    bodyType = bodyType.name,
    heightHeadUnits = heightHeadUnits,
    jointAdjustments = jointAdjustments.map { (joint, degrees) ->
        JointAdjustmentDto(joint.name, degrees)
    }
)

private fun CustomPoseDto.toDomain(): CustomPose = CustomPose(
    id = id,
    name = name,
    pose = enumValue<MannequinPose>(pose, "custom pose preset"),
    bodyType = enumValue<MannequinBodyType>(bodyType, "custom pose body type"),
    heightHeadUnits = heightHeadUnits,
    jointAdjustments = jointAdjustments.associate {
        enumValue<MannequinJoint>(it.joint, "custom pose joint") to it.degrees
    }
)

private fun Book.toDto(): BookDto = BookDto(
    id = id.value,
    title = title,
    coverPageId = coverPageId?.value,
    stories = stories.map { it.toDto() }
)

private fun BookDto.toDomain(): Book = Book(
    id = BookId(id),
    title = title,
    coverPageId = coverPageId?.let(::PageId),
    stories = stories.map { it.toDomain() }
)

private fun Story.toDto(): StoryDto = StoryDto(
    id = id.value,
    title = title,
    pageIds = pageIds.map { it.value }
)

private fun StoryDto.toDomain(): Story = Story(
    id = StoryId(id),
    title = title,
    pageIds = pageIds.map(::PageId)
)
