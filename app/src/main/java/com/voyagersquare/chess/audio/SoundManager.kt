package com.voyagersquare.chess.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural acoustic wooden chess sound synthesizer (zero external asset bloat).
 * Models turned hardwood Staunton pieces hitting a wooden board + felt sliding friction.
 */
class SoundManager(private val context: Context) {

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true

    private val scope = CoroutineScope(Dispatchers.Default)
    private val sampleRate = 22050
    private var lastSlideMs = 0L

    fun playMove() {
        if (hapticsEnabled) vibrate(12L)
        if (!soundEnabled) return
        scope.launch {
            val pitch = 0.94 + Random.nextDouble() * 0.12
            val samples = synthesizeWoodTap(baseFreq = 165.0 * pitch, bodyFreq = 390.0 * pitch, clickAmt = 0.55, durationMs = 72, volume = 0.72)
            playPcm(samples)
        }
    }

    fun playPickup() {
        if (!soundEnabled) return
        scope.launch {
            val samples = synthesizeFeltSlide(durationMs = 45, volume = 0.22, startFreq = 420.0, endFreq = 680.0)
            playPcm(samples)
        }
    }

    fun playSlide() {
        val now = System.currentTimeMillis()
        if (now - lastSlideMs < 130L || !soundEnabled) return
        lastSlideMs = now
        scope.launch {
            val pitch = 0.90 + Random.nextDouble() * 0.20
            val samples = synthesizeFeltSlide(durationMs = 55, volume = 0.16, startFreq = 340.0 * pitch, endFreq = 510.0 * pitch)
            playPcm(samples)
        }
    }

    fun playCapture() {
        if (hapticsEnabled) vibrate(26L)
        if (!soundEnabled) return
        scope.launch {
            val pitch = 0.93 + Random.nextDouble() * 0.14
            val knock = synthesizeWoodTap(baseFreq = 220.0 * pitch, bodyFreq = 560.0 * pitch, clickAmt = 0.85, durationMs = 82, volume = 0.86)
            val settle = synthesizeWoodTap(baseFreq = 148.0 * pitch, bodyFreq = 340.0 * pitch, clickAmt = 0.45, durationMs = 64, volume = 0.55)
            playPcm(knock)
            Thread.sleep(22L)
            playPcm(settle)
        }
    }

    fun playCastle() {
        if (hapticsEnabled) vibrate(18L)
        if (!soundEnabled) return
        scope.launch {
            val king = synthesizeWoodTap(baseFreq = 160.0, bodyFreq = 385.0, clickAmt = 0.6, durationMs = 68, volume = 0.72)
            val rook = synthesizeWoodTap(baseFreq = 188.0, bodyFreq = 440.0, clickAmt = 0.6, durationMs = 74, volume = 0.68)
            playPcm(king)
            Thread.sleep(95L)
            playPcm(rook)
        }
    }

    fun playCheck() {
        if (hapticsEnabled) vibrate(40L)
        if (!soundEnabled) return
        scope.launch {
            val knock = synthesizeWoodTap(baseFreq = 210.0, bodyFreq = 520.0, clickAmt = 0.75, durationMs = 72, volume = 0.76)
            val chime = synthesizeTone(freqStart = 740.0, freqEnd = 660.0, durationMs = 145, volume = 0.34, decay = 7.5)
            playPcm(mix(knock, chime))
        }
    }

    fun playPremove() {
        if (hapticsEnabled) vibrate(9L)
        if (!soundEnabled) return
        scope.launch {
            val tick = synthesizeWoodTap(baseFreq = 310.0, bodyFreq = 720.0, clickAmt = 0.35, durationMs = 42, volume = 0.38)
            playPcm(tick)
        }
    }

    fun playBookMove() {
        if (hapticsEnabled) vibrate(14L)
        if (!soundEnabled) return
        scope.launch {
            val wood = synthesizeWoodTap(baseFreq = 175.0, bodyFreq = 415.0, clickAmt = 0.52, durationMs = 70, volume = 0.68)
            val note = synthesizeTone(freqStart = 523.25, freqEnd = 659.25, durationMs = 110, volume = 0.18, decay = 8.0)
            playPcm(mix(wood, note))
        }
    }

