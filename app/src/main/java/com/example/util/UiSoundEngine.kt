package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import com.example.data.local.ConsoleSoundPack
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class UiSoundEffect {
    FOCUS_TICK,
    CONFIRM,
    BACK,
    FAVORITE,
    BOUNDARY,
    PAGE_SWITCH,
    GAME_LAUNCH,
    BOOT_CHIME
}

/**
 * Layered multi-harmonic zero-asset PCM UI navigation sound engine for console-grade audio cues.
 * Supports selectable [ConsoleSoundPack] voices (Tactile Console, Classic Chime, Crisp Minimal, Off),
 * runs playback asynchronously on a single background worker, and rate-limits rapid focus/boundary cues.
 */
object UiSoundEngine {

    private const val SAMPLE_RATE = 22050
    private const val MIN_TICK_MS = 45L
    private const val MIN_BOUNDARY_MS = 120L
    private const val MIN_PAGE_SWITCH_MS = 90L

    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "KoreUiSfx").apply { isDaemon = true }
    }

    @Volatile
    private var activePack: ConsoleSoundPack = ConsoleSoundPack.TACTILE_CONSOLE

    @Volatile
    private var lastTickMs: Long = 0L

    @Volatile
    private var lastBoundaryMs: Long = 0L

    @Volatile
    private var lastPageSwitchMs: Long = 0L

    private val pcmCache = ConcurrentHashMap<Pair<ConsoleSoundPack, UiSoundEffect>, ShortArray>()

    fun setActiveSoundPack(pack: ConsoleSoundPack) {
        activePack = pack
    }

    fun getActiveSoundPack(): ConsoleSoundPack = activePack

    fun play(
        effect: UiSoundEffect,
        enabled: Boolean,
        packOverride: ConsoleSoundPack? = null
    ) {
        val resolvedPack = packOverride ?: activePack
        if (!enabled || resolvedPack == ConsoleSoundPack.OFF) return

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
            UiSoundEffect.PAGE_SWITCH -> {
                if (now - lastPageSwitchMs < MIN_PAGE_SWITCH_MS) return
                lastPageSwitchMs = now
            }
            else -> Unit
        }

        val samples = pcmCache.computeIfAbsent(resolvedPack to effect) { (p, e) ->
            synthesize(p, e)
        }
        if (samples.isEmpty()) return

        runCatching {
            audioExecutor.execute {
                playPcmBuffer(samples)
            }
        }
    }

    internal fun synthesizeForTest(pack: ConsoleSoundPack, effect: UiSoundEffect): ShortArray =
        synthesize(pack, effect)

    private fun synthesize(pack: ConsoleSoundPack, effect: UiSoundEffect): ShortArray {
        if (pack == ConsoleSoundPack.OFF) return ShortArray(0)
        return when (pack) {
            ConsoleSoundPack.TACTILE_CONSOLE -> synthesizeTactileConsole(effect)
            ConsoleSoundPack.CLASSIC_CHIME -> synthesizeClassicChime(effect)
            ConsoleSoundPack.CRISP_MINIMAL -> synthesizeCrispMinimal(effect)
            ConsoleSoundPack.OFF -> ShortArray(0)
        }
    }

    /** Switch 2 / OLED inspired woody click transients & warm marimba harmonic chimes. */
    private fun synthesizeTactileConsole(effect: UiSoundEffect): ShortArray = when (effect) {
        UiSoundEffect.FOCUS_TICK -> synthesizeWoodyClick(
            durationMs = 18,
            bodyHz = 520.0,
            overtoneHz = 1040.0,
            clickMs = 4.0,
            gain = 0.17
        )
        UiSoundEffect.CONFIRM -> synthesizeHarmonicSteps(
            steps = listOf(
                ToneStep(durationMs = 24, fundamentalHz = 1046.5, harmonic2Amp = 0.28, harmonic3Amp = 0.08, decay = 5.5, gain = 0.19),
                ToneStep(durationMs = 48, fundamentalHz = 1567.98, harmonic2Amp = 0.24, harmonic3Amp = 0.06, decay = 4.2, gain = 0.21)
            )
        )
        UiSoundEffect.BACK -> synthesizeHarmonicSweep(
            durationMs = 34,
            startHz = 880.0,
            endHz = 659.25,
            harmonic2Amp = 0.20,
            decay = 5.2,
            gain = 0.16
        )
        UiSoundEffect.FAVORITE -> synthesizeHarmonicSteps(
            steps = listOf(
                ToneStep(durationMs = 22, fundamentalHz = 880.0, harmonic2Amp = 0.30, harmonic3Amp = 0.12, decay = 4.8, gain = 0.17),
                ToneStep(durationMs = 22, fundamentalHz = 1108.73, harmonic2Amp = 0.30, harmonic3Amp = 0.12, decay = 4.8, gain = 0.18),
                ToneStep(durationMs = 54, fundamentalHz = 1760.0, harmonic2Amp = 0.25, harmonic3Amp = 0.14, decay = 3.8, gain = 0.20)
            )
        )
        UiSoundEffect.BOUNDARY -> synthesizeWoodyClick(
            durationMs = 28,
            bodyHz = 155.0,
            overtoneHz = 285.0,
            clickMs = 5.0,
            gain = 0.20
        )
        UiSoundEffect.PAGE_SWITCH -> synthesizeAirySweep(
            durationMs = 52,
            startHz = 420.0,
            endHz = 920.0,
            gain = 0.11
        )
        UiSoundEffect.GAME_LAUNCH -> synthesizeChordSwell(
            durationMs = 190,
            frequencies = listOf(523.25, 783.99, 987.77, 1174.66),
            harmonic2Amp = 0.20,
            attackFraction = 0.08,
            decay = 3.2,
            gain = 0.22
        )
        UiSoundEffect.BOOT_CHIME -> synthesizeArpeggiatedChord(
            durationMs = 280,
            notes = listOf(
                ArpNote(startMs = 0, freqHz = 523.25, amp = 0.85),
                ArpNote(startMs = 48, freqHz = 659.25, amp = 0.80),
                ArpNote(startMs = 96, freqHz = 783.99, amp = 0.90),
                ArpNote(startMs = 148, freqHz = 1046.5, amp = 1.0)
            ),
            harmonic2Amp = 0.26,
            decay = 2.8,
            gain = 0.22
        )
    }

    /** 3DS / Wii U inspired bright bell overtones and playful harmonic pops. */
    private fun synthesizeClassicChime(effect: UiSoundEffect): ShortArray = when (effect) {
        UiSoundEffect.FOCUS_TICK -> synthesizeHarmonicSweep(
            durationMs = 16,
            startHz = 1320.0,
            endHz = 1580.0,
            harmonic2Amp = 0.36,
            decay = 6.2,
            gain = 0.14
        )
        UiSoundEffect.CONFIRM -> synthesizeHarmonicSteps(
            steps = listOf(
                ToneStep(durationMs = 28, fundamentalHz = 987.77, harmonic2Amp = 0.40, harmonic3Amp = 0.18, decay = 4.6, gain = 0.18),
                ToneStep(durationMs = 60, fundamentalHz = 1318.51, harmonic2Amp = 0.38, harmonic3Amp = 0.16, decay = 3.6, gain = 0.20)
            )
        )
        UiSoundEffect.BACK -> synthesizeHarmonicSteps(
            steps = listOf(
                ToneStep(durationMs = 24, fundamentalHz = 783.99, harmonic2Amp = 0.32, harmonic3Amp = 0.12, decay = 4.8, gain = 0.15),
                ToneStep(durationMs = 36, fundamentalHz = 523.25, harmonic2Amp = 0.28, harmonic3Amp = 0.10, decay = 4.2, gain = 0.15)
            )
        )
        UiSoundEffect.FAVORITE -> synthesizeHarmonicSteps(
            steps = listOf(
                ToneStep(durationMs = 24, fundamentalHz = 1046.5, harmonic2Amp = 0.42, harmonic3Amp = 0.20, decay = 4.2, gain = 0.17),
                ToneStep(durationMs = 24, fundamentalHz = 1318.51, harmonic2Amp = 0.42, harmonic3Amp = 0.20, decay = 4.2, gain = 0.18),
                ToneStep(durationMs = 66, fundamentalHz = 2093.0, harmonic2Amp = 0.34, harmonic3Amp = 0.15, decay = 3.2, gain = 0.19)
            )
        )
        UiSoundEffect.BOUNDARY -> synthesizeHarmonicSweep(
            durationMs = 26,
            startHz = 330.0,
            endHz = 240.0,
            harmonic2Amp = 0.28,
            decay = 5.4,
            gain = 0.16
        )
        UiSoundEffect.PAGE_SWITCH -> synthesizeHarmonicSweep(
            durationMs = 46,
            startHz = 660.0,
            endHz = 1240.0,
            harmonic2Amp = 0.32,
            decay = 4.6,
            gain = 0.12
        )
        UiSoundEffect.GAME_LAUNCH -> synthesizeArpeggiatedChord(
            durationMs = 210,
            notes = listOf(
                ArpNote(startMs = 0, freqHz = 587.33, amp = 0.85),
                ArpNote(startMs = 32, freqHz = 880.0, amp = 0.90),
                ArpNote(startMs = 64, freqHz = 1174.66, amp = 0.95),
                ArpNote(startMs = 96, freqHz = 1760.0, amp = 1.0)
            ),
            harmonic2Amp = 0.38,
            decay = 3.1,
            gain = 0.21
        )
        UiSoundEffect.BOOT_CHIME -> synthesizeArpeggiatedChord(
            durationMs = 310,
            notes = listOf(
                ArpNote(startMs = 0, freqHz = 523.25, amp = 0.80),
                ArpNote(startMs = 55, freqHz = 783.99, amp = 0.88),
                ArpNote(startMs = 110, freqHz = 1046.5, amp = 0.92),
                ArpNote(startMs = 165, freqHz = 1567.98, amp = 1.0)
            ),
            harmonic2Amp = 0.42,
            decay = 2.6,
            gain = 0.21
        )
    }

    /** Steam Deck inspired crisp damped mechanical thocks and subtle minimal tones. */
    private fun synthesizeCrispMinimal(effect: UiSoundEffect): ShortArray = when (effect) {
        UiSoundEffect.FOCUS_TICK -> synthesizeWoodyClick(
            durationMs = 11,
            bodyHz = 360.0,
            overtoneHz = 1880.0,
            clickMs = 2.4,
            gain = 0.14
        )
        UiSoundEffect.CONFIRM -> synthesizeWoodyClick(
            durationMs = 26,
            bodyHz = 620.0,
            overtoneHz = 1240.0,
            clickMs = 3.5,
            gain = 0.18
        )
        UiSoundEffect.BACK -> synthesizeWoodyClick(
            durationMs = 22,
            bodyHz = 290.0,
            overtoneHz = 580.0,
            clickMs = 3.5,
            gain = 0.16
        )
        UiSoundEffect.FAVORITE -> synthesizeHarmonicSteps(
            steps = listOf(
                ToneStep(durationMs = 16, fundamentalHz = 740.0, harmonic2Amp = 0.12, harmonic3Amp = 0.04, decay = 7.0, gain = 0.15),
                ToneStep(durationMs = 32, fundamentalHz = 1110.0, harmonic2Amp = 0.10, harmonic3Amp = 0.03, decay = 6.0, gain = 0.17)
            )
        )
        UiSoundEffect.BOUNDARY -> synthesizeWoodyClick(
            durationMs = 20,
            bodyHz = 120.0,
            overtoneHz = 210.0,
            clickMs = 3.0,
            gain = 0.19
        )
        UiSoundEffect.PAGE_SWITCH -> synthesizeAirySweep(
            durationMs = 36,
            startHz = 300.0,
            endHz = 620.0,
            gain = 0.09
        )
        UiSoundEffect.GAME_LAUNCH -> synthesizeChordSwell(
            durationMs = 145,
            frequencies = listOf(392.0, 587.33, 783.99),
            harmonic2Amp = 0.10,
            attackFraction = 0.05,
            decay = 4.4,
            gain = 0.19
        )
        UiSoundEffect.BOOT_CHIME -> synthesizeChordSwell(
            durationMs = 220,
            frequencies = listOf(261.63, 392.0, 523.25, 659.25),
            harmonic2Amp = 0.12,
            attackFraction = 0.08,
            decay = 3.6,
            gain = 0.20
        )
    }

    private data class ToneStep(
        val durationMs: Int,
        val fundamentalHz: Double,
        val harmonic2Amp: Double,
        val harmonic3Amp: Double,
        val decay: Double,
        val gain: Double
    )

    private data class ArpNote(
        val startMs: Int,
        val freqHz: Double,
        val amp: Double
    )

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

    private fun synthesizeWoodyClick(
        durationMs: Int,
        bodyHz: Double,
        overtoneHz: Double,
        clickMs: Double,
        gain: Double
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(64)
        val out = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        val clickSamples = (SAMPLE_RATE * clickMs / 1000.0).coerceAtLeast(8.0)
        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val bodyFreq = bodyHz * (1.0 - 0.16 * t)
            p1 += 2.0 * PI * bodyFreq / SAMPLE_RATE
            p2 += 2.0 * PI * overtoneHz / SAMPLE_RATE
            val attack = (i / 10.0).coerceAtMost(1.0)
            val bodyEnv = exp(-6.2 * t)
            val transient = if (i < clickSamples) {
                val nt = i / clickSamples
                (1.0 - nt) * exp(-4.0 * nt) * sin(i * 1.65) * 0.48
            } else 0.0
            val mixed = (sin(p1) * 0.72 + sin(p2) * 0.28) * bodyEnv + transient
            out[i] = clampToShort(mixed * gain * attack)
        }
        return out
    }

    private fun synthesizeHarmonicSweep(
        durationMs: Int,
        startHz: Double,
        endHz: Double,
        harmonic2Amp: Double,
        decay: Double,
        gain: Double
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(64)
        val out = ShortArray(count)
        var phase = 0.0
        val norm = 1.0 + harmonic2Amp
        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i / 18.0).coerceAtMost(1.0)
            val env = exp(-decay * t)
            val sample = (sin(phase) + harmonic2Amp * sin(2.0 * phase)) / norm
            out[i] = clampToShort(sample * gain * attack * env)
        }
        return out
    }

    private fun synthesizeHarmonicSteps(steps: List<ToneStep>): ShortArray {
        val lengths = steps.map { ((SAMPLE_RATE * it.durationMs) / 1000).coerceAtLeast(64) }
        val out = ShortArray(lengths.sum())
        var cursor = 0
        var phase = 0.0
        steps.forEachIndexed { idx, step ->
            val len = lengths[idx]
            val norm = 1.0 + step.harmonic2Amp + step.harmonic3Amp
            for (i in 0 until len) {
                val t = i.toDouble() / len.toDouble()
                phase += 2.0 * PI * step.fundamentalHz / SAMPLE_RATE
                val attack = (i / 16.0).coerceAtMost(1.0)
                val env = exp(-step.decay * t)
                val sample = (
                    sin(phase) +
                        step.harmonic2Amp * sin(2.0 * phase) +
                        step.harmonic3Amp * sin(3.0 * phase)
                    ) / norm
                out[cursor + i] = clampToShort(sample * step.gain * attack * env)
            }
            cursor += len
        }
        return out
    }

    private fun synthesizeAirySweep(
        durationMs: Int,
        startHz: Double,
        endHz: Double,
        gain: Double
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(96)
        val out = ShortArray(count)
        var phase = 0.0
        var prevNoise = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val window = sin(PI * t)
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val pseudoNoise = sin(i * 0.91 + 0.37) * sin(i * 2.13)
            val smoothedNoise = prevNoise * 0.65 + pseudoNoise * 0.35
            prevNoise = smoothedNoise
            val sample = (sin(phase) * 0.52 + smoothedNoise * 0.48) * window
            out[i] = clampToShort(sample * gain)
        }
        return out
    }

    private fun synthesizeChordSwell(
        durationMs: Int,
        frequencies: List<Double>,
        harmonic2Amp: Double,
        attackFraction: Double,
        decay: Double,
        gain: Double
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(128)
        val out = ShortArray(count)
        val phases = DoubleArray(frequencies.size)
        val norm = frequencies.size.toDouble().coerceAtLeast(1.0) * (1.0 + harmonic2Amp)
        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val attack = if (t < attackFraction) (t / attackFraction).coerceIn(0.0, 1.0) else 1.0
            val env = attack * exp(-decay * (t - attackFraction).coerceAtLeast(0.0))
            var sum = 0.0
            for (v in frequencies.indices) {
                phases[v] += 2.0 * PI * frequencies[v] / SAMPLE_RATE
                sum += sin(phases[v]) + harmonic2Amp * sin(2.0 * phases[v])
            }
            out[i] = clampToShort((sum / norm) * gain * env)
        }
        return out
    }

    private fun synthesizeArpeggiatedChord(
        durationMs: Int,
        notes: List<ArpNote>,
        harmonic2Amp: Double,
        decay: Double,
        gain: Double
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(128)
        val out = ShortArray(count)
        val starts = notes.map { (SAMPLE_RATE * it.startMs) / 1000 }
        val phases = DoubleArray(notes.size)
        val norm = notes.size.toDouble().coerceAtLeast(1.0) * 0.62 * (1.0 + harmonic2Amp)
        for (i in 0 until count) {
            var sum = 0.0
            for (v in notes.indices) {
                val startIdx = starts[v]
                if (i < startIdx) continue
                val localSamples = i - startIdx
                val remaining = (count - startIdx).coerceAtLeast(1)
                val lt = localSamples.toDouble() / remaining.toDouble()
                val attack = (localSamples / 22.0).coerceAtMost(1.0)
                val env = attack * exp(-decay * lt)
                phases[v] += 2.0 * PI * notes[v].freqHz / SAMPLE_RATE
                sum += (sin(phases[v]) + harmonic2Amp * sin(2.0 * phases[v])) * notes[v].amp * env
            }
            out[i] = clampToShort((sum / norm) * gain)
        }
        return out
    }

    private fun clampToShort(sample: Double): Short =
        (sample * Short.MAX_VALUE)
            .toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
}
