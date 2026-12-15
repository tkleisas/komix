@file:Suppress("MagicNumber") // Camera, lighting, and model constants.

package dev.komix.scaffold

import dev.komix.core.model.LimbSide
import dev.komix.core.model.ScaffoldSpec
import kotlin.math.max

/** Builds faceted 3D construction models from MakeHuman-derived meshes. */
internal object Mesh3DScaffold {
    private const val HEAD_DISTANCE = 6.5f
    private const val HAND_DISTANCE = 7.5f
    private const val FOOT_DISTANCE = 7.0f
    private const val PLANAR_HEAD_DISTANCE = 6.5f
    private const val FACE_MIN_SHADE = 0.35f
    private const val FEATURE_DEPTH_BIAS = 0.12f
    private val LIGHT = Vec3(-0.4f, 0.8f, -0.5f).normalized()
    private val leftHand by lazy { GeneratedScaffoldModels.hand().mirroredX() }
    private val rightFoot by lazy { GeneratedScaffoldModels.foot().mirroredX() }

    fun build(spec: ScaffoldSpec.LoomisHead3D): ScaffoldDisplayList = build(
        GeneratedScaffoldModels.head(),
        spec.yawDegrees,
        spec.pitchDegrees,
        HEAD_DISTANCE,
        features = GeneratedScaffoldModels.headFeatures()
    )

    fun build(spec: ScaffoldSpec.Hand3D): ScaffoldDisplayList {
        val mesh = if (spec.side == LimbSide.LEFT) leftHand else GeneratedScaffoldModels.hand()
        return build(mesh, spec.yawDegrees, spec.pitchDegrees, HAND_DISTANCE)
    }

    fun build(spec: ScaffoldSpec.Foot3D): ScaffoldDisplayList {
        val mesh = if (spec.side == LimbSide.RIGHT) rightFoot else GeneratedScaffoldModels.foot()
        return build(mesh, spec.yawDegrees, spec.pitchDegrees, FOOT_DISTANCE)
    }

    fun build(spec: ScaffoldSpec.PlanarHead3D): ScaffoldDisplayList =
        build(GeneratedScaffoldModels.planarHead(), spec.yawDegrees, spec.pitchDegrees, PLANAR_HEAD_DISTANCE)

    private fun build(
        mesh: Mesh3DData,
        yawDegrees: Float,
        pitchDegrees: Float,
        distance: Float,
        features: List<GeneratedFeatureLine> = emptyList()
    ): ScaffoldDisplayList {
        val camera = Camera(
            yawDegrees = yawDegrees,
            pitchDegrees = pitchDegrees,
            target = Vec3(0f, 4.2f, 0f),
            distance = distance
        )
        val projected = mesh.vertices.map(camera::project)
        val entries = mutableListOf<Entry>()
        mesh.faces.forEach { indices ->
            val points = indices.map { projected[it] ?: return@forEach }
            val world = indices.map { mesh.vertices[it] }
            val normal = (world[1] - world[0]).cross(world[2] - world[0]).normalized()
            val center = world.reduce { sum, point -> sum + point } * (1f / world.size)
            if (!camera.isFacing(center, normal)) return@forEach
            val shade = FACE_MIN_SHADE + (1f - FACE_MIN_SHADE) * max(0f, normal.dot(LIGHT))
            entries += Entry(
                primitive = GuidePrimitive.Face(points.map { it.point }, shade),
                depth = points.map { it.depth }.average().toFloat()
            )
        }
        features.forEach { feature ->
            val points = feature.points.map(camera::project)
            if (points.any { it == null }) return@forEach
            val depth = points.mapNotNull { it?.depth }.average().toFloat() - FEATURE_DEPTH_BIAS
            entries += Entry(
                primitive = GuidePrimitive.Polyline(
                    points = points.mapNotNull { it?.point },
                    closed = feature.closed,
                    role = feature.role
                ),
                depth = depth
            )
        }
        require(entries.isNotEmpty()) { "A 3D model must produce at least one visible face" }
        return ScaffoldDisplayList(
            entries.sortedByDescending { it.depth }.map { it.primitive }
        )
    }

    private fun Mesh3DData.mirroredX(): Mesh3DData = Mesh3DData(
        vertices = vertices.map { Vec3(-it.x, it.y, it.z) },
        faces = faces.map { face -> face.reversed() }
    )

    private data class Entry(val primitive: GuidePrimitive, val depth: Float)
}
