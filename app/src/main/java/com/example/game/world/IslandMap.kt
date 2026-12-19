package com.example.game.world

import com.example.engine.math.AABB
import com.example.engine.math.Vec3
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class StructureType {
    BUILDING_TWO_STORY,
    BUILDING_SINGLE,
    WAREHOUSE,
    WATCHTOWER,
    HANGAR,
    RADAR_STATION,
    SHIPPING_CONTAINER,
    CRATE,
    TREE,
    SANDBAG,
    BRIDGE
}

data class WorldStructure(
    val type: StructureType,
    val position: Vec3,
    val rotationY: Float,
    val size: Vec3,
    val aabb: AABB,
    val colorR: Float = 0.5f,
    val colorG: Float = 0.5f,
    val colorB: Float = 0.5f
)

data class Landmark(
    val name: String,
    val position: Vec3,
    val radius: Float
)

class IslandMap {
    val worldSize: Float = 500f
    val halfSize: Float = worldSize / 2f
    val structures = mutableListOf<WorldStructure>()
    val landmarks = mutableListOf<Landmark>()

    init {
        generateLandmarks()
        generateWorldStructures()
    }

    private fun generateLandmarks() {
        landmarks.add(Landmark("Military Base", Vec3(-120f, 0f, -120f), 70f))
        landmarks.add(Landmark("Pochinki City", Vec3(0f, 0f, 0f), 80f))
        landmarks.add(Landmark("Coastal Village", Vec3(130f, 0f, -80f), 60f))
        landmarks.add(Landmark("Warehouses", Vec3(110f, 0f, 120f), 65f))
        landmarks.add(Landmark("North Forest", Vec3(-100f, 0f, 130f), 70f))
        landmarks.add(Landmark("Firing Range", Vec3(-40f, 0f, -140f), 50f))
    }

    /**
     * Continuous 3D procedural terrain height calculation.
     */
    fun getHeight(x: Float, z: Float): Float {
        // Distance from island center
        val distFromCenter = sqrt(x * x + z * z)
        val maxRadius = halfSize * 0.92f

        // Ocean drops off near border
        if (distFromCenter > maxRadius) {
            val falloff = (distFromCenter - maxRadius) * 0.15f
            return (-0.5f - falloff).coerceAtLeast(-4f)
        }

        // Base island slope
        val islandShape = (1f - (distFromCenter / maxRadius)).coerceIn(0f, 1f)
        var height = islandShape * 6.0f

        // Hills and mountains
        height += sin(x * 0.025f) * cos(z * 0.025f) * 4.5f
        height += sin(x * 0.06f + 1.2f) * cos(z * 0.05f) * 2.2f

        // Flat plateaus for cities & military base
        for (landmark in landmarks) {
            val d = Vec3(x, 0f, z).distance2D(landmark.position)
            if (d < landmark.radius) {
                val factor = (1f - (d / landmark.radius)).coerceIn(0f, 1f)
                val targetH = when (landmark.name) {
                    "Military Base" -> 3.5f
                    "Pochinki City" -> 2.5f
                    "Warehouses" -> 3.0f
                    "Coastal Village" -> 1.8f
                    else -> 4.0f
                }
                height = height * (1f - factor) + targetH * factor
            }
        }

        // River valley running diagonally
        val riverDist = kotlin.math.abs(x * 0.7f - z * 0.7f + 20f)
        if (riverDist < 16f && distFromCenter < maxRadius * 0.8f) {
            val dip = (1f - (riverDist / 16f)) * 4.0f
            height -= dip
        }

        return height.coerceAtLeast(0.1f)
    }

