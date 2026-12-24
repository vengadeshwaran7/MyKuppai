package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Generates and plays NammaKuppai's signature "mass-appeal" sonobranding logo jingle:
 *  - Rising atmospheric shimmer swell (0.00s - 0.40s)
 *  - Cinematic sub-bass impact drop synced to the logo shockwave (0.38s)
 *  - Warm Cmaj9 harmonic pad bloom (0.40s - 2.35s)
 *  - Uplifting 5-note pentatonic chime brand motif: C5 -> E5 -> G5 -> A5 -> C6
 */
object BrandSonoPlayer {
    const val SAMPLE_RATE = 44_100
    const val DURATION_SECONDS = 2.45
    private const val TWO_PI = 2.0 * PI

    private val isPlayingFlag = AtomicBoolean(false)
    @Volatile
    private var activeTrack: AudioTrack? = null
    @Volatile
    private var cachedPcm: ShortArray? = null

    fun getOrCreateJinglePcm(): ShortArray {
        cachedPcm?.let { return it }
        val generated = generateJinglePcm()
        cachedPcm = generated
        return generated
    }

    /**
     * Pure deterministic PCM synthesizer for the 2.45-second NammaKuppai brand jingle.
     */
    fun generateJinglePcm(
        sampleRate: Int = SAMPLE_RATE,
        durationSeconds: Double = DURATION_SECONDS
    ): ShortArray {
        val totalSamples = (sampleRate * durationSeconds).toInt().coerceAtLeast(1)
        val buffer = ShortArray(totalSamples)

        // 5-note uplifting brand chime: C5, E5, G5, A5, C6
        val chimeTimes = doubleArrayOf(0.52, 0.70, 0.88, 1.06, 1.28)
        val chimeFreqs = doubleArrayOf(523.25, 659.25, 783.99, 880.00, 1046.50)
        val chimeDecays = doubleArrayOf(4.2, 4.2, 4.0, 3.8, 2.15)
        val chimeGains = doubleArrayOf(0.24, 0.24, 0.26, 0.27, 0.34)

        // Warm Cmaj9 pad chord (C3, G3, D4, E4, B4)
        val padFreqs = doubleArrayOf(130.81, 196.00, 293.66, 329.63, 493.88)
        val padWeights = doubleArrayOf(0.28, 0.22, 0.14, 0.16, 0.10)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            var mix = 0.0

            // 1. Pre-impact rising shimmer swell (0.00s -> 0.44s)
            if (t < 0.52) {
                val progress = (t / 0.42).coerceIn(0.0, 1.0)
                val swellEnv = if (t < 0.42) {
                    progress * progress
                } else {
                    exp(-(t - 0.42) * 18.0)
                }
                val sweepFreq = 220.0 + 303.25 * progress
                val swellTone = 0.65 * sin(TWO_PI * sweepFreq * t) +
                    0.35 * sin(TWO_PI * (sweepFreq * 1.5) * t)
                mix += swellTone * swellEnv * 0.22
            }

            // 2. Mass-effect sub-bass impact drop at 0.38s
            if (t >= 0.38 && t < 1.15) {
                val dt = t - 0.38
                val attack = min(1.0, dt / 0.008)
                val subDecay = exp(-dt * 4.8)
                // Pitch drops swiftly from 135 Hz -> 49 Hz for punchy cinema weight
                val phase = TWO_PI * (49.0 * dt + (86.0 / 16.0) * (1.0 - exp(-16.0 * dt)))
                val impact = sin(phase) + 0.28 * sin(phase * 2.0) * exp(-dt * 11.0)
                mix += impact * attack * subDecay * 0.46
            }

            // 3. Warm harmonic Cmaj9 pad bloom (0.38s -> end)
            if (t >= 0.38) {
                val dt = t - 0.38
                val padAttack = min(1.0, dt / 0.14)
                val padDecay = exp(-dt * 0.95)
                var padSample = 0.0
                for (p in padFreqs.indices) {
                    val f = padFreqs[p]
                    // Gentle chorus detune for wide lush cinema feel
                    val osc = 0.6 * sin(TWO_PI * f * t) +
                        0.4 * sin(TWO_PI * (f + 0.9) * t + 0.6)
                    padSample += osc * padWeights[p]
                }
                mix += padSample * padAttack * padDecay * 0.32
            }

            // 4. Crisp 5-note bell/marimba brand signature
            for (n in chimeTimes.indices) {
                val noteStart = chimeTimes[n]
                if (t >= noteStart) {
                    val dt = t - noteStart
                    val attack = min(1.0, dt / 0.005)
                    val decay = exp(-dt * chimeDecays[n])
                    val f = chimeFreqs[n]
                    val fundamental = sin(TWO_PI * f * dt)
                    val octaveSparkle = 0.42 * sin(TWO_PI * f * 2.0 * dt) * exp(-dt * 5.0)
                    val shimmerThird = 0.16 * sin(TWO_PI * f * 3.0 * dt) * exp(-dt * 9.0)
                    mix += (fundamental + octaveSparkle + shimmerThird) * attack * decay * chimeGains[n]
                }
            }

            // 5. Global click-free fade-in & smooth fade-out tail
            val fadeIn = min(1.0, t / 0.015)
            val fadeOut = min(1.0, max(0.0, (durationSeconds - t) / 0.24))
            val limited = tanh(mix * 1.15) * fadeIn * fadeOut
            val sampleInt = (limited * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = sampleInt.toShort()
        }

        return buffer
    }

    fun playJingle(onComplete: () -> Unit = {}) {
        stop()
        isPlayingFlag.set(true)
        Thread({
            var track: AudioTrack? = null
            try {
                val pcm = getOrCreateJinglePcm()
                val byteSize = pcm.size * 2
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                if (!isPlayingFlag.get()) {
                    track.release()
                    return@Thread
                }

                activeTrack = track
                val written = track.write(pcm, 0, pcm.size)
                if (written > 0 && isPlayingFlag.get()) {
                    track.setVolume(0.92f)
                    track.play()
                    val durationMs = (DURATION_SECONDS * 1000).toLong() + 120L
                    val stepMs = 50L
                    var elapsed = 0L
                    while (elapsed < durationMs && isPlayingFlag.get()) {
                        Thread.sleep(stepMs)
                        elapsed += stepMs
                    }
                }
            } catch (_: Throwable) {
                // Gracefully no-op on environments without an audio mixer (e.g. JVM unit tests)
            } finally {
                isPlayingFlag.set(false)
                try {
                    track?.pause()
                    track?.flush()
                    track?.release()
                } catch (_: Throwable) {
                }
                if (activeTrack === track) {
                    activeTrack = null
                }
                onComplete()
            }
        }, "NammaKuppaiSonoThread").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        isPlayingFlag.set(false)
        val track = activeTrack
        activeTrack = null
        if (track != null) {
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }
}
