package dev.komix.app.editor

import dev.komix.core.model.CustomPose
import dev.komix.core.model.ProjectSettings
import dev.komix.core.model.ScaffoldSpec

/** Custom pose persistence and ID allocation. */
class CustomPoseController(
    private val project: () -> dev.komix.core.model.ComicProject,
    private val commitSettings: (ProjectSettings) -> Unit
) {
    private var nextCustomPoseId = 0

    fun save(name: String, spec: ScaffoldSpec.Mannequin3D) {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Custom pose name must not be blank" }
        val settings = project().settings
        var id: String
        do {
            id = "custom-pose-${nextCustomPoseId++}"
        } while (settings.customPoses.any { it.id == id })
        val pose = CustomPose(
            id = id,
            name = trimmed,
            pose = spec.pose,
            bodyType = spec.bodyType,
            heightHeadUnits = spec.heightHeadUnits,
            jointAdjustments = spec.jointAdjustments
        )
        commitSettings(settings.copy(customPoses = settings.customPoses + pose))
    }

    fun rename(id: String, name: String) {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Custom pose name must not be blank" }
        val settings = project().settings
        if (settings.customPoses.none { it.id == id }) return
        commitSettings(
            settings.copy(
                customPoses = settings.customPoses.map {
                    if (it.id == id) it.copy(name = trimmed) else it
                }
            )
        )
    }

    fun delete(id: String) {
        val settings = project().settings
        if (settings.customPoses.none { it.id == id }) return
        commitSettings(settings.copy(customPoses = settings.customPoses.filterNot { it.id == id }))
    }
}
