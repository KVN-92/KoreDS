package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class UiSoundEffect {
    FOCUS_TICK,
    CONFIRM,
    BACK,
    FAVORITE,
    BOUNDARY
}

/**
 * Lightweight, zero-asset synthesized PCM UI navigation sound engine for console-grade audio cues.
 * Runs playback asynchronously on a single background audio worker so it never touches the main
 * 120Hz render thread, and rate-limits rapid focus/boundary cues cleanly.
 */
object UiSoundEngine {

    private const val SAMPLE_RATE = 22050
    private const val MIN_TICK_MS = 45L
    private const val MIN_BOUNDARY_MS = 120L

    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "KoreUiSfx").apply { isDaemon = true }
    }

    @Volatile
    private var lastTickMs: Long = 0L

    @Volatile
    private var lastBoundaryMs: Long = 0L

    private val pcmCache: Map<UiSoundEffect, ShortArray> by lazy {
        mapOf(
            UiSoundEffect.FOCUS_TICK to synthesizeTone(durationMs = 14, startHz = 960.0, endHz = 720.0, gain = 0.14),
            UiSoundEffect.CONFIRM to synthesizeTwoStep(durationMs = 36, firstHz = 740.0, secondHz = 1120.0, gain = 0.18),
            UiSoundEffect.BACK to synthesizeTone(durationMs = 28, startHz = 560.0, endHz = 360.0, gain = 0.15),
            UiSoundEffect.FAVORITE to synthesizeTwoStep(durationMs = 46, firstHz = 880.0, secondHz = 1380.0, gain = 0.18),
            UiSoundEffect.BOUNDARY to synthesizeTone(durationMs = 24, startHz = 210.0, endHz = 140.0, gain = 0.16)
        )
    }

    fun play(effect: UiSoundEffect, enabled: Boolean) {
        if (!enabled) return
        val now = runCatching { SystemClock.uptimeMillis() }.getOrDefault(System.currentTimeMillis())
        when (effect) {
            UiSoundEffect.FOCUS_TICK -> {
                if (now - lastTickMs < MIN_TICK_MS) return
                lastTickMs = now
            }
            UiSoundEffect.BOUNDARY -> {
                if (now - lastBoundaryMs < MIN_BOUNDARY_MS) return
                lastBoundaryMs = now
            }
            else -> Unit
        }

        val samples = pcmCache[effect] ?: return
        runCatching {
            audioExecutor.execute {
                playPcmBuffer(samples)
            }
        }
    }

    private fun playPcmBuffer(samples: ShortArray) {
        runCatching {
            val byteCount = samples.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(byteCount, if (minBuf > 0) minBuf else byteCount)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            try {
                track.write(samples, 0, samples.size)
                track.play()
                val sleepMs = ((samples.size * 1000L) / SAMPLE_RATE) + 12L
                Thread.sleep(sleepMs)
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    private fun synthesizeTone(
        durationMs: Int,
        startHz: Double,
        endHz: Double,
        gain: Double
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(64)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i / 18.0).coerceAtMost(1.0)
            val decay = exp(-4.8 * t)
            val sample = sin(phase) * gain * attack * decay
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeTwoStep(
        durationMs: Int,
        firstHz: Double,
        secondHz: Double,
        gain: Double
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(96)
        val split = count / 2
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val freq = if (i < split) firstHz else secondHz
            val localT = if (i < split) i.toDouble() / split else (i - split).toDouble() / (count - split)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = ((if (i < split) i else i - split) / 14.0).coerceAtMost(1.0)
            val decay = exp(-4.2 * localT)
            val sample = sin(phase) * gain * attack * decay
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
