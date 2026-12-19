package com.example.game.entities

import com.example.engine.math.Vec3
import com.example.game.world.IslandMap
import com.example.game.world.LootItem
import com.example.game.world.LootType
import kotlin.math.cos
import kotlin.math.sin

enum class PlayerStance {
    STANDING,
    CROUCHING,
    PARACHUTING,
    FREE_FALL,
    DRIVING,
    DEAD
}

class Player(
    var position: Vec3 = Vec3(0f, 150f, 0f),
    var yaw: Float = 0f,
    var pitch: Float = 0f
) {
    var health: Float = 100f
    val maxHealth: Float = 100f

    var vestArmor: Float = 0f
    var vestLevel: Int = 0

    var helmetArmor: Float = 0f
    var helmetLevel: Int = 0

    var boost: Float = 0f // 0..100 adrenaline
    var kills: Int = 0

    var stance: PlayerStance = PlayerStance.FREE_FALL
    var isAimingADS: Boolean = false
    var isSprinting: Boolean = false

    // Weapons
    var primary1: Weapon? = null
    var primary2: Weapon? = null
    var pistol: Weapon? = null
    var activeSlot: WeaponSlot = WeaponSlot.PRIMARY_1

    var fragGrenadeCount: Int = 2
    var medkitCount: Int = 1
    var firstAidCount: Int = 2
    var energyDrinkCount: Int = 3

    // Driving vehicle reference
    var currentVehicle: Vehicle? = null

    // Movement physics
    var velocityY: Float = 0f
    var isGrounded: Boolean = false
    var walkAnimTimer: Float = 0f
    val walkSpeed: Float = 5.2f
    val sprintSpeed: Float = 7.8f
    val crouchSpeed: Float = 2.8f
    val jumpForce: Float = 7.2f
    val gravity: Float = -18f

    val isAlive: Boolean get() = health > 0f

    val activeWeapon: Weapon?
        get() = when (activeSlot) {
            WeaponSlot.PRIMARY_1 -> primary1
            WeaponSlot.PRIMARY_2 -> primary2
            WeaponSlot.PISTOL -> pistol
            WeaponSlot.GRENADE -> null
        }

    fun update(
        dt: Float,
        map: IslandMap,
        moveInputX: Float,
        moveInputY: Float
    ) {
        if (!isAlive) {
            stance = PlayerStance.DEAD
            return
        }

        // Boost regeneration & decay
        if (boost > 0f) {
            boost = (boost - dt * 1.5f).coerceAtLeast(0f)
            if (health < maxHealth) {
                health = (health + dt * 2.0f).coerceAtMost(maxHealth)
            }
        }

        // Active weapon update
        primary1?.update(dt)
        primary2?.update(dt)
        pistol?.update(dt)

        when (stance) {
            PlayerStance.FREE_FALL -> {
                // Free falling down from plane
                val fallSpeed = 32f
                position.y -= fallSpeed * dt
                // Glide steering
                val rad = Math.toRadians(yaw.toDouble()).toFloat()
                position.x += (sin(rad) * moveInputY + cos(rad) * moveInputX) * 14f * dt
                position.z += (cos(rad) * moveInputY - sin(rad) * moveInputX) * 14f * dt

                val groundY = map.getHeight(position.x, position.z)
                if (position.y <= groundY + 45f) {
                    // Auto-deploy parachute
                    openParachute()
                }
            }

            PlayerStance.PARACHUTING -> {
                // Gentle parachute descent
                val descentSpeed = 6.5f
                position.y -= descentSpeed * dt
                val rad = Math.toRadians(yaw.toDouble()).toFloat()
                position.x += (sin(rad) * moveInputY + cos(rad) * moveInputX) * 8f * dt
                position.z += (cos(rad) * moveInputY - sin(rad) * moveInputX) * 8f * dt

                val groundY = map.getHeight(position.x, position.z)
                if (position.y <= groundY + 0.2f) {
                    // Touchdown!
                    position.y = groundY
                    stance = PlayerStance.STANDING
                }
            }

            PlayerStance.DRIVING -> {
                val v = currentVehicle
                if (v != null) {
                    position = Vec3(v.position.x, v.position.y + 0.6f, v.position.z)
                    yaw = v.rotationY
                } else {
                    stance = PlayerStance.STANDING
                }
            }

            PlayerStance.STANDING, PlayerStance.CROUCHING -> {
                handleGroundMovement(dt, map, moveInputX, moveInputY)
            }

            PlayerStance.DEAD -> {}
        }
    }

    private fun handleGroundMovement(
        dt: Float,
        map: IslandMap,
        moveInputX: Float,
        moveInputY: Float
    ) {
        val speed = when {
            stance == PlayerStance.CROUCHING -> crouchSpeed
            isSprinting && (moveInputX != 0f || moveInputY != 0f) -> sprintSpeed
            else -> walkSpeed
        }

        val hasInput = (moveInputX != 0f || moveInputY != 0f)
        if (hasInput) {
            walkAnimTimer += dt * (if (isSprinting) 14f else 9f)
        } else {
            walkAnimTimer = 0f
        }

        val rad = Math.toRadians(yaw.toDouble()).toFloat()
        val forwardX = sin(rad)
        val forwardZ = cos(rad)
        val rightX = cos(rad)
        val rightZ = -sin(rad)

        val moveDirX = rightX * moveInputX + forwardX * moveInputY
        val moveDirZ = rightZ * moveInputX + forwardZ * moveInputY

        val newX = position.x + moveDirX * speed * dt
        val newZ = position.z + moveDirZ * speed * dt

        // Collision with buildings/obstacles
        val resolved = map.resolveCollision(Vec3(newX, position.y, newZ), 0.55f)
        position.x = resolved.x
        position.z = resolved.z

        // Gravity & terrain ground clamp
        val groundY = map.getHeight(position.x, position.z)

        velocityY += gravity * dt
        position.y += velocityY * dt

        if (position.y <= groundY) {
            position.y = groundY
            velocityY = 0f
            isGrounded = true
        } else {
            isGrounded = false
        }
    }

    fun jump() {
        if (isGrounded && (stance == PlayerStance.STANDING || stance == PlayerStance.CROUCHING)) {
            velocityY = jumpForce
            isGrounded = false
            stance = PlayerStance.STANDING
        }
    }

    fun toggleCrouch() {
        stance = if (stance == PlayerStance.CROUCHING) PlayerStance.STANDING else PlayerStance.CROUCHING
    }

    fun openParachute() {
        if (stance == PlayerStance.FREE_FALL) {
            stance = PlayerStance.PARACHUTING
        }
    }

    fun enterVehicle(vehicle: Vehicle) {
        if (stance == PlayerStance.STANDING || stance == PlayerStance.CROUCHING) {
            currentVehicle = vehicle
            vehicle.isOccupied = true
            stance = PlayerStance.DRIVING
        }
    }

    fun exitVehicle(map: IslandMap) {
        val v = currentVehicle ?: return
        v.isOccupied = false
        val rad = Math.toRadians((v.rotationY + 90f).toDouble()).toFloat()
        val exitPos = Vec3(v.position.x + sin(rad) * 2.2f, v.position.y, v.position.z + cos(rad) * 2.2f)
        position = map.resolveCollision(exitPos, 0.6f)
        currentVehicle = null
        stance = PlayerStance.STANDING
    }

    fun takeDamage(damage: Float, isHeadshot: Boolean = false) {
        var dmg = damage

        if (isHeadshot) {
            // Apply helmet reduction
            val reduction = when (helmetLevel) {
                1 -> 0.30f
                2 -> 0.40f
                3 -> 0.55f
                else -> 0f
            }
            dmg = (dmg * 2.0f) * (1f - reduction)
            if (helmetArmor > 0f) {
                helmetArmor = (helmetArmor - dmg * 0.5f).coerceAtLeast(0f)
            }
        } else {
            // Apply vest reduction
            val reduction = when (vestLevel) {
                1 -> 0.30f
                2 -> 0.40f
                3 -> 0.55f
                else -> 0f
            }
            dmg *= (1f - reduction)
            if (vestArmor > 0f) {
                vestArmor = (vestArmor - dmg * 0.5f).coerceAtLeast(0f)
            }
        }

        health -= dmg
        if (health <= 0f) {
            health = 0f
            stance = PlayerStance.DEAD
        }
    }

    fun pickUpLoot(loot: LootItem): Boolean {
        when (loot.type) {
            LootType.WEAPON_M4 -> {
                if (primary1 == null) primary1 = Weapon.createM4()
                else if (primary2 == null) primary2 = Weapon.createM4()
                else primary1 = Weapon.createM4()
            }
            LootType.WEAPON_AWM -> {
                if (primary2 == null) primary2 = Weapon.createAWM()
                else primary1 = Weapon.createAWM()
            }
            LootType.WEAPON_SHOTGUN -> {
                if (primary2 == null) primary2 = Weapon.createShotgun()
                else primary1 = Weapon.createShotgun()
            }
            LootType.WEAPON_VECTOR -> {
                if (primary1 == null) primary1 = Weapon.createVector()
                else primary2 = Weapon.createVector()
            }
            LootType.WEAPON_PISTOL -> pistol = Weapon.createPistol()

            LootType.AMMO_556 -> {
                primary1?.let { if (it.id == "m4") it.reserveAmmo += loot.quantity * 30 }
                primary2?.let { if (it.id == "m4") it.reserveAmmo += loot.quantity * 30 }
            }
            LootType.AMMO_762 -> {
                primary1?.let { if (it.id == "awm") it.reserveAmmo += loot.quantity * 10 }
                primary2?.let { if (it.id == "awm") it.reserveAmmo += loot.quantity * 10 }
            }
            LootType.AMMO_9MM -> {
                pistol?.let { it.reserveAmmo += loot.quantity * 30 }
                primary1?.let { if (it.id == "vector") it.reserveAmmo += loot.quantity * 30 }
                primary2?.let { if (it.id == "vector") it.reserveAmmo += loot.quantity * 30 }
            }
            LootType.AMMO_12GAUGE -> {
                primary1?.let { if (it.id == "shotgun") it.reserveAmmo += loot.quantity * 16 }
                primary2?.let { if (it.id == "shotgun") it.reserveAmmo += loot.quantity * 16 }
            }
            LootType.HELMET_LV1 -> { if (helmetLevel < 1) { helmetLevel = 1; helmetArmor = 80f } }
            LootType.HELMET_LV2 -> { if (helmetLevel < 2) { helmetLevel = 2; helmetArmor = 150f } }
            LootType.HELMET_LV3 -> { if (helmetLevel < 3) { helmetLevel = 3; helmetArmor = 230f } }
            LootType.VEST_LV1 -> { if (vestLevel < 1) { vestLevel = 1; vestArmor = 100f } }
            LootType.VEST_LV2 -> { if (vestLevel < 2) { vestLevel = 2; vestArmor = 180f } }
            LootType.VEST_LV3 -> { if (vestLevel < 3) { vestLevel = 3; vestArmor = 250f } }
            LootType.MEDKIT -> medkitCount += loot.quantity
            LootType.FIRST_AID -> firstAidCount += loot.quantity
            LootType.ENERGY_DRINK -> energyDrinkCount += loot.quantity
            LootType.FRAG_GRENADE -> fragGrenadeCount += loot.quantity
        }
        loot.isCollected = true
        return true
    }

    fun useMedkit(): Boolean {
        if (medkitCount > 0 && health < maxHealth) {
            medkitCount--
            health = maxHealth
            return true
        }
        return false
    }

    fun useFirstAid(): Boolean {
        if (firstAidCount > 0 && health < 75f) {
            firstAidCount--
            health = 75f
            return true
        }
        return false
    }

    fun useEnergyDrink(): Boolean {
        if (energyDrinkCount > 0 && boost < 100f) {
            energyDrinkCount--
            boost = (boost + 40f).coerceAtMost(100f)
            return true
        }
        return false
    }
}