    private fun generateWorldStructures() {
        // 1. Military Base Structures
        addStructure(StructureType.HANGAR, Vec3(-140f, getHeight(-140f, -140f), -140f), 0f, Vec3(22f, 9f, 28f), 0.35f, 0.4f, 0.38f)
        addStructure(StructureType.HANGAR, Vec3(-100f, getHeight(-100f, -140f), -140f), 0f, Vec3(22f, 9f, 28f), 0.35f, 0.4f, 0.38f)
        addStructure(StructureType.RADAR_STATION, Vec3(-120f, getHeight(-120f, -100f), -100f), 45f, Vec3(14f, 16f, 14f), 0.4f, 0.42f, 0.45f)
        addStructure(StructureType.WATCHTOWER, Vec3(-80f, getHeight(-80f, -80f), -80f), 0f, Vec3(6f, 12f, 6f), 0.45f, 0.45f, 0.45f)
        addStructure(StructureType.WATCHTOWER, Vec3(-160f, getHeight(-160f, -160f), -160f), 0f, Vec3(6f, 12f, 6f), 0.45f, 0.45f, 0.45f)
        
        // Military Base Crates & Sandbags
        for (i in 0 until 12) {
            val cx = -140f + (i % 4) * 8f
            val cz = -120f + (i / 4) * 8f
            addStructure(StructureType.SHIPPING_CONTAINER, Vec3(cx, getHeight(cx, cz), cz), if (i % 2 == 0) 0f else 90f, Vec3(6f, 3.2f, 14f), 0.2f, 0.35f, 0.55f)
        }

        // 2. Pochinki City (Multi-story buildings & street avenues)
        val cityCenterX = 0f
        val cityCenterZ = 0f
        for (row in -2..2) {
            for (col in -2..2) {
                if (row == 0 && col == 0) continue // Town square
                val bx = cityCenterX + col * 26f
                val bz = cityCenterZ + row * 26f
                val isTall = (row + col) % 2 == 0
                val type = if (isTall) StructureType.BUILDING_TWO_STORY else StructureType.BUILDING_SINGLE
                val height = if (isTall) 11f else 6.5f
                val color = if (isTall) Triple(0.55f, 0.52f, 0.48f) else Triple(0.6f, 0.5f, 0.42f)
                addStructure(type, Vec3(bx, getHeight(bx, bz), bz), 0f, Vec3(14f, height, 14f), color.first, color.second, color.third)

                // Crate clusters in alleys
                val crateX = bx + 9f
                val crateZ = bz + 9f
                addStructure(StructureType.CRATE, Vec3(crateX, getHeight(crateX, crateZ), crateZ), 15f, Vec3(2.2f, 2.2f, 2.2f), 0.6f, 0.45f, 0.25f)
            }
        }

        // 3. Warehouse District
        for (i in 0 until 4) {
            val wx = 90f + (i % 2) * 36f
            val wz = 100f + (i / 2) * 36f
            addStructure(StructureType.WAREHOUSE, Vec3(wx, getHeight(wx, wz), wz), 0f, Vec3(24f, 8.5f, 18f), 0.45f, 0.48f, 0.52f)
        }

        // 4. Coastal Village (Rustic houses)
        for (i in 0 until 8) {
            val vx = 110f + (i % 3) * 22f + (sin(i * 1.5f) * 6f)
            val vz = -100f + (i / 3) * 24f
            addStructure(StructureType.BUILDING_SINGLE, Vec3(vx, getHeight(vx, vz), vz), i * 30f, Vec3(11f, 5.5f, 10f), 0.58f, 0.42f, 0.32f)
        }

        // 5. River Bridges
        val bridge1Pos = Vec3(-15f, getHeight(-15f, 15f), 15f)
        addStructure(StructureType.BRIDGE, bridge1Pos, 45f, Vec3(10f, 1.2f, 24f), 0.4f, 0.4f, 0.42f)

        // 6. Forest & Environment Trees
        for (i in 0 until 110) {
            val tx = ((sin(i * 99.3f) * 0.5f) * (worldSize * 0.75f))
            val tz = ((cos(i * 77.1f) * 0.5f) * (worldSize * 0.75f))
            val ty = getHeight(tx, tz)
            if (ty > 1.2f) { // Above water
                // Check not inside city buildings
                var insideCity = false
                if (Vec3(tx, 0f, tz).distance2D(Vec3(0f, 0f, 0f)) < 65f) insideCity = true
                if (!insideCity) {
                    addStructure(StructureType.TREE, Vec3(tx, ty, tz), (i * 37) % 360f, Vec3(4f, 8f + (i % 5), 4f), 0.18f, 0.42f, 0.16f)
                }
            }
        }
    }

    private fun addStructure(type: StructureType, pos: Vec3, rotY: Float, size: Vec3, r: Float, g: Float, b: Float) {
        val halfS = size.mul(0.5f)
        val aabb = AABB(
            min = Vec3(pos.x - halfS.x, pos.y, pos.z - halfS.z),
            max = Vec3(pos.x + halfS.x, pos.y + size.y, pos.z + halfS.z)
        )
        structures.add(
            WorldStructure(type, pos, rotY, size, aabb, r, g, b)
        )
    }

    /**
     * Resolves player/bot horizontal circle collision against buildings and crates.
     */
    fun resolveCollision(pos: Vec3, radius: Float): Vec3 {
        var resX = pos.x
        var resZ = pos.z

        for (s in structures) {
            // Trees have small trunk collision, skip full box collision
            if (s.type == StructureType.TREE) {
                val dx = resX - s.position.x
                val dz = resZ - s.position.z
                val dist = sqrt(dx * dx + dz * dz)
                val trunkRadius = 0.8f
                if (dist < radius + trunkRadius && dist > 0.0001f) {
                    val overlap = (radius + trunkRadius) - dist
                    resX += (dx / dist) * overlap
                    resZ += (dz / dist) * overlap
                }
                continue
            }

            // Check AABB expansion with radius
            val expandedMinX = s.aabb.min.x - radius
            val expandedMaxX = s.aabb.max.x + radius
            val expandedMinZ = s.aabb.min.z - radius
            val expandedMaxZ = s.aabb.max.z + radius

            if (resX in expandedMinX..expandedMaxX && resZ in expandedMinZ..expandedMaxZ) {
                // Inside collision zone, push out to nearest edge
                val dLeft = kotlin.math.abs(resX - expandedMinX)
                val dRight = kotlin.math.abs(expandedMaxX - resX)
                val dBottom = kotlin.math.abs(resZ - expandedMinZ)
                val dTop = kotlin.math.abs(expandedMaxZ - resZ)

                val minD = minOf(dLeft, dRight, dBottom, dTop)
                when (minD) {
                    dLeft -> resX = expandedMinX
                    dRight -> resX = expandedMaxX
                    dBottom -> resZ = expandedMinZ
                    dTop -> resZ = expandedMaxZ
                }
            }
        }

        // Clamp to island boundaries
        val bound = halfSize * 0.95f
        resX = resX.coerceIn(-bound, bound)
        resZ = resZ.coerceIn(-bound, bound)

        return Vec3(resX, pos.y, resZ)
    }

    fun hasLineOfSight(from: Vec3, to: Vec3): Boolean {
        val dir = to.sub(from).normalize()
        val dist = from.distanceTo(to)
        val ray = com.example.engine.math.Ray(from, dir)

        for (s in structures) {
            if (s.type == StructureType.TREE) continue
            val hitDist = s.aabb.intersectsRay(ray)
            if (hitDist != null && hitDist < dist) {
                return false
            }
        }
        return true
    }
}
