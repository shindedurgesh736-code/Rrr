package com.example.engine.math

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun set(nx: Float, ny: Float, nz: Float): Vec3 {
        x = nx
        y = ny
        z = nz
        return this
    }

    fun set(other: Vec3): Vec3 {
        x = other.x
        y = other.y
        z = other.z
        return this
    }

    fun add(v: Vec3): Vec3 = Vec3(x + v.x, y + v.y, z + v.z)
    fun add(dx: Float, dy: Float, dz: Float): Vec3 = Vec3(x + dx, y + dy, z + dz)

    fun sub(v: Vec3): Vec3 = Vec3(x - v.x, y - v.y, z - v.z)
    fun sub(dx: Float, dy: Float, dz: Float): Vec3 = Vec3(x - dx, y - dy, z - dz)

    fun mul(scalar: Float): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)

    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthSq(): Float = x * x + y * y + z * z

    fun distanceTo(other: Vec3): Float = sub(other).length()
    fun distanceSqTo(other: Vec3): Float = sub(other).lengthSq()
    fun distance2D(other: Vec3): Float {
        val dx = x - other.x
        val dz = z - other.z
        return sqrt(dx * dx + dz * dz)
    }

    fun normalize(): Vec3 {
        val len = length()
        return if (len > 0.00001f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 0f)
    }

    fun dot(v: Vec3): Float = x * v.x + y * v.y + z * v.z

    fun cross(v: Vec3): Vec3 = Vec3(
        y * v.z - z * v.y,
        z * v.x - x * v.z,
        x * v.y - y * v.x
    )

    fun lerp(target: Vec3, t: Float): Vec3 {
        val clampedT = t.coerceIn(0f, 1f)
        return Vec3(
            x + (target.x - x) * clampedT,
            y + (target.y - y) * clampedT,
            z + (target.z - z) * clampedT
        )
    }

    companion object {
        val ZERO get() = Vec3(0f, 0f, 0f)
        val UP get() = Vec3(0f, 1f, 0f)
        val FORWARD get() = Vec3(0f, 0f, 1f)
        val RIGHT get() = Vec3(1f, 0f, 0f)
    }
}

data class Ray(val origin: Vec3, val direction: Vec3) {
    fun getPoint(distance: Float): Vec3 = origin.add(direction.mul(distance))
}

data class AABB(val min: Vec3, val max: Vec3) {
    fun intersects(other: AABB): Boolean {
        return (min.x <= other.max.x && max.x >= other.min.x) &&
               (min.y <= other.max.y && max.y >= other.min.y) &&
               (min.z <= other.max.z && max.z >= other.min.z)
    }

    fun contains(p: Vec3): Boolean {
        return p.x in min.x..max.x &&
               p.y in min.y..max.y &&
               p.z in min.z..max.z
    }

    fun intersectsRay(ray: Ray): Float? {
        var tmin = (min.x - ray.origin.x) / if (ray.direction.x != 0f) ray.direction.x else 0.00001f
        var tmax = (max.x - ray.origin.x) / if (ray.direction.x != 0f) ray.direction.x else 0.00001f
        if (tmin > tmax) { val tmp = tmin; tmin = tmax; tmax = tmp }

        var tymin = (min.y - ray.origin.y) / if (ray.direction.y != 0f) ray.direction.y else 0.00001f
        var tymax = (max.y - ray.origin.y) / if (ray.direction.y != 0f) ray.direction.y else 0.00001f
        if (tymin > tymax) { val tmp = tymin; tymin = tymax; tymax = tmp }

        if (tmin > tymax || tymin > tmax) return null
        if (tymin > tmin) tmin = tymin
        if (tymax < tmax) tmax = tymax

        var tzmin = (min.z - ray.origin.z) / if (ray.direction.z != 0f) ray.direction.z else 0.00001f
        var tzmax = (max.z - ray.origin.z) / if (ray.direction.z != 0f) ray.direction.z else 0.00001f
        if (tzmin > tzmax) { val tmp = tzmin; tzmin = tzmax; tzmax = tmp }

        if (tmin > tzmax || tzmin > tmax) return null
        if (tzmin > tmin) tmin = tzmin
        if (tzmax < tmax) tmax = tzmax

        return if (tmin >= 0f) tmin else if (tmax >= 0f) tmax else null
    }
}
