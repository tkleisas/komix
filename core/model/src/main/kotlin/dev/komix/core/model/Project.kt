package dev.komix.core.model

/** A reusable mannequin pose stored with the project. */
data class CustomPose(
    val id: String,
    val name: String,
    val pose: MannequinPose = MannequinPose.STANDING,
    val bodyType: MannequinBodyType = MannequinBodyType.NEUTRAL,
    val heightHeadUnits: Float = ScaffoldSpec.Mannequin3D.DEFAULT_HEIGHT_HEAD_UNITS,
    val jointAdjustments: Map<MannequinJoint, Float> = emptyMap()
) {
    init {
        require(id.isNotBlank()) { "Custom pose id must not be blank" }
        require(name.isNotBlank()) { "Custom pose name must not be blank" }
        val minHeight = ScaffoldSpec.Mannequin3D.MIN_HEIGHT_HEAD_UNITS
        val maxHeight = ScaffoldSpec.Mannequin3D.MAX_HEIGHT_HEAD_UNITS
        require(heightHeadUnits in minHeight..maxHeight) {
            "Custom pose height is out of range"
        }
        val maxAdjustment = ScaffoldSpec.Mannequin3D.MAX_JOINT_ADJUSTMENT
        require(
            jointAdjustments.values.all {
                it.isFinite() && it in -maxAdjustment..maxAdjustment
            }
        ) { "Custom pose joint adjustments are out of range" }
    }
}

/**
 * Project-scoped data that must travel with the comic. App preferences such as
 * the last tool or UI chrome live outside this object.
 */
data class ProjectSettings(
    val defaultPageSpec: PageSpec = PageSpec.A4Portrait,
    val paletteArgb: List<Int> = emptyList(),
    val fontIds: List<String> = emptyList(),
    val customPoseIds: List<String> = emptyList(),
    val customPoses: List<CustomPose> = emptyList(),
    val cameraTour: CameraTour? = null
)

data class ComicProject(
    val id: ProjectId,
    val title: String,
    val pages: List<ComicPage>,
    val settings: ProjectSettings = ProjectSettings()
) {
    init {
        require(title.isNotBlank()) { "Project title must not be blank" }
        require(pages.map { it.id }.toSet().size == pages.size) {
            "Page ids must be unique within a project"
        }
        require(pages.map { it.position }.toSet().size == pages.size) {
            "Page positions must be unique within a project"
        }
    }

    fun page(pageId: PageId): ComicPage? = pages.firstOrNull { it.id == pageId }

    fun mapPage(pageId: PageId, transform: (ComicPage) -> ComicPage): ComicProject {
        val index = pages.indexOfFirst { it.id == pageId }
        require(index >= 0) { "Unknown page $pageId in project $id" }
        val updated = pages.toMutableList()
        updated[index] = transform(updated[index])
        return copy(pages = updated)
    }
}
