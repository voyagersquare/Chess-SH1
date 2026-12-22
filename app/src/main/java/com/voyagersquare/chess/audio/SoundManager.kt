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

/**
 * Generates crisp, lightweight wooden chess sounds procedurally with zero external audio assets.
 */
class SoundManager(private val context: Context) {

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true

    private val scope = CoroutineScope(Dispatchers.Default)
    private val sampleRate = 22050

    fun playMove() {
        if (hapticsEnabled) vibrate(12L)
        if (!soundEnabled) return
        scope.launch {
            playToneBurst(freqStart = 185.0, freqEnd = 95.0, durationMs = 58, volume = 0.45)
        }
    }

    fun playCapture() {
        if (hapticsEnabled) vibrate(26L)
        if (!soundEnabled) return
        scope.launch {
            playToneBurst(freqStart = 320.0, freqEnd = 110.0, durationMs = 75, volume = 0.65)
            Thread.sleep(28)
            playToneBurst(freqStart = 150.0, freqEnd = 80.0, durationMs = 55, volume = 0.42)
        }
    }

    fun playCastle() {
        if (hapticsEnabled) vibrate(18L)
        if (!soundEnabled) return
        scope.launch {
            playToneBurst(freqStart = 190.0, freqEnd = 100.0, durationMs = 55, volume = 0.45)
            Thread.sleep(90)
            playToneBurst(freqStart = 215.0, freqEnd = 105.0, durationMs = 60, volume = 0.48)
        }
    }

    fun playCheck() {
        if (hapticsEnabled) vibrate(40L)
        if (!soundEnabled) return
        scope.launch {
            playToneBurst(freqStart = 660.0, freqEnd = 520.0, durationMs = 115, volume = 0.5)
        }
    }

    fun playGameOver(win: Boolean) {
        if (hapticsEnabled) vibrate(65L)
        if (!soundEnabled) return
        scope.launch {
            val notes = if (win) listOf(523.25, 659.25, 783.99) else listOf(392.0, 349.23, 293.66)
            for (n in notes) {
                playToneBurst(freqStart = n, freqEnd = n * 0.99, durationMs = 140, volume = 0.35)
                Thread.sleep(85)
            }
        }
    }

    fun playPuzzleCorrect() {
        if (hapticsEnabled) vibrate(22L)
        if (!soundEnabled) return
        scope.launch {
            playToneBurst(freqStart = 587.33, freqEnd = 587.33, durationMs = 90, volume = 0.38)
            Thread.sleep(60)
            playToneBurst(freqStart = 880.0, freqEnd = 880.0, durationMs = 150, volume = 0.38)
        }
    }

    fun playPuzzleWrong() {
        if (hapticsEnabled) vibrate(45L)
        if (!soundEnabled) return
        scope.launch {
            playToneBurst(freqStart = 220.0, freqEnd = 160.0, durationMs = 130, volume = 0.42)
        }
    }

    private fun playToneBurst(freqStart: Double, freqEnd: Double, durationMs: Int, volume: Double) {
        try {
            val count = (sampleRate * durationMs) / 1000
            val samples = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = freqStart + (freqEnd - freqStart) * t
                phase += (2.0 * PI * freq) / sampleRate
                val env = exp(-t * 6.0)
                val value = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                samples[i] = value.toShort()
            }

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
            Thread.sleep(durationMs.toLong() + 20L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Audio unavailable on headless/muted devices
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
