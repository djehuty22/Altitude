package com.example.altitude.ui.mountain

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class ZenAmbienceMode(val label: String) {
    OFF("Silencieux"),
    WIND("Vent d'altitude"),
    CAMPFIRE("Feu de camp"),
    BOTH("Vent & Feu de camp")
}

/**
 * Synthesizes gentle procedural ambient soundscapes (high-altitude wind & campfire crackle)
 * using Android's AudioTrack so no external audio assets are required.
 */
class ZenAmbientAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    @Volatile
    private var currentMode: ZenAmbienceMode = ZenAmbienceMode.OFF

    fun setMode(mode: ZenAmbienceMode) {
        if (mode == currentMode) return
        currentMode = mode
        if (mode == ZenAmbienceMode.OFF) {
            stop()
        } else if (playJob == null || playJob?.isActive != true) {
            start()
        }
    }

    fun stop() {
        currentMode = ZenAmbienceMode.OFF
        playJob?.cancel()
        playJob = null
    }

    private fun start() {
        playJob?.cancel()
        playJob = scope.launch {
            val sampleRate = 22050
            val minBufferBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            val chunkSamples = minBufferBytes / 2
            val buffer = ShortArray(chunkSamples)

            var windLow = 0f
            var windBand = 0f
            var fireRumble = 0f
            var crackleEnv = 0f
            var crackleTimer = 0
            var fadeGain = 0f
            var sampleCounter = 0L

            try {
                track.play()
                while (isActive && currentMode != ZenAmbienceMode.OFF) {
                    val mode = currentMode
                    val useWind = mode == ZenAmbienceMode.WIND || mode == ZenAmbienceMode.BOTH
                    val useFire = mode == ZenAmbienceMode.CAMPFIRE || mode == ZenAmbienceMode.BOTH

                    for (i in 0 until chunkSamples) {
                        val t = sampleCounter.toDouble() / sampleRate.toDouble()
                        sampleCounter++

                        // Smooth fade-in
                        if (fadeGain < 1f) {
                            fadeGain = (fadeGain + 0.00015f).coerceAtMost(1f)
                        }

                        var out = 0f

                        if (useWind) {
                            val white = Random.nextFloat() * 2f - 1f
                            // Low-pass / band-pass shaped wind noise
                            windLow = windLow * 0.965f + white * 0.035f
                            windBand = windBand * 0.88f + (windLow - windBand) * 0.12f
                            val gust = 0.45f +
                                0.35f * sin(2.0 * PI * 0.11 * t).toFloat() +
                                0.20f * sin(2.0 * PI * 0.27 * t + 1.1).toFloat()
                            out += (windLow * 0.65f + windBand * 0.55f) * gust * 0.55f
                        }

                        if (useFire) {
                            val white = Random.nextFloat() * 2f - 1f
                            // Warm low flame rumble
                            fireRumble = fireRumble * 0.985f + white * 0.015f

                            // Occasional crisp wood crackle
                            if (crackleTimer <= 0) {
                                if (Random.nextFloat() < 0.00055f) {
                                    crackleEnv = 0.45f + Random.nextFloat() * 0.55f
                                    crackleTimer = 180 + Random.nextInt(450)
                                }
                            } else {
                                crackleTimer--
                            }
                            crackleEnv *= 0.965f
                            val crackle = (Random.nextFloat() * 2f - 1f) * crackleEnv * 0.42f
                            out += fireRumble * 1.15f + crackle
                        }

                        val scaled = (out * fadeGain * 14000f)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = scaled.toShort()
                    }

                    track.write(buffer, 0, chunkSamples)
                }
            } catch (_: Exception) {
                // Ignore audio hardware interruptions
            } finally {
                try {
                    track.pause()
                    track.flush()
                    track.release()
                } catch (_: Exception) {}
            }
        }
    }
}
