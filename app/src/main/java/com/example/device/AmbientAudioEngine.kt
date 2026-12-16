package com.example.device

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.AmbientSoundType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class AmbientAudioEngine(
    private val scope: CoroutineScope
) {
    private val _currentSound = MutableStateFlow(AmbientSoundType.NONE)
    val currentSound: StateFlow<AmbientSoundType> = _currentSound.asStateFlow()

    private var playJob: Job? = null

    fun toggleSound(type: AmbientSoundType) {
        if (_currentSound.value == type || type == AmbientSoundType.NONE) {
            stop()
        } else {
            start(type)
        }
    }

    fun start(type: AmbientSoundType) {
        stop()
        if (type == AmbientSoundType.NONE) return
        _currentSound.value = type

        playJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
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
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                _currentSound.value = AmbientSoundType.NONE
                return@launch
            }

            try {
                track.play()
                val buf = ShortArray(minBuf / 2)
                var sampleIndex = 0L
                var b0 = 0.0
                var b1 = 0.0
                var b2 = 0.0
                val rng = Random(System.currentTimeMillis())

                while (isActive && _currentSound.value == type) {
                    for (i in buf.indices) {
                        val t = sampleIndex.toDouble() / sampleRate
                        val rawSample = when (type) {
                            AmbientSoundType.RAIN -> {
                                // Smooth pink-filtered soft rain noise + tiny drop shimmer
                                val white = rng.nextDouble() * 2.0 - 1.0
                                b0 = 0.997 * b0 + white * 0.029
                                b1 = 0.985 * b1 + white * 0.032
                                b2 = 0.950 * b2 + white * 0.048
                                (b0 + b1 + b2) * 0.28
                            }
                            AmbientSoundType.NIGHT_CRICKETS -> {
                                // Gentle wind + intermittent soft night cricket trill
                                val white = rng.nextDouble() * 2.0 - 1.0
                                b0 = 0.992 * b0 + white * 0.015
                                val cycle = t % 2.4
                                val chirp = if (cycle < 0.35) {
                                    sin(2.0 * PI * 3650.0 * t) *
                                        (0.5 + 0.5 * sin(2.0 * PI * 18.0 * t)) * 0.035
                                } else 0.0
                                b0 * 0.45 + chirp
                            }
                            AmbientSoundType.LOFI_CHORD -> {
                                // Warm ambient Am7 pad chord with gentle tremolo
                                val env = 0.72 + 0.28 * sin(2.0 * PI * 0.12 * t)
                                val pad = sin(2.0 * PI * 220.0 * t) * 0.35 +
                                    sin(2.0 * PI * 261.63 * t) * 0.25 +
                                    sin(2.0 * PI * 329.63 * t) * 0.22 +
                                    sin(2.0 * PI * 392.00 * t) * 0.18
                                pad * env * 0.16
                            }
                            AmbientSoundType.BREATHING -> {
                                // 10-second calm inhale/exhale ocean-swell modulation
                                val breathPhase = (t % 10.0) / 10.0
                                val swell = if (breathPhase < 0.4) {
                                    breathPhase / 0.4
                                } else {
                                    1.0 - ((breathPhase - 0.4) / 0.6)
                                }
                                val white = rng.nextDouble() * 2.0 - 1.0
                                b0 = 0.994 * b0 + white * 0.022
                                (b0 * 0.55 + sin(2.0 * PI * 174.0 * t) * 0.06) * (0.2 + 0.8 * swell)
                            }
                            AmbientSoundType.NONE -> 0.0
                        }
                        val pcm = (rawSample.coerceIn(-0.9, 0.9) * Short.MAX_VALUE).toInt().toShort()
                        buf[i] = pcm
                        sampleIndex++
                    }
                    track.write(buf, 0, buf.size)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stop() {
        _currentSound.value = AmbientSoundType.NONE
        playJob?.cancel()
        playJob = null
    }
}
