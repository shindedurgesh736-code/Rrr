package com.example.game.state

import android.os.SystemClock
import com.example.engine.math.Ray
import com.example.engine.math.Vec3
import com.example.game.audio.GameAudioEngine
import com.example.game.entities.BotAI
import com.example.game.entities.BotState
import com.example.game.entities.Player
import com.example.game.entities.PlayerStance
import com.example.game.entities.Vehicle
import com.example.game.entities.VehicleType
import com.example.game.entities.Weapon
import com.example.game.world.IslandMap
import com.example.game.world.LootItem
import com.example.game.world.LootType
import com.example.game.world.SafeZone
import com.example.game.world.SupplyDrop
import java.util.concurrent.CopyOnWriteArrayList

enum class GameScreen {
    LOBBY,
    MATCH,
    ARMORY,
    TRAINING,
    VICTORY,
    DEFEAT
}

enum class GameDifficulty(val label: String, val multiplier: Float) {
    EASY("Recruit (Easy)", 0.4f),
    MEDIUM("Veteran (Medium)", 0.65f),
    HARD("Elite (Hard)", 0.95f)
}

data class KillMessage(
    val killer: String,
    val victim: String,
    val weapon: String,
    val isHeadshot: Boolean,
    val timestamp: Long = SystemClock.uptimeMillis()
)

class GameState(val audioEngine: GameAudioEngine) {
    var screen: GameScreen = GameScreen.LOBBY
    var difficulty: GameDifficulty = GameDifficulty.MEDIUM
    var graphicsQuality: String = "High"

    val map = IslandMap()
    val safeZone = SafeZone()
    val player = Player()

    val bots = CopyOnWriteArrayList<BotAI>()
    val vehicles = CopyOnWriteArrayList<Vehicle>()
    val lootItems = CopyOnWriteArrayList<LootItem>()
    val supplyDrops = CopyOnWriteArrayList<SupplyDrop>()
    val killFeed = CopyOnWriteArrayList<KillMessage>()

    var aliveCount: Int = 50
    var matchTimer: Float = 0f
    var totalDamageDealt: Float = 0f
    var shotsFired: Int = 0
    var shotsHit: Int = 0

    // Touch control inputs
    var moveInputX: Float = 0f
    var moveInputY: Float = 0f
    var lookDeltaX: Float = 0f
    var lookDeltaY: Float = 0f

    // Supply plane timer
    private var nextAirdropTimer: Float = 55f

    // Notification banner
    var bannerText: String? = "JUMP FROM THE CARGO PLANE TO DROP!"
    var bannerTimer: Float = 6f

    init {
        audioEngine.init()
    }

