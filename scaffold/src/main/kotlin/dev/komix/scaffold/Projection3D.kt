@file:Suppress("MagicNumber") // Projection and camera constants.

package dev.komix.scaffold

import dev.komix.core.model.Point
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal data class Projected(val point: Point, val depth: Float, val scale: Float)

/** Shared orbit camera for 3D construction models. */
internal class Camera(
    yawDegrees: Float,
    pitchDegrees: Float,
    rollDegrees: Float = 0f,
    target: Vec3 = Vec3(0f, 4f, 0f),
    distance: Float = 17f
) {
    private val forward: Vec3
    private val right: Vec3
    private val up: Vec3
    private val cameraPosition: Vec3
    private val roll: Float = Math.toRadians(rollDegrees.toDouble()).toFloat()
    private val focal: Float

    init {
        val yaw = Math.toRadians(yawDegrees.toDouble()).toFloat()
        val pitch = Math.toRadians(pitchDegrees.toDouble()).toFloat()
        cameraPosition = target + Vec3(
            sin(yaw) * cos(pitch) * distance,
            sin(pitch) * distance,
            cos(yaw) * cos(pitch) * distance
        )
        forward = (target - cameraPosition).normalized()
        right = forward.cross(Vec3(0f, 1f, 0f)).normalized()
        up = right.cross(forward).normalized()
        focal = 1f / kotlin.math.tan(Math.toRadians(35.0 / 2.0).toFloat())
    }

    fun isFacing(center: Vec3, normal: Vec3): Boolean = normal.dot(cameraPosition - center) > 0f

    fun project(world: Vec3): Projected? {
        val relative = world - cameraPosition
        val z = relative.dot(forward)
        if (z <= 0.1f) return null
        var x = relative.dot(right) / z * focal
        var y = -relative.dot(up) / z * focal
        if (roll != 0f) {
            val c = cos(roll)
            val s = sin(roll)
            val rx = x * c - y * s
            val ry = x * s + y * c
            x = rx
            y = ry
        }
        return Projected(
            point = Point(100f + x * 100f, 180f + y * 100f),
            depth = z,
            scale = 100f / z * focal
        )
    }
}

internal data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(value: Float) = Vec3(x * value, y * value, z * value)

    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

    fun cross(other: Vec3): Vec3 = Vec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val length = length().coerceAtLeast(0.0001f)
        return Vec3(x / length, y / length, z / length)
    }

    fun rotateX(degrees: Float): Vec3 {
        val radians = Math.toRadians(degrees.toDouble()).toFloat()
        val c = cos(radians)
        val s = sin(radians)
        return Vec3(x, y * c - z * s, y * s + z * c)
    }

    fun rotateY(degrees: Float): Vec3 {
        val radians = Math.toRadians(degrees.toDouble()).toFloat()
        val c = cos(radians)
        val s = sin(radians)
        return Vec3(x * c + z * s, y, -x * s + z * c)
    }

    fun rotateZ(degrees: Float): Vec3 {
        val radians = Math.toRadians(degrees.toDouble()).toFloat()
        val c = cos(radians)
        val s = sin(radians)
        return Vec3(x * c - y * s, x * s + y * c, z)
    }
}
