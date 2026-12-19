package com.example.game.world

import com.example.engine.math.Vec3
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class ZonePhaseState {
    WAITING,
    SHRINKING
}

class SafeZone {
    var phase: Int = 1
        private set
    var state: ZonePhaseState = ZonePhaseState.WAITING
        private set

    var currentCenterX: Float = 0f
    var currentCenterZ: Float = 0f
    var currentRadius: Float = 220f

    var nextCenterX: Float = 0f
    var nextCenterZ: Float = 0f
    var nextRadius: Float = 140f

    private var startShrinkRadius: Float = 220f
    private var startShrinkCenterX: Float = 0f
    private var startShrinkCenterZ: Float = 0f

    var timer: Float = 45f // Countdown until next event
    var phaseDuration: Float = 45f

    val damagePerSecond: Float
        get() = when (phase) {
            1 -> 1.5f
            2 -> 3.5f
            3 -> 7.0f
            4 -> 12.0f
            else -> 20.0f
        }

    init {
        initNextZone()
    }

    private fun initNextZone() {
        // Next center is randomly shifted inside current circle
        val angle = (Math.random() * 2.0 * Math.PI).toFloat()
        val maxOffset = (currentRadius - nextRadius) * 0.7f
        val offset = (Math.random().toFloat() * maxOffset).coerceAtLeast(0f)

        nextCenterX = currentCenterX + cos(angle) * offset
        nextCenterZ = currentCenterZ + sin(angle) * offset
    }

    fun update(dt: Float) {
        timer -= dt

        if (state == ZonePhaseState.WAITING) {
            if (timer <= 0f) {
                // Begin shrinking
                state = ZonePhaseState.SHRINKING
                startShrinkRadius = currentRadius
                startShrinkCenterX = currentCenterX
                startShrinkCenterZ = currentCenterZ
                phaseDuration = when (phase) {
                    1 -> 35f
                    2 -> 28f
                    3 -> 22f
                    else -> 18f
                }
                timer = phaseDuration
            }
        } else if (state == ZonePhaseState.SHRINKING) {
            val progress = (1f - (timer / phaseDuration)).coerceIn(0f, 1f)
            currentRadius = startShrinkRadius + (nextRadius - startShrinkRadius) * progress
            currentCenterX = startShrinkCenterX + (nextCenterX - startShrinkCenterX) * progress
            currentCenterZ = startShrinkCenterZ + (nextCenterZ - startShrinkCenterZ) * progress

            if (timer <= 0f) {
                // Shrink complete, start next phase waiting
                phase++
                state = ZonePhaseState.WAITING
                currentRadius = nextRadius
                currentCenterX = nextCenterX
                currentCenterZ = nextCenterZ

                nextRadius = when (phase) {
                    2 -> 80f
                    3 -> 40f
                    4 -> 18f
                    5 -> 4f
                    else -> 0f
                }

                phaseDuration = when (phase) {
                    2 -> 40f
                    3 -> 30f
                    4 -> 20f
                    else -> 15f
                }
                timer = phaseDuration
                initNextZone()
            }
        }
    }

    fun isInsideSafeZone(pos: Vec3): Boolean {
        val dx = pos.x - currentCenterX
        val dz = pos.z - currentCenterZ
        return (dx * dx + dz * dz) <= (currentRadius * currentRadius)
    }

    fun getDistanceOutsideZone(pos: Vec3): Float {
        val dx = pos.x - currentCenterX
        val dz = pos.z - currentCenterZ
        val dist = sqrt(dx * dx + dz * dz)
        return (dist - currentRadius).coerceAtLeast(0f)
    }
}