    fun playGameOver(win: Boolean) {
        if (hapticsEnabled) vibrate(65L)
        if (!soundEnabled) return
        scope.launch {
            val notes = if (win) listOf(523.25, 659.25, 783.99, 1046.5) else listOf(392.0, 349.23, 293.66)
            for (n in notes) {
                playPcm(synthesizeTone(freqStart = n, freqEnd = n * 0.992, durationMs = 155, volume = 0.32, decay = 5.5))
                Thread.sleep(75L)
            }
        }
    }

    fun playPuzzleCorrect() {
        if (hapticsEnabled) vibrate(22L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeTone(587.33, 587.33, 95, 0.34, 6.0))
            Thread.sleep(50L)
            playPcm(synthesizeTone(880.0, 880.0, 165, 0.36, 5.2))
        }
    }

    fun playPuzzleWrong() {
        if (hapticsEnabled) vibrate(45L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeWoodTap(baseFreq = 120.0, bodyFreq = 190.0, clickAmt = 0.5, durationMs = 120, volume = 0.55))
        }
    }

    /**
     * Synthesizes a realistic hardwood-on-hardwood chess piece tap using:
     * - Low board resonance thud
     * - Mid hollow wood cavity mode
     * - Short filtered impulse transient (initial wood contact click)
     */
    private fun synthesizeWoodTap(
        baseFreq: Double,
        bodyFreq: Double,
        clickAmt: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase1 = 0.0
        var phase2 = 0.0
        var phase3 = 0.0
        var lpState = 0.0
        val rng = Random(System.nanoTime())

        for (i in 0 until count) {
            val t = i.toDouble() / count
            val f1 = baseFreq * (1.0 - 0.32 * t)
            val f2 = bodyFreq * (1.0 - 0.18 * t)
            val f3 = (bodyFreq * 2.35) * (1.0 - 0.10 * t)

            phase1 += (2.0 * PI * f1) / sampleRate
            phase2 += (2.0 * PI * f2) / sampleRate
            phase3 += (2.0 * PI * f3) / sampleRate

            val envLow = exp(-t * 11.0)
            val envMid = exp(-t * 19.0)
            val envHi = exp(-t * 48.0)

            // Filtered noise impulse for natural wooden contact attack
            val rawNoise = rng.nextDouble() * 2.0 - 1.0
            lpState += 0.38 * (rawNoise - lpState)
            val transient = lpState * exp(-t * 62.0) * clickAmt

            val attackRamp = (i / 14.0).coerceAtMost(1.0)
            val wave = (
                sin(phase1) * envLow * 0.58 +
                    sin(phase2) * envMid * 0.34 +
                    sin(phase3) * envHi * 0.14 +
                    transient * 0.68
                ) * attackRamp * volume

            out[i] = (wave * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Soft felt-on-wood sliding/pickup sound.
     */
    private fun synthesizeFeltSlide(
        durationMs: Int,
        volume: Double,
        startFreq: Double,
        endFreq: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var lp = 0.0
        var hp = 0.0
        var prev = 0.0
        val rng = Random(System.nanoTime())
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val alpha = ((startFreq + (endFreq - startFreq) * t) / sampleRate).coerceIn(0.02, 0.45)
            val white = rng.nextDouble() * 2.0 - 1.0
            lp += alpha * (white - lp)
            hp = 0.85 * (hp + lp - prev)
            prev = lp
            val env = sin(PI * t) * exp(-t * 1.4)
            val wave = hp * env * volume * 2.4
            out[i] = (wave * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        volume: Double,
        decay: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += (2.0 * PI * freq) / sampleRate
            val env = exp(-t * decay)
            val harmonic = sin(phase) * 0.82 + sin(phase * 2.0) * 0.18
            val attack = (i / 24.0).coerceAtMost(1.0)
            out[i] = (harmonic * env * attack * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun mix(a: ShortArray, b: ShortArray): ShortArray {
        val len = maxOf(a.size, b.size)
        val out = ShortArray(len)
        for (i in 0 until len) {
            val s = (if (i < a.size) a[i].toInt() else 0) + (if (i < b.size) b[i].toInt() else 0)
            out[i] = s.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val waitMs = ((samples.size * 1000L) / sampleRate) + 25L
            Thread.sleep(waitMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Audio unavailable
        }
    }

    private fun vibrate(ms: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(ms)
                }
            }
        } catch (_: Throwable) {
            // Ignore
        }
    }
}