    fun startNewMatch(botCount: Int = 49) {
        screen = GameScreen.MATCH
        matchTimer = 0f
        totalDamageDealt = 0f
        shotsFired = 0
        shotsHit = 0
        aliveCount = botCount + 1
        killFeed.clear()
        supplyDrops.clear()
        lootItems.clear()
        vehicles.clear()
        bots.clear()

        // Reset safe zone
        safeZone.currentCenterX = 0f
        safeZone.currentCenterZ = 0f
        safeZone.currentRadius = 220f

        // Cargo plane start position for player
        val planeStartX = (Math.random() * 80.0 - 40.0).toFloat()
        val planeStartZ = (Math.random() * 80.0 - 40.0).toFloat()
        player.position = Vec3(planeStartX, 160f, planeStartZ)
        player.yaw = 0f
        player.pitch = 0f
        player.health = 100f
        player.vestArmor = 0f
        player.vestLevel = 0
        player.helmetArmor = 0f
        player.helmetLevel = 0
        player.boost = 0f
        player.kills = 0
        player.stance = PlayerStance.FREE_FALL
        player.isAimingADS = false
        player.currentVehicle = null
        player.primary1 = Weapon.createM4(reserve = 60)
        player.primary2 = null
        player.pistol = Weapon.createPistol(reserve = 24)

        // Spawn 49 Bots around the island
        val botNames = listOf(
            "Viper_99", "Shadow_Strike", "Ghost_Recon", "Apex_Predator", "Wolf_Alpha",
            "Titan_01", "Kraken_X", "Storm_Breaker", "Havoc_Rider", "Phoenix_Ace",
            "Specter_Sniper", "Reaper_Death", "Cyber_Ninja", "Omega_One", "Valkyrie_7",
            "Iron_Clad", "Nova_Blast", "Raptor_Sky", "Phantom_Ops", "Zero_Cool",
            "Striker_Elite", "Blaze_Hunter", "Frost_Bite", "War_Machine", "Silver_Bullet",
            "Gunslinger", "Delta_Force", "Echo_Ranger", "Bravo_Lead", "Night_Crawler",
            "Death_Bringer", "Sky_Walker", "Eagle_Eye", "Bullet_Storm", "Rogue_Agent",
            "Vanguard_Hero", "Steel_Fury", "Chaos_Lord", "Thunder_Bolt", "Venom_Spit",
            "Dark_Knight", "Apex_Legend", "Gladiator", "Predator_X", "Warlock_9",
            "Blood_Hound", "Talon_Scout", "Razor_Blade", "Cyber_Ghost"
        )

        for (i in 0 until botCount) {
            val angle = (Math.random() * 2.0 * Math.PI).toFloat()
            val dist = (Math.random() * 160.0 + 20.0).toFloat()
            val bx = map.halfSize * 0.1f + kotlin.math.cos(angle) * dist
            val bz = map.halfSize * 0.1f + kotlin.math.sin(angle) * dist
            val by = 130f + (Math.random() * 30.0).toFloat()

            val botName = if (i < botNames.size) botNames[i] else "Bot_${i + 1}"
            val bot = BotAI(
                id = i + 1,
                name = botName,
                position = Vec3(bx, by, bz),
                difficultyMultiplier = difficulty.multiplier
            )
            bots.add(bot)
        }

        // Spawn Vehicles at key roads and landmarks
        spawnVehicles()

        // Spawn Loot items in buildings, warehouses, military base
        spawnLoot()

        bannerText = "SURVIVE AND ELIMINATE 49 BOT OPPONENTS!"
        bannerTimer = 5f
    }

    fun startTrainingMode() {
        screen = GameScreen.TRAINING
        killFeed.clear()
        supplyDrops.clear()
        lootItems.clear()
        vehicles.clear()
        bots.clear()

        // Place player at Firing Range
        val rangePos = Vec3(-40f, map.getHeight(-40f, -140f), -140f)
        player.position = rangePos
        player.yaw = 0f
        player.pitch = 0f
        player.health = 100f
        player.vestArmor = 250f
        player.vestLevel = 3
        player.helmetArmor = 230f
        player.helmetLevel = 3
        player.stance = PlayerStance.STANDING
        player.primary1 = Weapon.createM4(reserve = 999)
        player.primary2 = Weapon.createAWM(reserve = 999)
        player.pistol = Weapon.createPistol(reserve = 999)
        player.fragGrenadeCount = 99

        // Spawn target bots standing at range distances (20m, 40m, 60m, 80m)
        val distances = listOf(20f, 35f, 50f, 75f)
        for ((idx, d) in distances.withIndex()) {
            val targetPos = Vec3(rangePos.x + (idx - 1.5f) * 6f, map.getHeight(rangePos.x, rangePos.z + d), rangePos.z + d)
            val bot = BotAI(idx + 100, "Target_Dummy_${idx + 1}", targetPos, 0f).apply {
                state = BotState.PATROL
                moveSpeed = 1.8f
            }
            bots.add(bot)
        }

        // Spawn all 3 vehicles side by side on track
        vehicles.add(Vehicle(1, VehicleType.MILITARY_JEEP, Vec3(rangePos.x + 14f, map.getHeight(rangePos.x + 14f, rangePos.z), rangePos.z)))
        vehicles.add(Vehicle(2, VehicleType.SPORTS_CAR, Vec3(rangePos.x + 20f, map.getHeight(rangePos.x + 20f, rangePos.z), rangePos.z)))
        vehicles.add(Vehicle(3, VehicleType.MOTORCYCLE, Vec3(rangePos.x + 26f, map.getHeight(rangePos.x + 26f, rangePos.z), rangePos.z)))

        bannerText = "TRAINING FIRING RANGE: TEST WEAPONS AND VEHICLES"
        bannerTimer = 4f
    }

