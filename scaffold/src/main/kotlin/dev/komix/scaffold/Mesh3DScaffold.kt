@file:Suppress("MagicNumber") // Camera, lighting, and model constants.

package dev.komix.scaffold

import dev.komix.core.model.Point
import dev.komix.core.model.ScaffoldSpec
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Builds faceted 3D construction models from Blender-generated meshes. */
internal object Mesh3DScaffold {
    private const val HEAD_DISTANCE = 6.5f
    private const val HAND_DISTANCE = 7.5f
    private const val FOOT_DISTANCE = 7.0f
    private const val PLANAR_HEAD_DISTANCE = 6.5f
    private const val RING_SEGMENTS = 14
    private const val FACE_MIN_SHADE = 0.35f
    private const val FEATURE_DEPTH_BIAS = 0.12f
    private val LIGHT = Vec3(-0.4f, 0.8f, -0.5f).normalized()

    fun build(spec: ScaffoldSpec.LoomisHead3D): ScaffoldDisplayList = build(
        GeneratedScaffoldModels.head(),
        spec.yawDegrees,
        spec.pitchDegrees,
        HEAD_DISTANCE,
        features = headFeatures()
    )

    fun build(spec: ScaffoldSpec.Hand3D): ScaffoldDisplayList =
        build(GeneratedScaffoldModels.hand(), spec.yawDegrees, spec.pitchDegrees, HAND_DISTANCE)

    fun build(spec: ScaffoldSpec.Foot3D): ScaffoldDisplayList =
        build(GeneratedScaffoldModels.foot(), spec.yawDegrees, spec.pitchDegrees, FOOT_DISTANCE)

    fun build(spec: ScaffoldSpec.PlanarHead3D): ScaffoldDisplayList =
        build(GeneratedScaffoldModels.planarHead(), spec.yawDegrees, spec.pitchDegrees, PLANAR_HEAD_DISTANCE)

