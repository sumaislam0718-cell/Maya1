package com.example.device

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.CustomApiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private const val CVOICE_TAG = "CustomVoiceManager"

data class UploadedVoiceAnalysis(
    val displayName: String,
    val localFilePath: String,
    val estimatedPitchFactor: Double,
    val estimatedSpeedFactor: Double,
    val estimatedHz: Int
)

class CustomVoiceManager(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private var mediaPlayer: MediaPlayer? = null

    suspend fun importAndAnalyzeVoiceSample(uri: Uri): Result<UploadedVoiceAnalysis> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveDisplayName(uri) ?: "custom_voice.audio"
            val dir = File(context.filesDir, "custom_voices").apply { mkdirs() }
            val destFile = File(dir, "voice_${System.currentTimeMillis()}.bin")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("অডিও ফাইলটি পড়া যায়নি।")

            val (pitchHz, cadenceFactor) = analyzeAudioPitchAndCadence(destFile.absolutePath)
            // Map human voice fundamental frequency into distinct TTS pitch:
            // Male voices (~85-135Hz) -> 0.80..0.94x (rich deep tone)
            // Neutral/Young (~135-170Hz) -> 0.96..1.18x
            // Female voices (~170-260Hz) -> 1.28..1.48x (sweet feminine tone)
            val pitchFactor = when {
                pitchHz <= 0 -> 1.34
                pitchHz < 130 -> (0.82 + (pitchHz - 85).coerceAtLeast(0) * 0.0020).coerceIn(0.80, 0.94)
                pitchHz < 170 -> (0.96 + (pitchHz - 130) * 0.0022).coerceIn(0.96, 1.18)
                pitchHz < 230 -> (1.28 + (pitchHz - 170) * 0.0022).coerceIn(1.28, 1.45)
                else -> (1.45 + (pitchHz - 230) * 0.0015).coerceIn(1.45, 1.58)
            }
            UploadedVoiceAnalysis(
                displayName = fileName.substringBeforeLast('.').ifBlank { "কাস্টম কণ্ঠ" },
                localFilePath = destFile.absolutePath,
                estimatedPitchFactor = pitchFactor,
                estimatedSpeedFactor = cadenceFactor.coerceIn(0.85, 1.12),
                estimatedHz = pitchHz
            )
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun analyzeAudioPitchAndCadence(path: String): Pair<Int, Double> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(path)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return 185 to 0.96

            extractor.selectTrack(audioTrackIndex)
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 1
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return 185 to 0.96

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var zeroCrossings = 0L
            var totalSamples = 0L
            var voicedFrames = 0L
            var totalFrames = 0L
            var prevSample = 0
            var inputDone = false
            val maxSamplesToAnalyze = sampleRate * 3 // ~3 seconds

            while (totalSamples < maxSamplesToAnalyze) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        val readSize = if (buf != null) extractor.readSampleData(buf, 0) else -1
                        if (readSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, readSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 5000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)
                        val shortCount = info.size / 2
                        var frameEnergy = 0L
                        var i = 0
                        while (i < shortCount) {
                            val s = outBuf.short.toInt()
                            if (i % channelCount == 0) {
                                frameEnergy += abs(s)
                                if ((prevSample >= 0 && s < 0) || (prevSample < 0 && s >= 0)) {
                                    zeroCrossings++
                                }
                                prevSample = s
                                totalSamples++
                            }
                            i++
                        }
                        totalFrames++
                        val avgEnergy = frameEnergy / (shortCount / channelCount).coerceAtLeast(1)
                        if (avgEnergy > 600) voicedFrames++
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    break
                }
            }

            if (totalSamples < 500) return 185 to 0.96
            val durationSec = totalSamples.toDouble() / sampleRate.toDouble()
            // Rough fundamental heuristic scaled from zero-crossings
            val zcrFreq = (zeroCrossings / 2.0) / durationSec
            val estimatedF0 = (zcrFreq * 0.24).toInt().coerceIn(90, 265)
            val activityRatio = if (totalFrames > 0) voicedFrames.toDouble() / totalFrames else 0.5
            val speedFactor = (0.90 + activityRatio * 0.16).coerceIn(0.88, 1.06)
            estimatedF0 to speedFactor
        } catch (e: Exception) {
            Log.w(CVOICE_TAG, "Audio pitch analysis fallback", e)
            185 to 0.96
        } finally {
            try {
                codec?.stop()
                codec?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    fun playLocalAudioFile(
        filePath: String,
        onStarted: () -> Unit = {},
        onCompleted: () -> Unit = {}
    ) {
        stopPlayback()
        val f = File(filePath)
        if (!f.exists()) {
            onCompleted()
            return
        }
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                setOnPreparedListener {
                    onStarted()
                    start()
                }
                setOnCompletionListener {
                    stopPlayback()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    onCompleted()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(CVOICE_TAG, "Failed playing local audio", e)
            onCompleted()
        }
    }

    suspend fun synthesizeAndPlayNaturalBengaliFemaleTts(
        text: String,
        onStarted: () -> Unit,
        onCompleted: () -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val clean = text
            .replace(Regex("[*_`#~]"), "")
            .trim()
            .take(300)
        if (clean.isBlank()) return@withContext false

        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://translate.google.com/translate_tts?ie=UTF-8&tl=bn&client=tw-ob&q=$encoded"

            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile; rv:128.0) Gecko/128.0 Firefox/128.0")
                .header("Accept", "audio/mpeg")
                .build()

            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(CVOICE_TAG, "Natural Bengali female TTS HTTP ${response.code}")
                    return@withContext false
                }
                val bytes = response.body?.bytes() ?: return@withContext false
                if (bytes.size < 512) return@withContext false

                val tempFile = File(context.cacheDir, "maya_female_voice_${System.currentTimeMillis()}.mp3")
                tempFile.writeBytes(bytes)
                withContext(Dispatchers.Main) {
                    playLocalAudioFile(
                        filePath = tempFile.absolutePath,
                        onStarted = onStarted,
                        onCompleted = {
                            tempFile.delete()
                            onCompleted()
                        }
                    )
                }
                true
            }
        } catch (e: Exception) {
            Log.w(CVOICE_TAG, "Natural Bengali female TTS failed; will fallback to on-device TTS", e)
            false
        }
    }

    suspend fun synthesizeAndPlayCustomTts(
        text: String,
        config: CustomApiConfig,
        onStarted: () -> Unit,
        onCompleted: () -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val apiKey = config.customTtsApiKey.trim()
        val voiceId = config.customTtsVoiceId.trim()
        val rawEndpoint = config.customTtsEndpoint.trim()

        if (apiKey.isBlank() && rawEndpoint.isBlank()) return@withContext false

        val isElevenLabs = rawEndpoint.contains("elevenlabs.io", ignoreCase = true) ||
            (rawEndpoint.isBlank() && voiceId.isNotBlank())

        val targetUrl = when {
            isElevenLabs && rawEndpoint.isBlank() ->
                "https://api.elevenlabs.io/v1/text-to-speech/${voiceId.ifBlank { "21m00Tcm4TlvDq8ikWAM" }}"
            isElevenLabs && !rawEndpoint.contains(voiceId) && voiceId.isNotBlank() && rawEndpoint.endsWith("/") ->
                "$rawEndpoint$voiceId"
            else -> rawEndpoint
        }
        if (targetUrl.isBlank()) return@withContext false

        try {
            val jsonPayload = if (isElevenLabs) {
                JSONObject().apply {
                    put("text", text)
                    put("model_id", "eleven_multilingual_v2")
                }.toString()
            } else {
                JSONObject().apply {
                    put("text", text)
                    put("input", text)
                    if (voiceId.isNotBlank()) put("voice", voiceId)
                    put("language", "bn")
                }.toString()
            }

            val reqBuilder = Request.Builder()
                .url(targetUrl)
                .post(jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Accept", "audio/mpeg")

            if (isElevenLabs && apiKey.isNotBlank()) {
                reqBuilder.header("xi-api-key", apiKey)
            } else if (apiKey.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer $apiKey")
            }

            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(CVOICE_TAG, "Custom TTS failed HTTP ${response.code}")
                    return@withContext false
                }
                val bytes = response.body?.bytes() ?: return@withContext false
                if (bytes.isEmpty()) return@withContext false

                val tempFile = File(context.cacheDir, "maya_tts_${System.currentTimeMillis()}.mp3")
                tempFile.writeBytes(bytes)
                withContext(Dispatchers.Main) {
                    playLocalAudioFile(
                        filePath = tempFile.absolutePath,
                        onStarted = onStarted,
                        onCompleted = {
                            tempFile.delete()
                            onCompleted()
                        }
                    )
                }
                true
            }
        } catch (e: Exception) {
            Log.e(CVOICE_TAG, "Custom TTS synthesis error", e)
            false
        }
    }

    fun stopPlayback() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}