    private fun spawnVehicles() {
        vehicles.add(Vehicle(1, VehicleType.MILITARY_JEEP, Vec3(-90f, map.getHeight(-90f, -110f), -110f))) // Military base
        vehicles.add(Vehicle(2, VehicleType.SPORTS_CAR, Vec3(18f, map.getHeight(18f, 18f), 18f))) // Pochinki City center
        vehicles.add(Vehicle(3, VehicleType.MOTORCYCLE, Vec3(95f, map.getHeight(95f, 95f), 95f))) // Warehouses
        vehicles.add(Vehicle(4, VehicleType.MILITARY_JEEP, Vec3(120f, map.getHeight(120f, -70f), -70f))) // Village
    }

    private fun spawnLoot() {
        var id = 1
        for (s in map.structures) {
            val lx = s.position.x
            val lz = s.position.z
            val ly = map.getHeight(lx, lz) + 0.3f

            val type = when ((id % 12)) {
                0 -> LootType.WEAPON_M4
                1 -> LootType.AMMO_556
                2 -> LootType.WEAPON_AWM
                3 -> LootType.AMMO_762
                4 -> LootType.WEAPON_SHOTGUN
                5 -> LootType.AMMO_12GAUGE
                6 -> LootType.WEAPON_VECTOR
                7 -> LootType.AMMO_9MM
                8 -> LootType.MEDKIT
                9 -> LootType.FIRST_AID
                10 -> LootType.ENERGY_DRINK
                else -> LootType.VEST_LV2
            }
            lootItems.add(LootItem(id++, type, type.name, Vec3(lx, ly, lz), quantity = if (type.name.startsWith("AMMO")) 30 else 1))
        }
    }

    fun update(dt: Float) {
        if (screen != GameScreen.MATCH && screen != GameScreen.TRAINING) return

        matchTimer += dt
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }

        // Apply camera look input
        player.yaw = (player.yaw + lookDeltaX) % 360f
        if (player.yaw < 0f) player.yaw += 360f
        player.pitch = (player.pitch - lookDeltaY).coerceIn(-75f, 75f)
        lookDeltaX = 0f
        lookDeltaY = 0f

        // Update Safe Zone if in Match
        if (screen == GameScreen.MATCH) {
            safeZone.update(dt)

            // Check player outside safe zone
            if (!safeZone.isInsideSafeZone(player.position) && player.stance != PlayerStance.FREE_FALL) {
                val dmg = safeZone.damagePerSecond * dt
                player.takeDamage(dmg)
                audioEngine.playZoneAlarm()
                if (!player.isAlive) {
                    onPlayerKilled("The Blue Zone", "Playzone")
                }
            }

            // Supply Drop timer
            nextAirdropTimer -= dt
            if (nextAirdropTimer <= 0f) {
                spawnAirdrop()
                nextAirdropTimer = (60..90).random().toFloat()
            }
        }

        // Update Supply Drops
        for (drop in supplyDrops) {
            drop.update(dt)
        }

        // Update Vehicles
        for (v in vehicles) {
            if (player.stance == PlayerStance.DRIVING && player.currentVehicle == v) {
                v.throttleInput = moveInputY
                v.steeringInput = moveInputX
            } else {
                v.throttleInput = 0f
                v.steeringInput = 0f
            }
            v.update(dt, map)
        }

        // Update Player
        player.update(dt, map, moveInputX, moveInputY)

        // Check nearby loot collection for player
        if (player.isAlive && player.stance != PlayerStance.FREE_FALL) {
            for (loot in lootItems) {
                if (!loot.isCollected && player.position.distance2D(loot.position) < 2.0f) {
                    player.pickUpLoot(loot)
                    audioEngine.playReload()
                    bannerText = "PICKED UP: ${loot.displayName}"
                    bannerTimer = 2.0f
                }
            }
        }

