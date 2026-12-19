package com.example.game.entities

import com.example.engine.math.Vec3
import com.example.game.world.IslandMap
import com.example.game.world.SafeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class BotState {
    PARACHUTING,
    PATROL,
    LOOTING,
    COMBAT,
    TAKE_COVER,
    SEEK_SAFE_ZONE,
    DEAD
}

class BotAI(
    val id: Int,
    val name: String,
    var position: Vec3,
    var difficultyMultiplier: Float = 0.65f // Easy 0.4f, Med 0.65f, Hard 0.9f
) {
    var health: Float = 100f
    val maxHealth: Float = 100f
    var isAlive: Boolean = true

    var yaw: Float = (Math.random() * 360.0).toFloat()
    var pitch: Float = 0f
    var state: BotState = BotState.PARACHUTING

    var weapon: Weapon = when ((0..3).random()) {
        0 -> Weapon.createM4(reserve = 120)
        1 -> Weapon.createVector(reserve = 180)
        2 -> Weapon.createShotgun(reserve = 32)
        else -> Weapon.createAWM(reserve = 15)
    }

    var vestLevel: Int = (0..2).random()
    var helmetLevel: Int = (0..2).random()

    var moveSpeed: Float = 4.6f
    var targetWaypoint: Vec3 = Vec3(position.x, 0f, position.z)
    var stateTimer: Float = 3f
    var shootCooldown: Float = 0f
    var strafeTimer: Float = 0f
    var strafeDir: Float = 1f
    var walkAnimTimer: Float = 0f

    // Detection
    val sightRange: Float = 75f * difficultyMultiplier.coerceAtLeast(0.6f)
    val hearingRange: Float = 90f

    fun update(
        dt: Float,
        map: IslandMap,
        safeZone: SafeZone,
        player: Player,
        otherBots: List<BotAI>,
        onBotShoot: (bot: BotAI, targetPos: Vec3) -> Unit,
        onBotKilled: (victim: BotAI, killerName: String, weaponName: String) -> Unit
    ) {
        if (!isAlive) return

        weapon.update(dt)

        // Blue zone damage check
        if (!safeZone.isInsideSafeZone(position)) {
            val dmg = safeZone.damagePerSecond * dt
            takeDamage(dmg, null)
            if (!isAlive) {
                onBotKilled(this, "The Blue Zone", "Playzone")
                return
            }
            // Urgently flee into safe zone
            if (state != BotState.PARACHUTING) {
                state = BotState.SEEK_SAFE_ZONE
                targetWaypoint = Vec3(safeZone.currentCenterX, 0f, safeZone.currentCenterZ)
            }
        }

        when (state) {
            BotState.PARACHUTING -> {
                val descentSpeed = 6.0f
                position.y -= descentSpeed * dt
                val groundY = map.getHeight(position.x, position.z)
                if (position.y <= groundY + 0.2f) {
                    position.y = groundY
                    state = BotState.PATROL
                    pickRandomWaypoint(map, safeZone)
                }
            }

            BotState.PATROL -> {
                // Search for enemies or move towards waypoint
                val target = findNearestTarget(player, otherBots, map)
                if (target != null) {
                    state = BotState.COMBAT
                } else {
                    moveTowards(targetWaypoint, dt, map)
                    stateTimer -= dt
                    if (stateTimer <= 0f || position.distance2D(targetWaypoint) < 3f) {
                        pickRandomWaypoint(map, safeZone)
                        stateTimer = (4..9).random().toFloat()
                    }
                }
            }

            BotState.COMBAT -> {
                val target = findNearestTarget(player, otherBots, map)
                if (target == null) {
                    state = BotState.PATROL
                    pickRandomWaypoint(map, safeZone)
                } else {
                    // Turn to face target
                    lookAt(target)

                    val dist = position.distance2D(target)

                    // Strafe & maintain combat distance
                    strafeTimer -= dt
                    if (strafeTimer <= 0f) {
                        strafeDir = if (Math.random() > 0.5) 1f else -1f
                        strafeTimer = (1..3).random().toFloat()
                    }

                    if (dist > 18f) {
                        // Close in slightly while strafing
                        moveTowards(target, dt, map, strafeAmount = strafeDir * 0.6f)
                    } else if (dist < 8f) {
                        // Back up slightly
                        val away = position.sub(target).normalize().mul(12f).add(position)
                        moveTowards(away, dt, map, strafeAmount = strafeDir * 0.8f)
                    } else {
                        // Circle strafe
                        strafe(strafeDir, dt, map)
                    }

                    // Bot Shooting logic
                    shootCooldown -= dt
                    if (shootCooldown <= 0f && weapon.canShoot) {
                        val hitChance = (0.35f + difficultyMultiplier * 0.45f)
                        val aimSpread = (1f - difficultyMultiplier) * 1.8f
                        val actualTarget = Vec3(
                            target.x + (Math.random() - 0.5).toFloat() * aimSpread,
                            target.y + 0.8f + (Math.random() - 0.5).toFloat() * aimSpread,
                            target.z + (Math.random() - 0.5).toFloat() * aimSpread
                        )

                        onBotShoot(this, actualTarget)
                        weapon.currentAmmo--
                        shootCooldown = weapon.fireRate + (Math.random().toFloat() * 0.15f)

                        // If shooting player
                        if (target == player.position && Math.random() < hitChance) {
                            val isHeadshot = Math.random() < (0.15f * difficultyMultiplier)
                            player.takeDamage(weapon.damage, isHeadshot)
                        }

                        // Auto reload if empty
                        if (weapon.currentAmmo <= 0) {
                            weapon.startReload()
                        }
                    }
                }
            }

            BotState.SEEK_SAFE_ZONE -> {
                targetWaypoint = Vec3(safeZone.currentCenterX, 0f, safeZone.currentCenterZ)
                moveTowards(targetWaypoint, dt, map)
                if (safeZone.isInsideSafeZone(position)) {
                    state = BotState.PATROL
                    pickRandomWaypoint(map, safeZone)
                }
            }

            BotState.TAKE_COVER -> {
                // Low health retreat
                moveTowards(targetWaypoint, dt, map)
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    health = (health + 25f).coerceAtMost(maxHealth)
                    state = BotState.COMBAT
                }
            }

            BotState.DEAD -> {}
            BotState.LOOTING -> {}
        }
    }

    private fun lookAt(target: Vec3) {
        val dx = target.x - position.x
        val dz = target.z - position.z
        val targetYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
        // Smooth rotation
        yaw = targetYaw
    }

    private fun moveTowards(target: Vec3, dt: Float, map: IslandMap, strafeAmount: Float = 0f) {
        val dir = target.sub(position)
        val d2 = sqrt(dir.x * dir.x + dir.z * dir.z)
        if (d2 > 0.001f) {
            val forwardX = dir.x / d2
            val forwardZ = dir.z / d2
            val rightX = forwardZ
            val rightZ = -forwardX

            val moveX = (forwardX + rightX * strafeAmount) * moveSpeed * dt
            val moveZ = (forwardZ + rightZ * strafeAmount) * moveSpeed * dt

            val newX = position.x + moveX
            val newZ = position.z + moveZ

            val resolved = map.resolveCollision(Vec3(newX, position.y, newZ), 0.55f)
            position.x = resolved.x
            position.z = resolved.z
            position.y = map.getHeight(position.x, position.z)

            walkAnimTimer += dt * 10f
            yaw = Math.toDegrees(atan2(forwardX.toDouble(), forwardZ.toDouble())).toFloat()
        }
    }

    private fun strafe(dir: Float, dt: Float, map: IslandMap) {
        val rad = Math.toRadians(yaw.toDouble()).toFloat()
        val rightX = cos(rad) * dir
        val rightZ = -sin(rad) * dir

        val newX = position.x + rightX * moveSpeed * 0.7f * dt
        val newZ = position.z + rightZ * moveSpeed * 0.7f * dt

        val resolved = map.resolveCollision(Vec3(newX, position.y, newZ), 0.55f)
        position.x = resolved.x
        position.z = resolved.z
        position.y = map.getHeight(position.x, position.z)
        walkAnimTimer += dt * 8f
    }

    private fun findNearestTarget(player: Player, otherBots: List<BotAI>, map: IslandMap): Vec3? {
        var closestTarget: Vec3? = null
        var closestDist = sightRange

        // Check player
        if (player.isAlive && player.stance != PlayerStance.FREE_FALL) {
            val d = position.distance2D(player.position)
            if (d < closestDist && map.hasLineOfSight(position.add(0f, 1.2f, 0f), player.position.add(0f, 1.2f, 0f))) {
                closestTarget = player.position
                closestDist = d
            }
        }

        // Check nearby other bots
        for (other in otherBots) {
            if (other.id == this.id || !other.isAlive || other.state == BotState.PARACHUTING) continue
            val d = position.distance2D(other.position)
            if (d < closestDist && map.hasLineOfSight(position.add(0f, 1.2f, 0f), other.position.add(0f, 1.2f, 0f))) {
                closestTarget = other.position
                closestDist = d
            }
        }

        return closestTarget
    }

    private fun pickRandomWaypoint(map: IslandMap, safeZone: SafeZone) {
        val angle = (Math.random() * 2.0 * Math.PI).toFloat()
        val dist = (Math.random().toFloat() * safeZone.currentRadius * 0.85f)
        val wx = safeZone.currentCenterX + cos(angle) * dist
        val wz = safeZone.currentCenterZ + sin(angle) * dist
        targetWaypoint = Vec3(wx, map.getHeight(wx, wz), wz)
    }

    fun takeDamage(damage: Float, attacker: Player?): Boolean {
        if (!isAlive) return false

        var dmg = damage
        val reduction = when (vestLevel) {
            1 -> 0.25f
            2 -> 0.38f
            else -> 0.0f
        }
        dmg *= (1f - reduction)

        health -= dmg
        if (health <= 0f) {
            health = 0f
            isAlive = false
            state = BotState.DEAD
            attacker?.let {
                it.kills++
            }
            return true
        } else if (health < 30f && state != BotState.TAKE_COVER) {
            // Chance to take cover
            state = BotState.TAKE_COVER
            stateTimer = 4.0f
        }
        return false
    }
}
