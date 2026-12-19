package com.example

import com.example.engine.math.Vec3
import com.example.game.entities.BotAI
import com.example.game.entities.Vehicle
import com.example.game.entities.VehicleType
import com.example.game.entities.Weapon
import com.example.game.world.IslandMap
import com.example.game.world.SafeZone
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testWeaponShootingAndReload() {
        val m4 = Weapon.createM4(reserve = 60)
        assertEquals(30, m4.currentAmmo)
        assertEquals(60, m4.reserveAmmo)
        assertTrue(m4.canShoot)

        // Shoot 5 rounds
        repeat(5) {
            m4.currentAmmo--
        }
        assertEquals(25, m4.currentAmmo)

        // Reload
        assertTrue(m4.startReload())
        m4.update(m4.reloadTime + 0.1f)
        assertEquals(30, m4.currentAmmo)
        assertEquals(55, m4.reserveAmmo)
        assertFalse(m4.isReloading)
    }

    @Test
    fun testIslandMapHeightAndBounds() {
        val map = IslandMap()
        val centerH = map.getHeight(0f, 0f)
        assertTrue(centerH >= 0.1f)

        // Test collision clamping within island boundaries
        val outsidePos = Vec3(350f, 0f, 350f)
        val resolved = map.resolveCollision(outsidePos, 1.0f)
        assertTrue(resolved.x <= map.halfSize)
        assertTrue(resolved.z <= map.halfSize)
    }

    @Test
    fun testSafeZoneShrinking() {
        val safeZone = SafeZone()
        val initialRadius = safeZone.currentRadius
        assertEquals(220f, initialRadius, 0.1f)

        // Center is inside
        assertTrue(safeZone.isInsideSafeZone(Vec3(0f, 0f, 0f)))

        // Far outside is detected
        assertFalse(safeZone.isInsideSafeZone(Vec3(300f, 0f, 300f)))
        assertTrue(safeZone.getDistanceOutsideZone(Vec3(300f, 0f, 300f)) > 0f)
    }

    @Test
    fun testBotAIDamageAndElimination() {
        val bot = BotAI(1, "Test_Bot", Vec3(0f, 0f, 0f))
        bot.vestLevel = 0
        assertEquals(100f, bot.health, 0.1f)
        assertTrue(bot.isAlive)

        val killed = bot.takeDamage(150f, null)
        assertTrue(killed)
        assertFalse(bot.isAlive)
        assertEquals(0f, bot.health, 0.1f)
    }

    @Test
    fun testVehicleDrivingSpeed() {
        val jeep = Vehicle(1, VehicleType.MILITARY_JEEP, Vec3(0f, 0f, 0f))
        val map = IslandMap()
        assertEquals(0f, jeep.speed, 0.01f)

        // Accelerate
        jeep.throttleInput = 1.0f
        jeep.update(1.0f, map)
        assertTrue(jeep.speed > 0f)
        assertTrue(jeep.speedKmH > 0f)
    }
}
