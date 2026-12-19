package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

class GameAudioEngine {
    private val sampleRate = 22050
    private val executor = Executors.newFixedThreadPool(4)
    var isMuted: Boolean = false
    var sfxVolume: Float = 0.85f

    // Pre-generated PCM sound buffers
    private var pcmM4: ShortArray? = null
    private var pcmAWM: ShortArray? = null
    private var pcmShotgun: ShortArray? = null
    private var pcmSMG: ShortArray? = null
    private var pcmPistol: ShortArray? = null
    private var pcmReload: ShortArray? = null
    private var pcmHitmarker: ShortArray? = null
    private var pcmHeadshot: ShortArray? = null
    private var pcmExplosion: ShortArray? = null
    private var pcmZoneAlarm: ShortArray? = null

    fun init() {
        executor.execute {
            pcmM4 = generateGunshot(durationMs = 120, freqStart = 380f, freqEnd = 80f, noiseFactor = 0.65f)
            pcmAWM = generateGunshot(durationMs = 280, freqStart = 240f, freqEnd = 45f, noiseFactor = 0.8f)
            pcmShotgun = generateGunshot(durationMs = 220, freqStart = 300f, freqEnd = 55f, noiseFactor = 0.9f)
            pcmSMG = generateGunshot(durationMs = 90, freqStart = 450f, freqEnd = 120f, noiseFactor = 0.55f)
            pcmPistol = generateGunshot(durationMs = 110, freqStart = 400f, freqEnd = 110f, noiseFactor = 0.5f)
            pcmReload = generateReload()
            pcmHitmarker = generateTone(freq = 1800f, durationMs = 45)
            pcmHeadshot = generateChime(freq1 = 1200f, freq2 = 2400f, durationMs = 140)
            pcmExplosion = generateExplosion(durationMs = 600)
            pcmZoneAlarm = generateTone(freq = 440f, durationMs = 180)
        }
    }

    private fun generateGunshot(durationMs: Int, freqStart: Float, freqEnd: Float, noiseFactor: Float): ShortArray {
        val numSamples = (sampleRate * (durationMs / 1000f)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toFloat() / numSamples
            val decay = (1f - t) * (1f - t)
            val currentFreq = freqStart + (freqEnd - freqStart) * t
            val tone = sin(2.0 * PI * currentFreq * i / sampleRate).toFloat()
            val noise = (Math.random() * 2.0 - 1.0).toFloat()
            val sample = (tone * (1f - noiseFactor) + noise * noiseFactor) * decay
            buffer[i] = (sample * Short.MAX_VALUE * 0.9f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun generateExplosion(durationMs: Int): ShortArray {
        val numSamples = (sampleRate * (durationMs / 1000f)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toFloat() / numSamples
            val decay = (1f - t) * (1f - t)
            val bass = sin(2.0 * PI * 65.0 * i / sampleRate).toFloat() * 0.4f
            val rumble = (Math.random() * 2.0 - 1.0).toFloat() * 0.6f
            val sample = (bass + rumble) * decay
            buffer[i] = (sample * Short.MAX_VALUE * 0.95f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun generateReload(): ShortArray {
        val numSamples = (sampleRate * 0.35f).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toFloat() / numSamples
            // Two sharp mechanical clicks
            val click1 = if (t in 0.1f..0.2f) (Math.random() * 2.0 - 1.0).toFloat() * (1f - (t - 0.1f) * 10f) else 0f
            val click2 = if (t in 0.6f..0.75f) (Math.random() * 2.0 - 1.0).toFloat() * (1f - (t - 0.6f) * 6.6f) else 0f
            val sample = (click1 + click2) * 0.6f
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun generateTone(freq: Float, durationMs: Int): ShortArray {
        val numSamples = (sampleRate * (durationMs / 1000f)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toFloat() / numSamples
            val decay = 1f - t
            val sample = sin(2.0 * PI * freq * i / sampleRate).toFloat() * decay
            buffer[i] = (sample * Short.MAX_VALUE * 0.7f).toInt().toShort()
        }
        return buffer
    }

    private fun generateChime(freq1: Float, freq2: Float, durationMs: Int): ShortArray {
        val numSamples = (sampleRate * (durationMs / 1000f)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toFloat() / numSamples
            val decay = (1f - t) * (1f - t)
            val s1 = sin(2.0 * PI * freq1 * i / sampleRate).toFloat() * 0.5f
            val s2 = sin(2.0 * PI * freq2 * i / sampleRate).toFloat() * 0.5f
            val sample = (s1 + s2) * decay
            buffer[i] = (sample * Short.MAX_VALUE * 0.8f).toInt().toShort()
        }
        return buffer
    }

    fun playSound(buffer: ShortArray?) {
        if (isMuted || buffer == null) return
        executor.execute {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.setVolume(sfxVolume)
                track.write(buffer, 0, buffer.size)
                track.play()
                // Sleep until finished playing then release
                val durationMs = (buffer.size * 1000L / sampleRate) + 50L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            } catch (e: Exception) {
                // Silently ignore audio track contention
            }
        }
    }

    fun playM4() = playSound(pcmM4)
    fun playAWM() = playSound(pcmAWM)
    fun playShotgun() = playSound(pcmShotgun)
    fun playSMG() = playSound(pcmSMG)
    fun playPistol() = playSound(pcmPistol)
    fun playReload() = playSound(pcmReload)
    fun playHitmarker() = playSound(pcmHitmarker)
    fun playHeadshot() = playSound(pcmHeadshot)
    fun playExplosion() = playSound(pcmExplosion)
    fun playZoneAlarm() = playSound(pcmZoneAlarm)

    fun release() {
        executor.shutdown()
    }
}
