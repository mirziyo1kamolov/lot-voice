package com.example.alarm

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Pure on-device 16-bit PCM synthesizer that generates genuinely LOUD, peak-normalized
 * alarm audio directly on USAGE_ALARM without requiring any external MP3 files.
 */
class LoudAlarmSynthesizer {

    @Volatile
    private var isPlaying = false

    @Volatile
    private var activeTrack: AudioTrack? = null

    private var playbackThread: Thread? = null

    fun startLoop(sound: BuiltInAlarmSound) {
        startInternal(sound, durationMillis = null)
    }

    fun playPreview(sound: BuiltInAlarmSound, durationMillis: Long = 2200L) {
        startInternal(sound, durationMillis = durationMillis)
    }

    fun stop() {
        isPlaying = false
        runCatching {
            activeTrack?.pause()
            activeTrack?.flush()
            activeTrack?.stop()
            activeTrack?.release()
        }
        activeTrack = null
        playbackThread = null
    }

    private fun startInternal(sound: BuiltInAlarmSound, durationMillis: Long?) {
        stop()
        isPlaying = true
        val sampleRate = 22050
        val cycleSamples = ((sampleRate * sound.cycleMs) / 1000).coerceAtLeast(1024)
        val pcmBuffer = synthesizeCycle(sound, sampleRate, cycleSamples)

        playbackThread = thread(name = "uygon_loud_synth_${sound.id}", isDaemon = true) {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(cycleSamples * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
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
                    .setBufferSizeInBytes(maxOf(minBuf, pcmBuffer.size * 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@thread

            activeTrack = track
            runCatching {
                track.setVolume(1.0f)
                track.play()
                val startMs = System.currentTimeMillis()
                while (isPlaying) {
                    if (durationMillis != null && System.currentTimeMillis() - startMs >= durationMillis) {
                        break
                    }
                    track.write(pcmBuffer, 0, pcmBuffer.size)
                }
            }
            if (activeTrack === track) {
                isPlaying = false
                runCatching {
                    track.stop()
                    track.release()
                }
                activeTrack = null
            }
        }
    }

    private fun synthesizeCycle(
        sound: BuiltInAlarmSound,
        sampleRate: Int,
        samples: Int
    ): ShortArray {
        val out = ShortArray(samples)
        var phase = 0.0
        var phase2 = 0.0
        val twoPi = 2.0 * PI

        for (i in 0 until samples) {
            val tNorm = i.toDouble() / samples.toDouble()
            val raw: Double = when (sound.waveform) {
                AlarmWaveform.SIREN_SWEEP -> {
                    val tri = if (tNorm < 0.5) tNorm * 2.0 else (1.0 - tNorm) * 2.0
                    val freq = sound.baseFreqHz + (sound.secondFreqHz - sound.baseFreqHz) * tri
                    phase += twoPi * freq / sampleRate
                    // Mix fundamental + 3rd harmonic for piercing alarm presence
                    0.78 * sin(phase) + 0.35 * sin(phase * 3.0)
                }

                AlarmWaveform.EMERGENCY_WAIL -> {
                    val sweep = 0.5 - 0.5 * kotlin.math.cos(twoPi * tNorm)
                    val freq = sound.baseFreqHz + (sound.secondFreqHz - sound.baseFreqHz) * sweep
                    phase += twoPi * freq / sampleRate
                    0.8 * sin(phase) + 0.4 * sin(phase * 2.0) + 0.25 * sin(phase * 3.0)
                }

                AlarmWaveform.DUAL_TONE -> {
                    val freq = if (tNorm < 0.5) sound.baseFreqHz else sound.secondFreqHz
                    phase += twoPi * freq / sampleRate
                    val sq = if (sin(phase) >= 0.0) 1.0 else -1.0
                    0.65 * sq + 0.35 * sin(phase)
                }

                AlarmWaveform.SQUARE_PULSE -> {
                    val gate = if (tNorm < sound.pulseDuty) 1.0 else 0.0
                    phase += twoPi * sound.baseFreqHz / sampleRate
                    val sq = if (sin(phase) >= 0.0) 1.0 else -1.0
                    gate * (0.75 * sq + 0.25 * sin(phase * 2.0))
                }

                AlarmWaveform.BELL_CLANG -> {
                    val burst = (tNorm * 2.0) % 1.0
                    val env = kotlin.math.exp(-burst * 2.8)
                    phase += twoPi * sound.baseFreqHz / sampleRate
                    phase2 += twoPi * sound.secondFreqHz / sampleRate
                    val metallic = 0.65 * sin(phase) + 0.55 * sin(phase2) + 0.35 * sin(phase * 2.71)
                    env * metallic
                }

                AlarmWaveform.FOG_HORN -> {
                    val env = when {
                        tNorm < 0.05 -> tNorm / 0.05
                        tNorm > 0.80 -> ((1.0 - tNorm) / 0.20).coerceAtLeast(0.0)
                        else -> 1.0
                    }
                    phase += twoPi * sound.baseFreqHz / sampleRate
                    phase2 += twoPi * sound.secondFreqHz / sampleRate
                    val brass = (0.55 * sin(phase) + 0.45 * sin(phase2) +
                        0.40 * sin(phase * 2.0) + 0.30 * sin(phase2 * 2.0) +
                        0.28 * sin(phase * 3.0))
                    env * brass
                }

                AlarmWaveform.RADAR_BEEP -> {
                    val gate = if (tNorm < sound.pulseDuty) 1.0 else 0.0
                    phase += twoPi * sound.baseFreqHz / sampleRate
                    phase2 += twoPi * sound.secondFreqHz / sampleRate
                    gate * (0.72 * sin(phase) + 0.38 * sin(phase2))
                }

                AlarmWaveform.SAW_RISER -> {
                    val freq = sound.baseFreqHz + (sound.secondFreqHz - sound.baseFreqHz) * tNorm
                    phase += (freq / sampleRate)
                    val saw = 2.0 * (phase - kotlin.math.floor(phase + 0.5))
                    0.85 * saw + 0.25 * sin(phase * twoPi)
                }

                AlarmWaveform.STACCATO_ALARM -> {
                    val sub = (tNorm * 3.0) % 1.0
                    val gate = if (sub < sound.pulseDuty) 1.0 else 0.0
                    val freq = if (tNorm < 0.66) sound.baseFreqHz else sound.secondFreqHz
                    phase += twoPi * freq / sampleRate
                    val sq = if (sin(phase) >= 0.0) 1.0 else -1.0
                    gate * (0.8 * sq + 0.3 * sin(phase * 2.0))
                }

                AlarmWaveform.SONAR_PING -> {
                    val env = kotlin.math.exp(-tNorm * 3.4)
                    phase += twoPi * sound.baseFreqHz / sampleRate
                    phase2 += twoPi * sound.secondFreqHz / sampleRate
                    env * (0.78 * sin(phase) + 0.45 * sin(phase2))
                }
            }

            // Soft-clipping loudness maximizer for full punchy volume without harsh crackle
            val boosted = tanh(raw * 1.85)
            out[i] = (boosted * 32400.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