    private fun build(
        mesh: Mesh3DData,
        yawDegrees: Float,
        pitchDegrees: Float,
        distance: Float,
        features: List<FeatureLine> = emptyList()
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

    @Suppress("LongMethod") // One cohesive list of Loomis facial and construction curves.
    private fun headFeatures(): List<FeatureLine> = buildList {
        val landmark = GuideRole.LANDMARK
        val outline = GuideRole.SILHOUETTE
        add(
            FeatureLine(
                listOf(
                    Vec3(0f, 5.05f, 0.12f),
                    Vec3(0f, 4.75f, 0.54f),
                    Vec3(0f, 4.45f, 0.72f),
                    Vec3(0f, 4.15f, 0.77f),
                    Vec3(0f, 3.85f, 0.72f),
                    Vec3(0f, 3.55f, 0.56f),
                    Vec3(0f, 3.28f, 0.30f)
                ),
                role = landmark
            )
        )
        add(
            FeatureLine(
                listOf(
                    Vec3(-0.62f, 4.22f, 0.35f),
                    Vec3(-0.45f, 4.22f, 0.60f),
                    Vec3(-0.25f, 4.22f, 0.71f),
                    Vec3(0f, 4.22f, 0.75f),
                    Vec3(0.25f, 4.22f, 0.71f),
                    Vec3(0.45f, 4.22f, 0.60f),
                    Vec3(0.62f, 4.22f, 0.35f)
                ),
                role = landmark
            )
        )
        add(
            FeatureLine(
                listOf(
                    Vec3(-0.58f, 4.42f, 0.35f),
                    Vec3(-0.40f, 4.42f, 0.58f),
                    Vec3(-0.20f, 4.42f, 0.68f),
                    Vec3(0f, 4.42f, 0.72f),
                    Vec3(0.20f, 4.42f, 0.68f),
                    Vec3(0.40f, 4.42f, 0.58f),
                    Vec3(0.58f, 4.42f, 0.35f)
                ),
                role = landmark
            )
        )
        add(
            FeatureLine(
                listOf(
                    Vec3(-0.45f, 3.96f, 0.54f),
                    Vec3(-0.24f, 3.96f, 0.67f),
                    Vec3(0f, 3.96f, 0.72f),
                    Vec3(0.24f, 3.96f, 0.67f),
                    Vec3(0.45f, 3.96f, 0.54f)
                ),
                role = landmark
            )
        )
        add(
            FeatureLine(
                listOf(
                    Vec3(-0.32f, 3.58f, 0.54f),
                    Vec3(-0.16f, 3.58f, 0.62f),
                    Vec3(0f, 3.58f, 0.65f),
                    Vec3(0.16f, 3.58f, 0.62f),
                    Vec3(0.32f, 3.58f, 0.54f)
                ),
                role = landmark
            )
        )
        add(
            FeatureLine(
                points = listOf(
                    Vec3(-0.48f, 4.22f, 0.58f),
                    Vec3(-0.39f, 4.28f, 0.66f),
                    Vec3(-0.27f, 4.28f, 0.70f),
                    Vec3(-0.17f, 4.22f, 0.70f),
                    Vec3(-0.27f, 4.15f, 0.69f),
                    Vec3(-0.39f, 4.15f, 0.65f)
                ),
                closed = true,
                role = outline
            )
        )
        add(
            FeatureLine(
                points = listOf(
                    Vec3(0.48f, 4.22f, 0.58f),
                    Vec3(0.39f, 4.28f, 0.66f),
                    Vec3(0.27f, 4.28f, 0.70f),
                    Vec3(0.17f, 4.22f, 0.70f),
                    Vec3(0.27f, 4.15f, 0.69f),
                    Vec3(0.39f, 4.15f, 0.65f)
                ),
                closed = true,
                role = outline
            )
        )
        add(FeatureLine(ringXY(-0.30f, 4.22f, 0.712f, 0.055f, 0.055f), closed = true, role = outline))
        add(FeatureLine(ringXY(0.30f, 4.22f, 0.712f, 0.055f, 0.055f), closed = true, role = outline))
        add(
            FeatureLine(
                listOf(
                    Vec3(-0.06f, 4.38f, 0.72f),
                    Vec3(-0.08f, 4.20f, 0.80f),
                    Vec3(-0.10f, 4.05f, 0.86f),
                    Vec3(-0.16f, 3.98f, 0.84f),
                    Vec3(-0.10f, 3.94f, 0.82f)
                ),
                role = outline
            )
        )
        add(
            FeatureLine(
                listOf(
                    Vec3(0.06f, 4.38f, 0.72f),
                    Vec3(0.08f, 4.20f, 0.80f),
                    Vec3(0.10f, 4.05f, 0.86f),
                    Vec3(0.16f, 3.98f, 0.84f),
                    Vec3(0.10f, 3.94f, 0.82f)
                ),
                role = outline
            )
        )
        add(
            FeatureLine(
                listOf(
                    Vec3(-0.10f, 3.94f, 0.82f),
                    Vec3(0f, 3.92f, 0.86f),
                    Vec3(0.10f, 3.94f, 0.82f)
                ),
                role = outline
            )
        )
        add(FeatureLine(ringXY(0f, 4.02f, 0.885f, 0.05f, 0.04f), closed = true, role = outline))
        add(FeatureLine(ringYZ(-0.82f, 4.16f, 0f, 0.16f, 0.23f), closed = true, role = outline))
        add(FeatureLine(ringYZ(0.82f, 4.16f, 0f, 0.16f, 0.23f), closed = true, role = outline))
        add(FeatureLine(ringYZ(-0.84f, 4.14f, 0.01f, 0.08f, 0.13f), closed = true, role = landmark))
        add(FeatureLine(ringYZ(0.84f, 4.14f, 0.01f, 0.08f, 0.13f), closed = true, role = landmark))
        add(
            FeatureLine(
                listOf(
                    Vec3(-0.78f, 4.02f, 0f),
                    Vec3(-0.58f, 3.68f, 0.32f),
                    Vec3(-0.30f, 3.40f, 0.48f),
                    Vec3(0f, 3.24f, 0.52f)
                ),
                role = landmark
            )
        )
        add(
            FeatureLine(
                listOf(
                    Vec3(0.78f, 4.02f, 0f),
                    Vec3(0.58f, 3.68f, 0.32f),
                    Vec3(0.30f, 3.40f, 0.48f),
                    Vec3(0f, 3.24f, 0.52f)
                ),
                role = landmark
            )
        )
    }

    private fun ringXY(cx: Float, cy: Float, z: Float, rx: Float, ry: Float): List<Vec3> =
        (0 until RING_SEGMENTS).map { index ->
            val angle = Math.toRadians(index * 360.0 / RING_SEGMENTS)
            Vec3(cx + rx * cos(angle).toFloat(), cy + ry * sin(angle).toFloat(), z)
        }

    private fun ringYZ(x: Float, cy: Float, cz: Float, ry: Float, rz: Float): List<Vec3> =
        (0 until RING_SEGMENTS).map { index ->
            val angle = Math.toRadians(index * 360.0 / RING_SEGMENTS)
            Vec3(x, cy + ry * sin(angle).toFloat(), cz + rz * cos(angle).toFloat())
        }

    private data class FeatureLine(
        val points: List<Vec3>,
        val closed: Boolean = false,
        val role: GuideRole = GuideRole.CONSTRUCTION
    )

    private data class Entry(val primitive: GuidePrimitive, val depth: Float)
}
