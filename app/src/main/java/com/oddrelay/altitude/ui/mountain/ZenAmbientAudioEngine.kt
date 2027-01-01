package com.oddrelay.altitude.ui.mountain

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class ZenAmbienceMode(val label: String) {
    OFF("Silencieux"),
    WIND("Vent d'altitude"),
    CAMPFIRE("Feu de camp"),
    BOTH("Vent & Feu de camp"),
    RIVER("Ruisseau"),
    CRICKETS("Nuit de grillons"),
    BIRDS("Oiseaux du matin"),
    THUNDER("Orage lointain")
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
            val sampleRate = 44100
            val minBufferBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufferBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            val chunkSamples = (minBufferBytes / 2) and 1.inv() // paires gauche/droite
            val buffer = ShortArray(chunkSamples)
            val sound = AmbientSynth(sampleRate)
            var fadeGain = 0f

            try {
                track.play()
                while (isActive && currentMode != ZenAmbienceMode.OFF) {
                    val mode = currentMode
                    for (i in 0 until chunkSamples step 2) {
                        fadeGain = (fadeGain + 0.00002f).coerceAtMost(1f) // fondu d'environ 1 s
                        sound.next(mode)
                        buffer[i] = (tanh(sound.left * fadeGain) * 30000f).toInt().toShort()
                        buffer[i + 1] = (tanh(sound.right * fadeGain) * 30000f).toInt().toShort()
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

/** Ambiances générées en direct, en stéréo. */
private class AmbientSynth(private val sampleRate: Int) {
    var left = 0f
    var right = 0f

    private val windLow = FloatArray(2)
    private val windBand = FloatArray(2)
    private val windFreq = floatArrayOf(380f, 520f)
    private var gust = 0.5f
    private var gustTarget = 0.5f
    private var clock = 0

    // Feu
    private var flutter = 0.3f
    private var flutterTarget = 0.3f
    private var low1 = 0f
    private var low2 = 0f
    private var drift = 0f
    private var crack = 0f
    private var wood = 0f
    private var woodPhase = 0f
    private var woodStep = 0f
    private var crackPan = 0.5f
    private var echoes = 0
    private var echoWait = 0

    // Gouttes du ruisseau et notes d'oiseaux
    private val age = IntArray(VOICES) { 1 }
    private val life = IntArray(VOICES) { 1 }
    private val phase = FloatArray(VOICES)
    private val step = FloatArray(VOICES)
    private val sweep = FloatArray(VOICES)
    private val level = FloatArray(VOICES)
    private val pan = FloatArray(VOICES)
    private var nextVoice = 0
    private var notes = 0
    private var noteWait = 0
    private var birdPan = 0.5f
    private var birdHz = 3000f

    // Orage
    private var thunderAge = 0
    private var rumble = 0f
    private var rumbleSlow = 0f

    private fun noise() = Random.nextFloat() * 2f - 1f
    private fun chance(perSecond: Float) = Random.nextFloat() < perSecond / sampleRate

    fun next(mode: ZenAmbienceMode) {
        left = 0f
        right = 0f
        clock++
        when (mode) {
            ZenAmbienceMode.WIND -> wind()
            ZenAmbienceMode.CAMPFIRE -> fire()
            ZenAmbienceMode.BOTH -> { wind(); fire() }
            ZenAmbienceMode.RIVER -> river()
            ZenAmbienceMode.CRICKETS -> crickets()
            ZenAmbienceMode.BIRDS -> birds()
            ZenAmbienceMode.THUNDER -> thunder()
            ZenAmbienceMode.OFF -> {}
        }
    }

    private fun add(value: Float, position: Float = 0.5f) {
        left += value * 2f * (1f - position)
        right += value * 2f * position
    }

    private fun wind() {
        if (clock % (sampleRate * 2) == 0) gustTarget = 0.2f + Random.nextFloat() * 0.8f
        gust += (gustTarget - gust) * 0.00002f
        for (ch in 0..1) {
            val f = 6.2831855f * windFreq[ch] * (0.6f + gust) / sampleRate
            windLow[ch] += f * windBand[ch]
            val high = noise() - windLow[ch] - 0.55f * windBand[ch]
            windBand[ch] += f * high
            val v = (windBand[ch] * 0.5f + windLow[ch] * 0.6f) * (0.25f + gust * gust) * 0.55f
            if (ch == 0) left += v else right += v
        }
    }

    /** Flammes qui ondulent, claquements secs et résonance du bois. */
    private fun fire() {
        if (clock % (sampleRate / 11) == 0) Random.nextFloat().let { flutterTarget = it * it }
        flutter += (flutterTarget - flutter) * 0.0015f
        low1 += (noise() - low1) * 0.03f
        low2 += (low1 - low2) * 0.03f
        drift += (low2 - drift) * 0.003f
        add((low2 - drift) * (0.4f + flutter) * 2.2f)

        var snap = 0f
        if (chance(1.8f)) {
            val r = Random.nextFloat()
            snap = 0.06f + r * r * r * 0.9f
            if (snap > 0.35f) echoes = 2 + Random.nextInt(4)
        }
        if (echoes > 0 && --echoWait <= 0) {
            snap = 0.05f + Random.nextFloat() * 0.2f
            echoes--
            echoWait = sampleRate / 60 + Random.nextInt(sampleRate / 10)
        }
        if (snap > 0f) {
            crack = snap
            crackPan = 0.3f + Random.nextFloat() * 0.4f
            wood = snap * 0.35f
            woodStep = 6.2831855f * (180f + Random.nextFloat() * 500f) / sampleRate
        }
        crack *= 0.96f
        wood *= 0.996f
        woodPhase += woodStep
        add(noise() * crack * 0.8f + sin(woodPhase) * wood, crackPan)
    }

    private fun note(hz: Float, endHz: Float, seconds: Float, volume: Float, position: Float) {
        val v = nextVoice
        nextVoice = (nextVoice + 1) % VOICES
        age[v] = 0
        life[v] = (seconds * sampleRate).toInt()
        phase[v] = 0f
        step[v] = 6.2831855f * hz / sampleRate
        sweep[v] = 6.2831855f * (endHz - hz) / sampleRate / life[v]
        level[v] = volume
        pan[v] = position
    }

    private fun playNotes() {
        for (v in 0 until VOICES) {
            if (age[v] >= life[v]) continue
            val shape = sin(3.1415927f * age[v] / life[v])
            age[v]++
            step[v] += sweep[v]
            phase[v] += step[v]
            add(sin(phase[v]) * shape * shape * level[v], pan[v])
        }
    }

    private fun river() {
        low1 += (noise() - low1) * 0.12f
        drift += (low1 - drift) * 0.02f
        add((low1 - drift) * 0.22f)
        if (chance(45f)) {
            val hz = 350f + Random.nextFloat() * 900f
            note(hz, hz * (1.3f + Random.nextFloat() * 0.6f), 0.015f + Random.nextFloat() * 0.05f,
                0.02f + Random.nextFloat() * 0.07f, Random.nextFloat())
        }
        playNotes()
    }

    private fun birds() {
        if (notes == 0 && chance(0.8f)) {
            notes = 2 + Random.nextInt(5)
            birdHz = 2200f + Random.nextFloat() * 2000f
            birdPan = 0.15f + Random.nextFloat() * 0.7f
        }
        if (notes > 0 && --noteWait <= 0) {
            note(birdHz, birdHz * (0.75f + Random.nextFloat() * 0.6f),
                0.05f + Random.nextFloat() * 0.1f, 0.12f, birdPan)
            notes--
            noteWait = sampleRate / 7
        }
        playNotes()
    }

    private fun cricket(period: Float, hz: Float, volume: Float, position: Float) {
        val t = clock.toDouble() / sampleRate
        val inChirp = (t % period).toFloat()
        if (inChirp > 0.2f) return
        val pulse = sin(3.1415927f * ((inChirp * 20f) % 1f))
        add(sin(6.283185307 * hz * t).toFloat() * pulse * pulse * volume, position)
    }

    private fun crickets() {
        cricket(0.63f, 4300f, 0.07f, 0.25f)
        cricket(0.89f, 3900f, 0.05f, 0.75f)
        cricket(1.31f, 4700f, 0.025f, 0.5f)
    }

    private fun thunder() {
        wind()
        left *= 0.35f
        right *= 0.35f
        if (thunderAge == 0 && (clock == sampleRate || chance(0.09f))) thunderAge = 1
        if (thunderAge == 0) return
        val t = thunderAge.toFloat() / sampleRate
        thunderAge = if (t > 7f) 0 else thunderAge + 1
        rumble = rumble * 0.996f + noise() * 0.004f
        rumbleSlow += (rumble - rumbleSlow) * 0.03f
        val envelope = (t * 3f).coerceAtMost(1f) * exp(-t * 0.6f) * (0.7f + 0.3f * sin(t * 11f) * sin(t * 4.3f))
        add(rumbleSlow * envelope * 14f)
    }

    private companion object {
        const val VOICES = 12
    }
}

