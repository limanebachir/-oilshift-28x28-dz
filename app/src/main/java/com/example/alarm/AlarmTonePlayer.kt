package com.example.alarm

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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Self-contained offline PCM audio synthesizer (Android equivalent of Web Audio API).
 * Synthesizes loud, crisp alarm and reminder tones with zero external audio files.
 */
object AlarmTonePlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    @Volatile
    private var currentTrack: AudioTrack? = null

    fun playTone(
        context: Context,
        toneType: Int = 0,
        loop: Boolean = false,
        durationSeconds: Float = 2.6f
    ) {
        stop(context)
        val appCtx = context.applicationContext
        playbackJob = scope.launch {
            val sampleRate = 22050
            val pcm = synthesizePattern(toneType, sampleRate, durationSeconds)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(pcm.size * 2)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                null
            } ?: return@launch

            currentTrack = track
            try {
                track.play()
                vibratePulse(appCtx, loop)
                do {
                    var offset = 0
                    val chunk = 2048
                    while (isActive && offset < pcm.size) {
                        val toWrite = minOf(chunk, pcm.size - offset)
                        track.write(pcm, offset, toWrite)
                        offset += toWrite
                    }
                } while (loop && isActive)
            } catch (_: Exception) {
                // Ignore playback interruption
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
                if (currentTrack === track) {
                    currentTrack = null
                }
                cancelVibration(appCtx)
            }
        }
    }

    fun stop(context: Context? = null) {
        playbackJob?.cancel()
        playbackJob = null
        currentTrack?.let { track ->
            try {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
        currentTrack = null
        context?.let { cancelVibration(it.applicationContext) }
    }

    private fun synthesizePattern(toneType: Int, sampleRate: Int, durationSec: Float): ShortArray {
        val totalSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        val twoPi = 2.0 * PI

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate.toDouble()
            val sample: Double = when (toneType) {
                // 0: Classic Oil Rig Wake-Up Bell (bright dual-harmonic pulse)
                0 -> {
                    val beat = t % 0.65
                    val env = if (beat < 0.42) exp(-beat * 6.5) * (1.0 - exp(-beat * 80.0)) else 0.0
                    val s = sin(twoPi * 880.0 * t) * 0.55 +
                        sin(twoPi * 1318.5 * t) * 0.30 +
                        sin(twoPi * 1760.0 * t) * 0.15
                    s * env
                }
                // 1: Offshore Radar Triple Beep (sharp, unmistakable wake-up)
                1 -> {
                    val cycle = t % 1.0
                    val active = (cycle < 0.14) || (cycle in 0.22..0.36) || (cycle in 0.44..0.58)
                    val env = if (active) 1.0 else 0.0
                    val s = sin(twoPi * 1046.5 * t) * 0.65 + sin(twoPi * 2093.0 * t) * 0.25
                    s * env
                }
                // 2: Warm Dawn Chime (pleasant ascending triad for appointments/gentle wake)
                else -> {
                    val step = ((t % 1.2) / 0.3).toInt()
                    val localT = (t % 0.3)
                    val freq = when (step) {
                        0 -> 523.25 // C5
                        1 -> 659.25 // E5
                        2 -> 783.99 // G5
                        else -> 1046.50 // C6
                    }
                    val env = exp(-localT * 7.0) * (1.0 - exp(-localT * 90.0))
                    (sin(twoPi * freq * t) * 0.7 + sin(twoPi * freq * 2.0 * t) * 0.2) * env
                }
            }
            val clamped = (sample * 0.85 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = clamped.toShort()
        }
        return buffer
    }

    @Suppress("DEPRECATION")
    private fun getVibrator(context: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun vibratePulse(context: Context, loop: Boolean) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val timings = longArrayOf(0, 350, 250, 350, 600)
            val repeat = if (loop) 0 else -1
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, repeat))
            } else {
                vibrator.vibrate(timings, repeat)
            }
        } catch (_: Exception) {
        }
    }

    private fun cancelVibration(context: Context) {
        try {
            getVibrator(context)?.cancel()
        } catch (_: Exception) {
        }
    }
}
