package com.example.game.entities

import com.example.engine.math.Vec3
import com.example.game.world.LootType

enum class WeaponSlot {
    PRIMARY_1,
    PRIMARY_2,
    PISTOL,
    GRENADE
}

enum class FireMode {
    FULL_AUTO,
    SINGLE,
    BURST
}

data class Weapon(
    val id: String,
    val name: String,
    val lootType: LootType,
    val damage: Float,
    val fireRate: Float, // Seconds per shot
    val magazineSize: Int,
    var currentAmmo: Int,
    var reserveAmmo: Int,
    val reloadTime: Float, // Seconds
    val range: Float,
    val fireMode: FireMode,
    val recoilAmount: Float,
    val spreadAngle: Float,
    val pellets: Int = 1,
    val scopeZoom: Float = 1.0f // 1.0 = normal, 2.0 = Red Dot, 4.0 = AWM Scope
) {
    var cooldown: Float = 0f
    var isReloading: Boolean = false
    var reloadTimer: Float = 0f

    val canShoot: Boolean
        get() = cooldown <= 0f && !isReloading && currentAmmo > 0

    fun update(dt: Float) {
        if (cooldown > 0f) cooldown -= dt
        if (isReloading) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) {
                finishReload()
            }
        }
    }

    fun startReload(): Boolean {
        if (isReloading || currentAmmo >= magazineSize || reserveAmmo <= 0) return false
        isReloading = true
        reloadTimer = reloadTime
        return true
    }

    private fun finishReload() {
        val needed = magazineSize - currentAmmo
        val toTake = minOf(needed, reserveAmmo)
        currentAmmo += toTake
        reserveAmmo -= toTake
        isReloading = false
        reloadTimer = 0f
    }

    companion object {
        fun createM4(reserve: Int = 90): Weapon = Weapon(
            id = "m4",
            name = "Ultron M4",
            lootType = LootType.WEAPON_M4,
            damage = 34f,
            fireRate = 0.1f,
            magazineSize = 30,
            currentAmmo = 30,
            reserveAmmo = reserve,
            reloadTime = 2.1f,
            range = 140f,
            fireMode = FireMode.FULL_AUTO,
            recoilAmount = 1.8f,
            spreadAngle = 0.02f,
            scopeZoom = 2.0f
        )

        fun createAWM(reserve: Int = 20): Weapon = Weapon(
            id = "awm",
            name = "Ultron AWM",
            lootType = LootType.WEAPON_AWM,
            damage = 115f,
            fireRate = 1.35f,
            magazineSize = 5,
            currentAmmo = 5,
            reserveAmmo = reserve,
            reloadTime = 2.8f,
            range = 320f,
            fireMode = FireMode.SINGLE,
            recoilAmount = 5.2f,
            spreadAngle = 0.003f,
            scopeZoom = 4.5f
        )

        fun createShotgun(reserve: Int = 24): Weapon = Weapon(
            id = "shotgun",
            name = "S12K Shotgun",
            lootType = LootType.WEAPON_SHOTGUN,
            damage = 22f, // x 8 pellets = 176 max dmg
            fireRate = 0.45f,
            magazineSize = 8,
            currentAmmo = 8,
            reserveAmmo = reserve,
            reloadTime = 2.6f,
            range = 45f,
            fireMode = FireMode.SINGLE,
            recoilAmount = 4.0f,
            spreadAngle = 0.08f,
            pellets = 8,
            scopeZoom = 1.2f
        )

        fun createVector(reserve: Int = 120): Weapon = Weapon(
            id = "vector",
            name = "Vector SMG",
            lootType = LootType.WEAPON_VECTOR,
            damage = 24f,
            fireRate = 0.065f,
            magazineSize = 33,
            currentAmmo = 33,
            reserveAmmo = reserve,
            reloadTime = 1.8f,
            range = 80f,
            fireMode = FireMode.FULL_AUTO,
            recoilAmount = 1.2f,
            spreadAngle = 0.035f,
            scopeZoom = 1.5f
        )

        fun createPistol(reserve: Int = 40): Weapon = Weapon(
            id = "pistol",
            name = "Tactical P9",
            lootType = LootType.WEAPON_PISTOL,
            damage = 28f,
            fireRate = 0.22f,
            magazineSize = 12,
            currentAmmo = 12,
            reserveAmmo = reserve,
            reloadTime = 1.5f,
            range = 60f,
            fireMode = FireMode.SINGLE,
            recoilAmount = 1.4f,
            spreadAngle = 0.025f,
            scopeZoom = 1.2f
        )
    }
}
