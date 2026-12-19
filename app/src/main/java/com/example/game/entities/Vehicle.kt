package com.example.game.entities

import com.example.engine.math.Vec3
import com.example.game.world.IslandMap
import kotlin.math.cos
import kotlin.math.sin

enum class VehicleType {
    MILITARY_JEEP,
    SPORTS_CAR,
    MOTORCYCLE
}

class Vehicle(
    val id: Int,
    val type: VehicleType,
    var position: Vec3,
    var rotationY: Float = 0f
) {
    var speed: Float = 0f // In m/s
    var maxSpeed: Float = when (type) {
        VehicleType.MILITARY_JEEP -> 22f // ~80 km/h
        VehicleType.SPORTS_CAR -> 32f // ~115 km/h
        VehicleType.MOTORCYCLE -> 36f // ~130 km/h
    }
    var acceleration: Float = when (type) {
        VehicleType.MILITARY_JEEP -> 12f
        VehicleType.SPORTS_CAR -> 20f
        VehicleType.MOTORCYCLE -> 24f
    }
    var turnSpeed: Float = when (type) {
        VehicleType.MILITARY_JEEP -> 65f
        VehicleType.SPORTS_CAR -> 85f
        VehicleType.MOTORCYCLE -> 110f
    }

    var health: Float = when (type) {
        VehicleType.MILITARY_JEEP -> 500f
        VehicleType.SPORTS_CAR -> 350f
        VehicleType.MOTORCYCLE -> 220f
    }
    val maxHealth: Float = health
    var isDestroyed: Boolean = false
    var isOccupied: Boolean = false
    var steeringInput: Float = 0f // -1 (left) to 1 (right)
    var throttleInput: Float = 0f // -1 (reverse/brake) to 1 (gas)

    val speedKmH: Float get() = kotlin.math.abs(speed) * 3.6f

    fun update(dt: Float, map: IslandMap) {
        if (isDestroyed) return

        // Throttle & Braking
        if (throttleInput > 0f) {
            speed += acceleration * throttleInput * dt
            if (speed > maxSpeed) speed = maxSpeed
        } else if (throttleInput < 0f) {
            if (speed > 0f) {
                // Brake
                speed -= acceleration * 2.2f * dt
                if (speed < 0f) speed = 0f
            } else {
                // Reverse
                speed -= acceleration * 0.6f * dt
                if (speed < -maxSpeed * 0.4f) speed = -maxSpeed * 0.4f
            }
        } else {
            // Friction / Coasting
            val friction = 5.0f * dt
            if (speed > friction) speed -= friction
            else if (speed < -friction) speed += friction
            else speed = 0f
        }

        // Steering (only turns when moving)
        if (kotlin.math.abs(speed) > 0.2f && steeringInput != 0f) {
            val dir = if (speed >= 0f) 1f else -1f
            rotationY += steeringInput * turnSpeed * dir * dt
        }

        // Move position
        val rad = Math.toRadians(rotationY.toDouble()).toFloat()
        val forwardX = sin(rad)
        val forwardZ = cos(rad)

        val newX = position.x + forwardX * speed * dt
        val newZ = position.z + forwardZ * speed * dt

        // Collision with map structures & bounds
        val resolved = map.resolveCollision(Vec3(newX, position.y, newZ), 2.2f)
        val groundY = map.getHeight(resolved.x, resolved.z)

        // Check crash damage on sudden stop
        val actualMoveDist = Vec3(newX, 0f, newZ).distance2D(Vec3(resolved.x, 0f, resolved.z))
        if (actualMoveDist > 0.5f && kotlin.math.abs(speed) > 12f) {
            takeDamage(kotlin.math.abs(speed) * 2f)
            speed = 0f
        }

        position = Vec3(resolved.x, groundY + 0.35f, resolved.z)
    }

    fun takeDamage(dmg: Float) {
        health -= dmg
        if (health <= 0f) {
            health = 0f
            isDestroyed = true
        }
    }
}
