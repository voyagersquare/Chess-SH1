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
 * Acoustic wooden chess foley synthesizer (no synthetic beeps).
 * Models weighted hardwood Staunton pieces landing firmly on a solid wooden tournament board.
 */
class SoundManager(private val context: Context) {

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true

    private val scope = CoroutineScope(Dispatchers.Default)
    private val sampleRate = 22050
    private var lastSlideMs = 0L

    /** Warm wooden thud + crisp edge-click as a piece is placed on a wooden square. */
    fun playMove() {
        if (hapticsEnabled) vibrate(12L)
        if (!soundEnabled) return
        scope.launch {
            val pitch = 0.90 + Random.nextDouble() * 0.20
            val samples = synthesizeHardwoodImpact(
                boardFreq = 132.0 * pitch,
                cavityFreq = 295.0 * pitch,
                knockFreq = 640.0 * pitch,
                brightness = 0.85,
                durationMs = 68,
                volume = 0.88
            )
            playPcm(samples)
        }
    }

    /** Crisp heavier double wood clack as one piece knocks and replaces another. */
    fun playCapture() {
        if (hapticsEnabled) vibrate(26L)
        if (!soundEnabled) return
        scope.launch {
            val pitch = 0.92 + Random.nextDouble() * 0.16
            val knock = synthesizeHardwoodImpact(
                boardFreq = 165.0 * pitch,
                cavityFreq = 415.0 * pitch,
                knockFreq = 890.0 * pitch,
                brightness = 1.15,
                durationMs = 74,
                volume = 0.95
            )
            val settle = synthesizeHardwoodImpact(
                boardFreq = 122.0 * pitch,
                cavityFreq = 265.0 * pitch,
                knockFreq = 560.0 * pitch,
                brightness = 0.72,
                durationMs = 60,
                volume = 0.70
            )
            playPcm(knock)
            Thread.sleep(24L)
            playPcm(settle)
        }
    }

    /** Two distinct wooden piece placements for King then Rook. */
    fun playCastle() {
        if (hapticsEnabled) vibrate(18L)
        if (!soundEnabled) return
        scope.launch {
            val king = synthesizeHardwoodImpact(128.0, 285.0, 620.0, 0.82, 65, 0.88)
            val rook = synthesizeHardwoodImpact(148.0, 330.0, 710.0, 0.92, 68, 0.84)
            playPcm(king)
            Thread.sleep(105L)
            playPcm(rook)
        }
    }

    /** Sharp firm wood tap followed by a subtle crisp double-knock (no electronic beep). */
    fun playCheck() {
        if (hapticsEnabled) vibrate(38L)
        if (!soundEnabled) return
        scope.launch {
            val firm = synthesizeHardwoodImpact(155.0, 385.0, 840.0, 1.10, 70, 0.92)
            val tap2 = synthesizeHardwoodImpact(180.0, 460.0, 960.0, 0.95, 50, 0.58)
            playPcm(firm)
            Thread.sleep(62L)
            playPcm(tap2)
        }
    }

    /** Realistic book move sound: crisp wooden placement, slightly lighter & warmer. */
    fun playBookMove() {
        if (hapticsEnabled) vibrate(11L)
        if (!soundEnabled) return
        scope.launch {
            val pitch = 0.94 + Random.nextDouble() * 0.12
            val wood = synthesizeHardwoodImpact(
                boardFreq = 142.0 * pitch,
                cavityFreq = 320.0 * pitch,
                knockFreq = 720.0 * pitch,
                brightness = 0.92,
                durationMs = 66,
                volume = 0.86
            )
            playPcm(wood)
        }
    }

    /** Subtle soft felt-on-wood pickup friction. */
    fun playPickup() {
        if (!soundEnabled) return
        scope.launch {
            val samples = synthesizeFeltBrush(durationMs = 42, volume = 0.24, cutoffStart = 0.08, cutoffEnd = 0.18)
            playPcm(samples)
        }
    }

    /** Very gentle felt slide as a piece glides across wooden squares. */
    fun playSlide() {
        val now = System.currentTimeMillis()
        if (now - lastSlideMs < 135L || !soundEnabled) return
        lastSlideMs = now
        scope.launch {
            val samples = synthesizeFeltBrush(durationMs = 50, volume = 0.16, cutoffStart = 0.06, cutoffEnd = 0.13)
            playPcm(samples)
        }
    }

    /** Quiet muted tick when queuing a pre-move. */
    fun playPremove() {
        if (hapticsEnabled) vibrate(8L)
        if (!soundEnabled) return
        scope.launch {
            val tick = synthesizeHardwoodImpact(210.0, 480.0, 920.0, 0.55, 38, 0.42)
            playPcm(tick)
        }
    }

    /**
     * Realistic wooden cascade sound of chess pieces being placed onto a wooden board
     * for the Chess-SH1 startup splash animation!
     */
    fun playBoardSetup() {
        if (!soundEnabled) return
        scope.launch {
            // Rhythm: 6 pieces placed neatly + final firmer king/knight placement
            val cues = listOf(
                Triple(120L, 128.0, 0.56),
                Triple(150L, 146.0, 0.62),
                Triple(135L, 134.0, 0.60),
                Triple(145L, 158.0, 0.66),
                Triple(125L, 140.0, 0.64),
                Triple(195L, 124.0, 0.86) // final hero piece thud
            )
            Thread.sleep(160L)
            for ((waitBeforeNext, freq, vol) in cues) {
                val p = 0.96 + Random.nextDouble() * 0.08
                val tap = synthesizeHardwoodImpact(
                    boardFreq = freq * p,
                    cavityFreq = freq * 2.32 * p,
                    knockFreq = freq * 4.9 * p,
                    brightness = 0.88,
                    durationMs = 62,
                    volume = vol
                )
                playPcm(tap)
                Thread.sleep(waitBeforeNext)
            }
        }
    }

