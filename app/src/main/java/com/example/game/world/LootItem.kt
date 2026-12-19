package com.example.game.world

import com.example.engine.math.Vec3

enum class LootType {
    WEAPON_M4,
    WEAPON_AWM,
    WEAPON_SHOTGUN,
    WEAPON_VECTOR,
    WEAPON_PISTOL,
    AMMO_556,
    AMMO_762,
    AMMO_9MM,
    AMMO_12GAUGE,
    HELMET_LV1,
    HELMET_LV2,
    HELMET_LV3,
    VEST_LV1,
    VEST_LV2,
    VEST_LV3,
    MEDKIT,
    FIRST_AID,
    ENERGY_DRINK,
    FRAG_GRENADE
}

data class LootItem(
    val id: Int,
    val type: LootType,
    val name: String,
    val position: Vec3,
    val quantity: Int = 1,
    var isCollected: Boolean = false,
    var hoverOffset: Float = 0f
) {
    val displayName: String
        get() = when (type) {
            LootType.WEAPON_M4 -> "Ultron M4 (AR)"
            LootType.WEAPON_AWM -> "Ultron AWM (Sniper)"
            LootType.WEAPON_SHOTGUN -> "S12K Shotgun"
            LootType.WEAPON_VECTOR -> "Vector SMG"
            LootType.WEAPON_PISTOL -> "Tactical P9"
            LootType.AMMO_556 -> "5.56mm Ammo x$quantity"
            LootType.AMMO_762 -> "7.62mm Ammo x$quantity"
            LootType.AMMO_9MM -> "9mm Ammo x$quantity"
            LootType.AMMO_12GAUGE -> "12-Gauge Ammo x$quantity"
            LootType.HELMET_LV1 -> "Level 1 Helmet (30%)"
            LootType.HELMET_LV2 -> "Level 2 Helmet (40%)"
            LootType.HELMET_LV3 -> "Level 3 Military Helmet (55%)"
            LootType.VEST_LV1 -> "Level 1 Police Vest (30%)"
            LootType.VEST_LV2 -> "Level 2 Military Vest (40%)"
            LootType.VEST_LV3 -> "Level 3 Tactical Vest (55%)"
            LootType.MEDKIT -> "Full Medkit"
            LootType.FIRST_AID -> "First Aid Kit"
            LootType.ENERGY_DRINK -> "Adrenaline Energy Drink"
            LootType.FRAG_GRENADE -> "Frag Grenade x$quantity"
        }

    val colorRGB: Triple<Float, Float, Float>
        get() = when (type) {
            LootType.WEAPON_M4 -> Triple(0.2f, 0.8f, 0.3f)
            LootType.WEAPON_AWM -> Triple(0.9f, 0.2f, 0.2f)
            LootType.WEAPON_SHOTGUN -> Triple(0.8f, 0.6f, 0.1f)
            LootType.WEAPON_VECTOR -> Triple(0.2f, 0.6f, 0.9f)
            LootType.WEAPON_PISTOL -> Triple(0.7f, 0.7f, 0.7f)
            LootType.AMMO_556, LootType.AMMO_762, LootType.AMMO_9MM, LootType.AMMO_12GAUGE -> Triple(0.9f, 0.8f, 0.2f)
            LootType.HELMET_LV1, LootType.HELMET_LV2, LootType.HELMET_LV3 -> Triple(0.4f, 0.6f, 0.9f)
            LootType.VEST_LV1, LootType.VEST_LV2, LootType.VEST_LV3 -> Triple(0.3f, 0.7f, 0.4f)
            LootType.MEDKIT, LootType.FIRST_AID -> Triple(0.95f, 0.25f, 0.25f)
            LootType.ENERGY_DRINK -> Triple(0.1f, 0.85f, 0.95f)
            LootType.FRAG_GRENADE -> Triple(0.2f, 0.45f, 0.2f)
        }
}

class SupplyDrop(
    var position: Vec3,
    var targetY: Float,
    var parachuteActive: Boolean = true,
    var isOpened: Boolean = false
) {
    val fallSpeed: Float = 4.5f
    var smokeTimer: Float = 60f

    fun update(dt: Float) {
        if (parachuteActive) {
            position = position.add(0f, -fallSpeed * dt, 0f)
            if (position.y <= targetY + 0.1f) {
                position.y = targetY
                parachuteActive = false
            }
        } else {
            smokeTimer -= dt
        }
    }
}