        // Update Bots
        val livingBots = bots.filter { it.isAlive }
        for (bot in livingBots) {
            bot.update(
                dt,
                map,
                safeZone,
                player,
                livingBots,
                onBotShoot = { shooter, targetPos ->
                    // Bot gunshot sound & tracer
                    when (shooter.weapon.id) {
                        "m4" -> audioEngine.playM4()
                        "awm" -> audioEngine.playAWM()
                        "shotgun" -> audioEngine.playShotgun()
                        "vector" -> audioEngine.playSMG()
                        else -> audioEngine.playPistol()
                    }
                },
                onBotKilled = { victim, killer, weapon ->
                    aliveCount = (aliveCount - 1).coerceAtLeast(1)
                    killFeed.add(0, KillMessage(killer, victim.name, weapon, false))
                    if (killFeed.size > 5) killFeed.removeAt(killFeed.size - 1)
                    checkVictoryCondition()
                }
            )
        }

        // Check vehicle roadkill against bots
        if (player.stance == PlayerStance.DRIVING && player.currentVehicle != null) {
            val v = player.currentVehicle!!
            if (v.speedKmH > 25f) {
                for (bot in livingBots) {
                    if (bot.position.distance2D(v.position) < 2.4f) {
                        bot.takeDamage(120f, player)
                        audioEngine.playExplosion()
                        aliveCount = (aliveCount - 1).coerceAtLeast(1)
                        killFeed.add(0, KillMessage("Player", bot.name, "Jeep Roadkill", false))
                        bannerText = "ROADKILL! ELIMINATED ${bot.name}"
                        bannerTimer = 2.5f
                        checkVictoryCondition()
                    }
                }
            }
        }
    }

    fun firePlayerWeapon(): Boolean {
        if (!player.isAlive || player.stance == PlayerStance.FREE_FALL || player.stance == PlayerStance.PARACHUTING) return false

        val weapon = player.activeWeapon ?: return false
        if (!weapon.canShoot) {
            if (weapon.currentAmmo <= 0) {
                player.activeWeapon?.startReload()
                audioEngine.playReload()
            }
            return false
        }

        weapon.currentAmmo--
        weapon.cooldown = weapon.fireRate
        shotsFired++

        // Recoil kick
        player.pitch -= weapon.recoilAmount * (if (player.isAimingADS) 0.5f else 1.0f)

        // Play authentic sound
        when (weapon.id) {
            "m4" -> audioEngine.playM4()
            "awm" -> audioEngine.playAWM()
            "shotgun" -> audioEngine.playShotgun()
            "vector" -> audioEngine.playSMG()
            else -> audioEngine.playPistol()
        }

        // Raycast hit detection from camera view
        val radYaw = Math.toRadians(player.yaw.toDouble()).toFloat()
        val radPitch = Math.toRadians(player.pitch.toDouble()).toFloat()
        val dir = Vec3(
            kotlin.math.sin(radYaw) * kotlin.math.cos(radPitch),
            kotlin.math.sin(radPitch),
            kotlin.math.cos(radYaw) * kotlin.math.cos(radPitch)
        ).normalize()

        val eyePos = Vec3(player.position.x, player.position.y + 1.55f, player.position.z)
        val ray = Ray(eyePos, dir)

        // Check hit against bots
        var hitAny = false
        for (bot in bots) {
            if (!bot.isAlive) continue
            val botHead = Vec3(bot.position.x, bot.position.y + 1.6f, bot.position.z)
            val botBody = Vec3(bot.position.x, bot.position.y + 0.9f, bot.position.z)

            val dist = eyePos.distanceTo(bot.position)
            if (dist > weapon.range) continue

            // Distance to ray line
            val toBot = bot.position.sub(eyePos)
            val projDist = toBot.dot(dir)
            if (projDist > 0f && projDist < weapon.range) {
                val closestPoint = ray.getPoint(projDist)
                val distToRay = closestPoint.distanceTo(botBody)
                val distToHead = closestPoint.distanceTo(botHead)

                if (distToHead < 0.45f) {
                    // HEADSHOT!
                    shotsHit++
                    hitAny = true
                    val killed = bot.takeDamage(weapon.damage * 2.2f, player)
                    totalDamageDealt += weapon.damage * 2.2f
                    audioEngine.playHeadshot()
                    bannerText = "HEADSHOT! ${bot.name} -${(weapon.damage * 2.2f).toInt()} HP"
                    bannerTimer = 1.8f
                    if (killed) {
                        onBotEliminatedByPlayer(bot, weapon.name, isHeadshot = true)
                    }
                    break
                } else if (distToRay < 0.85f) {
                    // BODY HIT!
                    shotsHit++
                    hitAny = true
                    val killed = bot.takeDamage(weapon.damage, player)
                    totalDamageDealt += weapon.damage
                    audioEngine.playHitmarker()
                    bannerText = "HIT ${bot.name} -${weapon.damage.toInt()} HP"
                    bannerTimer = 1.2f
                    if (killed) {
                        onBotEliminatedByPlayer(bot, weapon.name, isHeadshot = false)
                    }
                    break
                }
            }
        }

        return true
    }

    private fun onBotEliminatedByPlayer(bot: BotAI, weaponName: String, isHeadshot: Boolean) {
        aliveCount = (aliveCount - 1).coerceAtLeast(1)
        killFeed.add(0, KillMessage("Player", bot.name, weaponName, isHeadshot))
        bannerText = "ELIMINATED ${bot.name} WITH $weaponName!"
        bannerTimer = 3.0f
        checkVictoryCondition()
    }

    private fun onPlayerKilled(killer: String, weapon: String) {
        killFeed.add(0, KillMessage(killer, "Player", weapon, false))
        screen = GameScreen.DEFEAT
    }

    private fun checkVictoryCondition() {
        if (aliveCount <= 1 && player.isAlive) {
            screen = GameScreen.VICTORY
            bannerText = "#1 / 50 WINNER WINNER CHICKEN DINNER!"
            bannerTimer = 10f
        }
    }

    private fun spawnAirdrop() {
        val angle = (Math.random() * 2.0 * Math.PI).toFloat()
        val dist = (Math.random() * safeZone.currentRadius * 0.7f).toFloat()
        val ax = safeZone.currentCenterX + kotlin.math.cos(angle) * dist
        val az = safeZone.currentCenterZ + kotlin.math.sin(angle) * dist
        val groundY = map.getHeight(ax, az)

        supplyDrops.add(SupplyDrop(Vec3(ax, 110f, az), groundY))
        bannerText = "AIRDROP INCOMING TO THE PLAYZONE!"
        bannerTimer = 4.0f
    }

    fun throwGrenade() {
        if (player.fragGrenadeCount <= 0) return
        player.fragGrenadeCount--
        bannerText = "FRAG GRENADE THROWN!"
        bannerTimer = 2.0f

        // Delay detonation by 2.8 seconds
        val radYaw = Math.toRadians(player.yaw.toDouble()).toFloat()
        val blastPos = Vec3(
            player.position.x + kotlin.math.sin(radYaw) * 16f,
            map.getHeight(player.position.x + kotlin.math.sin(radYaw) * 16f, player.position.z + kotlin.math.cos(radYaw) * 16f),
            player.position.z + kotlin.math.cos(radYaw) * 16f
        )

        audioEngine.playExplosion()

        // Check explosion damage on bots
        for (bot in bots) {
            if (!bot.isAlive) continue
            val d = bot.position.distanceTo(blastPos)
            if (d < 9.0f) {
                val dmg = (1f - (d / 9.0f)) * 140f
                val killed = bot.takeDamage(dmg, player)
                if (killed) {
                    onBotEliminatedByPlayer(bot, "Frag Grenade", false)
                }
            }
        }
    }
}
