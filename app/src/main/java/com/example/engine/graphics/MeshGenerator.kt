package com.example.engine.graphics

import com.example.engine.math.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object MeshGenerator {

    /**
     * Creates a box mesh centered at origin with size dx, dy, dz and given RGBA color.
     */
    fun createBox(dx: Float, dy: Float, dz: Float, r: Float, g: Float, b: Float, a: Float = 1f): Mesh {
        val hx = dx / 2f
        val hy = dy / 2f
        val hz = dz / 2f

        // 6 faces * 4 vertices = 24 vertices
        // Each vertex: pos(3), normal(3), color(4) = 10 floats
        val vertices = floatArrayOf(
            // Front face (Z+)
            -hx, -hy,  hz,   0f, 0f, 1f,   r, g, b, a,
             hx, -hy,  hz,   0f, 0f, 1f,   r, g, b, a,
             hx,  hy,  hz,   0f, 0f, 1f,   r, g, b, a,
            -hx,  hy,  hz,   0f, 0f, 1f,   r, g, b, a,

            // Back face (Z-)
             hx, -hy, -hz,   0f, 0f, -1f,  r * 0.85f, g * 0.85f, b * 0.85f, a,
            -hx, -hy, -hz,   0f, 0f, -1f,  r * 0.85f, g * 0.85f, b * 0.85f, a,
            -hx,  hy, -hz,   0f, 0f, -1f,  r * 0.85f, g * 0.85f, b * 0.85f, a,
             hx,  hy, -hz,   0f, 0f, -1f,  r * 0.85f, g * 0.85f, b * 0.85f, a,

            // Top face (Y+)
            -hx,  hy,  hz,   0f, 1f, 0f,   r * 1.15f, g * 1.15f, b * 1.15f, a,
             hx,  hy,  hz,   0f, 1f, 0f,   r * 1.15f, g * 1.15f, b * 1.15f, a,
             hx,  hy, -hz,   0f, 1f, 0f,   r * 1.15f, g * 1.15f, b * 1.15f, a,
            -hx,  hy, -hz,   0f, 1f, 0f,   r * 1.15f, g * 1.15f, b * 1.15f, a,

            // Bottom face (Y-)
            -hx, -hy, -hz,   0f, -1f, 0f,  r * 0.6f, g * 0.6f, b * 0.6f, a,
             hx, -hy, -hz,   0f, -1f, 0f,  r * 0.6f, g * 0.6f, b * 0.6f, a,
             hx, -hy,  hz,   0f, -1f, 0f,  r * 0.6f, g * 0.6f, b * 0.6f, a,
            -hx, -hy,  hz,   0f, -1f, 0f,  r * 0.6f, g * 0.6f, b * 0.6f, a,

            // Right face (X+)
             hx, -hy,  hz,   1f, 0f, 0f,   r * 0.95f, g * 0.95f, b * 0.95f, a,
             hx, -hy, -hz,   1f, 0f, 0f,   r * 0.95f, g * 0.95f, b * 0.95f, a,
             hx,  hy, -hz,   1f, 0f, 0f,   r * 0.95f, g * 0.95f, b * 0.95f, a,
             hx,  hy,  hz,   1f, 0f, 0f,   r * 0.95f, g * 0.95f, b * 0.95f, a,

            // Left face (X-)
            -hx, -hy, -hz,  -1f, 0f, 0f,   r * 0.75f, g * 0.75f, b * 0.75f, a,
            -hx, -hy,  hz,  -1f, 0f, 0f,   r * 0.75f, g * 0.75f, b * 0.75f, a,
            -hx,  hy,  hz,  -1f, 0f, 0f,   r * 0.75f, g * 0.75f, b * 0.75f, a,
            -hx,  hy, -hz,  -1f, 0f, 0f,   r * 0.75f, g * 0.75f, b * 0.75f, a
        )

        val indices = shortArrayOf(
             0,  1,  2,   0,  2,  3,
             4,  5,  6,   4,  6,  7,
             8,  9, 10,   8, 10, 11,
            12, 13, 14,  12, 14, 15,
            16, 17, 18,  16, 18, 19,
            20, 21, 22,  20, 22, 23
        )

        return Mesh(
            vertexBuffer = Mesh.createDirectFloatBuffer(vertices),
            indexBuffer = Mesh.createDirectShortBuffer(indices),
            vertexCount = 24,
            indexCount = 36
        )
    }

    /**
     * Creates a cylinder aligned along Y axis.
     */
    fun createCylinder(radius: Float, height: Float, segments: Int, r: Float, g: Float, b: Float, a: Float = 1f): Mesh {
        val halfH = height / 2f
        val vertList = mutableListOf<Float>()
        val indList = mutableListOf<Short>()

        // Side vertices
        for (i in 0..segments) {
            val angle = (i * 2.0 * PI / segments).toFloat()
            val x = cos(angle) * radius
            val z = sin(angle) * radius
            val nx = cos(angle)
            val nz = sin(angle)

            // Bottom vertex
            vertList.addAll(listOf(x, -halfH, z, nx, 0f, nz, r, g, b, a))
            // Top vertex
            vertList.addAll(listOf(x, halfH, z, nx, 0f, nz, r * 1.1f, g * 1.1f, b * 1.1f, a))
        }

        for (i in 0 until segments) {
            val b0 = (i * 2).toShort()
            val t0 = (i * 2 + 1).toShort()
            val b1 = ((i + 1) * 2).toShort()
            val t1 = ((i + 1) * 2 + 1).toShort()

            indList.addAll(listOf(b0, b1, t0))
            indList.addAll(listOf(b1, t1, t0))
        }

        return Mesh(
            vertexBuffer = Mesh.createDirectFloatBuffer(vertList.toFloatArray()),
            indexBuffer = Mesh.createDirectShortBuffer(indList.toShortArray()),
            vertexCount = vertList.size / 10,
            indexCount = indList.size
        )
    }

    /**
     * Creates a cone / pyramid for trees or roofs.
     */
    fun createCone(radius: Float, height: Float, segments: Int, r: Float, g: Float, b: Float, a: Float = 1f): Mesh {
        val vertList = mutableListOf<Float>()
        val indList = mutableListOf<Short>()

        // Tip vertex at 0
        vertList.addAll(listOf(0f, height, 0f, 0f, 1f, 0f, r * 1.2f, g * 1.2f, b * 1.2f, a))

        for (i in 0..segments) {
            val angle = (i * 2.0 * PI / segments).toFloat()
            val x = cos(angle) * radius
            val z = sin(angle) * radius
            vertList.addAll(listOf(x, 0f, z, x / radius, 0.4f, z / radius, r, g, b, a))
        }

        for (i in 1..segments) {
            indList.add(0)
            indList.add(i.toShort())
            indList.add((i + 1).toShort())
        }

        return Mesh(
            vertexBuffer = Mesh.createDirectFloatBuffer(vertList.toFloatArray()),
            indexBuffer = Mesh.createDirectShortBuffer(indList.toShortArray()),
            vertexCount = vertList.size / 10,
            indexCount = indList.size
        )
    }

    /**
     * Creates a semi-sphere canopy dome for parachute.
     */
    fun createParachuteDome(radius: Float, rings: Int = 8, sectors: Int = 12): Mesh {
        val vertList = mutableListOf<Float>()
        val indList = mutableListOf<Short>()

        for (r in 0..rings) {
            val phi = (r * (PI / 2.0) / rings).toFloat()
            val y = cos(phi) * radius
            val ringRadius = sin(phi) * radius

            for (s in 0..sectors) {
                val theta = (s * 2.0 * PI / sectors).toFloat()
                val x = cos(theta) * ringRadius
                val z = sin(theta) * ringRadius
                val nx = x / radius
                val ny = y / radius
                val nz = z / radius

                // Alternating tactical orange and white stripes
                val isStripe = (s % 3 == 0)
                val cr = if (isStripe) 0.95f else 0.85f
                val cg = if (isStripe) 0.35f else 0.85f
                val cb = if (isStripe) 0.1f else 0.85f

                vertList.addAll(listOf(x, y, z, nx, ny, nz, cr, cg, cb, 0.95f))
            }
        }

        for (r in 0 until rings) {
            for (s in 0 until sectors) {
                val first = (r * (sectors + 1) + s).toShort()
                val second = (first + sectors + 1).toShort()

                indList.add(first)
                indList.add(second)
                indList.add((first + 1).toShort())

                indList.add(second)
                indList.add((second + 1).toShort())
                indList.add((first + 1).toShort())
            }
        }

        return Mesh(
            vertexBuffer = Mesh.createDirectFloatBuffer(vertList.toFloatArray()),
            indexBuffer = Mesh.createDirectShortBuffer(indList.toShortArray()),
            vertexCount = vertList.size / 10,
            indexCount = indList.size
        )
    }

    /**
     * Creates the shrinking Safe Zone (Blue Zone) cylindrical forcefield wall.
     */
    fun createZoneCylinder(radius: Float, height: Float = 120f, segments: Int = 40): Mesh {
        val vertList = mutableListOf<Float>()
        val indList = mutableListOf<Short>()

        for (i in 0..segments) {
            val angle = (i * 2.0 * PI / segments).toFloat()
            val x = cos(angle) * radius
            val z = sin(angle) * radius

            // Bottom vertex (brighter cyan/blue electric energy)
            vertList.addAll(listOf(x, -5f, z, 0f, 1f, 0f, 0.1f, 0.6f, 1.0f, 0.45f))
            // Top vertex (fades out at top)
            vertList.addAll(listOf(x, height, z, 0f, 1f, 0f, 0.05f, 0.4f, 0.9f, 0.15f))
        }

        for (i in 0 until segments) {
            val b0 = (i * 2).toShort()
            val t0 = (i * 2 + 1).toShort()
            val b1 = ((i + 1) * 2).toShort()
            val t1 = ((i + 1) * 2 + 1).toShort()

            indList.addAll(listOf(b0, b1, t0))
            indList.addAll(listOf(b1, t1, t0))
        }

        return Mesh(
            vertexBuffer = Mesh.createDirectFloatBuffer(vertList.toFloatArray()),
            indexBuffer = Mesh.createDirectShortBuffer(indList.toShortArray()),
            vertexCount = vertList.size / 10,
            indexCount = indList.size
        )
    }

    /**
     * Builds the island terrain mesh from a height function.
     */
    fun createTerrainMesh(
        gridSize: Int,
        worldSize: Float,
        heightFunc: (Float, Float) -> Float
    ): Mesh {
        val step = worldSize / (gridSize - 1)
        val halfSize = worldSize / 2f
        val vertList = mutableListOf<Float>()
        val indList = mutableListOf<Short>()

        val heights = Array(gridSize) { x ->
            FloatArray(gridSize) { z ->
                val wx = x * step - halfSize
                val wz = z * step - halfSize
                heightFunc(wx, wz)
            }
        }

        for (gx in 0 until gridSize) {
            for (gz in 0 until gridSize) {
                val wx = gx * step - halfSize
                val wz = gz * step - halfSize
                val wy = heights[gx][gz]

                // Normal computation from neighbors
                val hl = if (gx > 0) heights[gx - 1][gz] else wy
                val hr = if (gx < gridSize - 1) heights[gx + 1][gz] else wy
                val hd = if (gz > 0) heights[gx][gz - 1] else wy
                val hu = if (gz < gridSize - 1) heights[gx][gz + 1] else wy

                val norm = Vec3(hl - hr, 2f * step, hd - hu).normalize()

                // Terrain color based on altitude:
                // Sand beach <= 1.2f, Grass green 1.2f..12f, Mountain rock > 12f
                val (r, g, b) = when {
                    wy < 1.2f -> Triple(0.76f, 0.70f, 0.50f) // Sand beach
                    wy < 12.0f -> {
                        // Blend grass
                        val t = (wy - 1.2f) / 10.8f
                        Triple(0.25f + t * 0.1f, 0.48f - t * 0.1f, 0.22f)
                    }
                    else -> Triple(0.42f, 0.40f, 0.38f) // Dark mountain rock
                }

                vertList.addAll(listOf(wx, wy, wz, norm.x, norm.y, norm.z, r, g, b, 1f))
            }
        }

        for (gx in 0 until gridSize - 1) {
            for (gz in 0 until gridSize - 1) {
                val i0 = (gx * gridSize + gz).toShort()
                val i1 = ((gx + 1) * gridSize + gz).toShort()
                val i2 = (gx * gridSize + (gz + 1)).toShort()
                val i3 = ((gx + 1) * gridSize + (gz + 1)).toShort()

                indList.addAll(listOf(i0, i1, i2))
                indList.addAll(listOf(i2, i1, i3))
            }
        }

        return Mesh(
            vertexBuffer = Mesh.createDirectFloatBuffer(vertList.toFloatArray()),
            indexBuffer = Mesh.createDirectShortBuffer(indList.toShortArray()),
            vertexCount = vertList.size / 10,
            indexCount = indList.size
        )
    }

    /**
     * Builds water plane mesh.
     */
    fun createWaterMesh(size: Float): Mesh {
        val hs = size / 2f
        val vertices = floatArrayOf(
            -hs, 0.15f, -hs,  0f, 1f, 0f,  0.15f, 0.45f, 0.75f, 0.75f,
             hs, 0.15f, -hs,  0f, 1f, 0f,  0.15f, 0.45f, 0.75f, 0.75f,
             hs, 0.15f,  hs,  0f, 1f, 0f,  0.15f, 0.45f, 0.75f, 0.75f,
            -hs, 0.15f,  hs,  0f, 1f, 0f,  0.15f, 0.45f, 0.75f, 0.75f
        )
        val indices = shortArrayOf(0, 1, 2, 0, 2, 3)

        return Mesh(
            vertexBuffer = Mesh.createDirectFloatBuffer(vertices),
            indexBuffer = Mesh.createDirectShortBuffer(indices),
            vertexCount = 4,
            indexCount = 6
        )
    }
}