    fun playGameOver(win: Boolean) {
        if (hapticsEnabled) vibrate(65L)
        if (!soundEnabled) return
        scope.launch {
            // Final heavy wooden piece drop + gentle acoustic cadence
            val finalDrop = synthesizeHardwoodImpact(118.0, 260.0, 560.0, 0.90, 90, 0.92)
            playPcm(finalDrop)
            Thread.sleep(110L)
            val notes = if (win) listOf(392.0, 493.88, 587.33) else listOf(329.63, 293.66, 246.94)
            for (n in notes) {
                playPcm(synthesizeWoodBarNote(n, 165, 0.24))
                Thread.sleep(70L)
            }
        }
    }

    fun playPuzzleCorrect() {
        if (hapticsEnabled) vibrate(22L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeHardwoodImpact(150.0, 340.0, 740.0, 0.85, 58, 0.72))
            Thread.sleep(45L)
            playPcm(synthesizeWoodBarNote(523.25, 110, 0.26))
            Thread.sleep(45L)
            playPcm(synthesizeWoodBarNote(783.99, 175, 0.28))
        }
    }

    fun playPuzzleWrong() {
        if (hapticsEnabled) vibrate(42L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeHardwoodImpact(105.0, 195.0, 380.0, 0.45, 95, 0.65))
        }
    }

    /**
     * Realistic weighted hardwood chess piece impact on a solid wooden board:
     * 1) Sharp bandpass-filtered noise burst (wood-to-wood contact impulse, ~3-5 ms)
     * 2) Low damped board resonance (~120-165 Hz)
     * 3) Hollow mid wooden piece body mode (~260-460 Hz)
     * 4) Subtle high maple/boxwood click (~600-960 Hz)
     * Zero electronic sine-sweep artifacts!
     */
    private fun synthesizeHardwoodImpact(
        boardFreq: Double,
        cavityFreq: Double,
        knockFreq: Double,
        brightness: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        var p3 = 0.0
        var lp1 = 0.0
        var lp2 = 0.0
        var prevNoise = 0.0
        val rng = Random(System.nanoTime())

        for (i in 0 until count) {
            val t = i.toDouble() / count
            val sec = i.toDouble() / sampleRate

            p1 += (2.0 * PI * boardFreq * (1.0 - 0.14 * t)) / sampleRate
            p2 += (2.0 * PI * cavityFreq * (1.0 - 0.08 * t)) / sampleRate
            p3 += (2.0 * PI * knockFreq * (1.0 - 0.05 * t)) / sampleRate

            // Very fast organic damping like real wood on felt/wood
            val envBoard = exp(-sec * 68.0)
            val envCavity = exp(-sec * 105.0)
            val envKnock = exp(-sec * 210.0)

            // Filtered noise impulse (wood grain click)
            val white = rng.nextDouble() * 2.0 - 1.0
            val hpNoise = white - 0.65 * prevNoise
            prevNoise = white
            lp1 += 0.42 * (hpNoise - lp1)
            lp2 += 0.25 * (lp1 - lp2)
            val clickEnv = exp(-sec * 420.0)
            val impactClick = (lp1 * 0.65 + lp2 * 0.35) * clickEnv * brightness * 1.45

            // Subtle table knock secondary bump ~4ms later
            val bumpSec = (sec - 0.0045).coerceAtLeast(0.0)
            val bump = if (sec > 0.0045) sin(p1 * 1.02) * exp(-bumpSec * 90.0) * 0.22 else 0.0

            val attack = (i / 8.0).coerceAtMost(1.0)
            val mixed = (
                sin(p1) * envBoard * 0.50 +
                    sin(p2) * envCavity * 0.34 +
                    sin(p3) * envKnock * 0.18 +
                    impactClick +
                    bump
                ) * attack * volume

            // Gentle soft clip for natural warmth & punch without digital distortion
            val shaped = (mixed / (1.0 + kotlin.math.abs(mixed) * 0.35))
            out[i] = (shaped * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /** Soft marimba-like wooden bar note used only for win/puzzle-solved fanfares. */
    private fun synthesizeWoodBarNote(freq: Double, durationMs: Int, volume: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var p = 0.0
        for (i in 0 until count) {
            val sec = i.toDouble() / sampleRate
            p += (2.0 * PI * freq) / sampleRate
            val env = exp(-sec * 16.0)
            val attack = (i / 22.0).coerceAtMost(1.0)
            val wave = (sin(p) * 0.78 + sin(p * 3.98) * exp(-sec * 42.0) * 0.22) * env * attack * volume
            out[i] = (wave * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /** Soft felt-on-wood friction brush for picking up and dragging pieces. */
    private fun synthesizeFeltBrush(
        durationMs: Int,
        volume: Double,
        cutoffStart: Double,
        cutoffEnd: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var lp = 0.0
        var prev = 0.0
        val rng = Random(System.nanoTime())
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val alpha = (cutoffStart + (cutoffEnd - cutoffStart) * t).coerceIn(0.03, 0.35)
            val w = rng.nextDouble() * 2.0 - 1.0
            lp += alpha * (w - lp)
            val band = lp - prev * 0.7
            prev = lp
            val env = sin(PI * t)
            val sample = band * env * volume * 2.8
            out[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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
            val waitMs = ((samples.size * 1000L) / sampleRate) + 18L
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
