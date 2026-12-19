package com.example.engine.graphics

import com.example.engine.math.Mat4
import com.example.engine.math.Vec3
import java.util.concurrent.CopyOnWriteArrayList

class Particle(
    var position: Vec3,
    var velocity: Vec3,
    var colorR: Float,
    var colorG: Float,
    var colorB: Float,
    var colorA: Float,
    var size: Float,
    var life: Float,
    val maxLife: Float
) {
    val isAlive: Boolean get() = life > 0f

    fun update(dt: Float) {
        life -= dt
        position = position.add(velocity.mul(dt))
        // Fade alpha with life
        val progress = (life / maxLife).coerceIn(0f, 1f)
        colorA = progress
    }
}

class ParticleSystem {
    private val particles = CopyOnWriteArrayList<Particle>()
    private var quadMesh: Mesh? = null

    fun init() {
        if (quadMesh == null) {
            quadMesh = MeshGenerator.createBox(1f, 1f, 1f, 1f, 1f, 1f, 1f)
        }
    }

    fun emitMuzzleFlash(pos: Vec3, dir: Vec3) {
        val count = 6
        for (i in 0 until count) {
            val spread = Vec3(
                (Math.random() - 0.5).toFloat() * 1.5f,
                (Math.random() - 0.5).toFloat() * 1.5f,
                (Math.random() - 0.5).toFloat() * 1.5f
            )
            val vel = dir.mul(8f).add(spread)
            particles.add(
                Particle(
                    position = Vec3(pos.x, pos.y, pos.z),
                    velocity = vel,
                    colorR = 1.0f,
                    colorG = 0.8f,
                    colorB = 0.2f,
                    colorA = 1.0f,
                    size = 0.15f + (Math.random().toFloat() * 0.1f),
                    life = 0.08f,
                    maxLife = 0.08f
                )
            )
        }
    }

    fun emitSparks(pos: Vec3, count: Int = 8) {
        for (i in 0 until count) {
            val vel = Vec3(
                (Math.random() - 0.5).toFloat() * 6f,
                (Math.random().toFloat() * 5f) + 1f,
                (Math.random() - 0.5).toFloat() * 6f
            )
            particles.add(
                Particle(
                    position = Vec3(pos.x, pos.y, pos.z),
                    velocity = vel,
                    colorR = 1.0f,
                    colorG = 0.6f + (Math.random().toFloat() * 0.3f),
                    colorB = 0.1f,
                    colorA = 1.0f,
                    size = 0.08f,
                    life = 0.35f,
                    maxLife = 0.35f
                )
            )
        }
    }

    fun emitExplosion(pos: Vec3) {
        // Core fireball
        for (i in 0 until 24) {
            val vel = Vec3(
                (Math.random() - 0.5).toFloat() * 14f,
                (Math.random().toFloat() * 12f) + 2f,
                (Math.random() - 0.5).toFloat() * 14f
            )
            particles.add(
                Particle(
                    position = Vec3(pos.x, pos.y, pos.z),
                    velocity = vel,
                    colorR = 1.0f,
                    colorG = 0.4f + (Math.random().toFloat() * 0.4f),
                    colorB = 0.05f,
                    colorA = 1.0f,
                    size = 0.6f + (Math.random().toFloat() * 0.5f),
                    life = 0.6f,
                    maxLife = 0.6f
                )
            )
        }
        // Smoke plume
        for (i in 0 until 18) {
            val vel = Vec3(
                (Math.random() - 0.5).toFloat() * 4f,
                (Math.random().toFloat() * 6f) + 3f,
                (Math.random() - 0.5).toFloat() * 4f
            )
            val shade = 0.2f + (Math.random().toFloat() * 0.2f)
            particles.add(
                Particle(
                    position = Vec3(pos.x, pos.y, pos.z),
                    velocity = vel,
                    colorR = shade,
                    colorG = shade,
                    colorB = shade,
                    colorA = 0.8f,
                    size = 0.8f + (Math.random().toFloat() * 0.6f),
                    life = 1.2f,
                    maxLife = 1.2f
                )
            )
        }
    }

    fun emitAirdropSmoke(pos: Vec3) {
        val vel = Vec3(
            (Math.random() - 0.5).toFloat() * 1.5f,
            (Math.random().toFloat() * 4f) + 2.5f,
            (Math.random() - 0.5).toFloat() * 1.5f
        )
        particles.add(
            Particle(
                position = Vec3(pos.x + (Math.random() - 0.5).toFloat() * 0.4f, pos.y, pos.z + (Math.random() - 0.5).toFloat() * 0.4f),
                velocity = vel,
                colorR = 0.95f,
                colorG = 0.15f,
                colorB = 0.15f,
                colorA = 0.9f,
                size = 0.45f,
                life = 1.8f,
                maxLife = 1.8f
            )
        )
    }

    fun update(dt: Float) {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.update(dt)
            if (!p.isAlive) {
                particles.remove(p)
            }
        }
    }

    fun render(shader: Shader, viewProj: Mat4) {
        val mesh = quadMesh ?: return
        for (p in particles) {
            val model = Mat4()
                .translate(p.position.x, p.position.y, p.position.z)
                .scale(p.size, p.size, p.size)
            val mvp = Mat4.multiply(viewProj, model)

            android.opengl.GLES20.glUniformMatrix4fv(shader.getUniformLocation("u_MVPMatrix"), 1, false, mvp.data, 0)
            android.opengl.GLES20.glUniformMatrix4fv(shader.getUniformLocation("u_ModelMatrix"), 1, false, model.data, 0)
            android.opengl.GLES20.glUniform4f(
                shader.getUniformLocation("u_Tint"),
                p.colorR, p.colorG, p.colorB, p.colorA
            )
            mesh.draw(shader)
        }
    }
}
