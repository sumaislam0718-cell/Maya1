package com.example.device

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.CustomApiConfig
import com.example.data.MayaEmotion
import com.example.data.PreferredLanguage
import com.example.data.VoiceSourceMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

private const val VOICE_TAG = "LiveVoiceEngine"

class LiveVoiceEngine(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    val customVoiceManager = CustomVoiceManager(context)

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isWakeWordMode = MutableStateFlow(false)
    val isWakeWordMode: StateFlow<Boolean> = _isWakeWordMode.asStateFlow()

    private val _isRecordingDirectAudio = MutableStateFlow(false)
    val isRecordingDirectAudio: StateFlow<Boolean> = _isRecordingDirectAudio.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _speechAmplitude = MutableStateFlow(0f)
    val speechAmplitude: StateFlow<Float> = _speechAmplitude.asStateFlow()

    private val _voiceReadyLabel = MutableStateFlow("বাংলা মেয়ে কণ্ঠ তৈরি হচ্ছে...")
    val voiceReadyLabel: StateFlow<String> = _voiceReadyLabel.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private var pulseJob: Job? = null
    private var wakeRestartJob: Job? = null
    private var wakePartialTriggerJob: Job? = null
    private var directAudioJob: Job? = null
    private var wakeTriggeredThisSession = false
    private var isPausedForSpeechOrTurn = false

    private var currentPitch = 1.32f
    private var currentSpeed = 0.92f
    private var preferredLanguage = PreferredLanguage.BENGALI
    private var voiceSourceMode = VoiceSourceMode.MAYA_FEMININE
    private var customApiConfig = CustomApiConfig()
    private var finalUtteranceId: String? = null

    private var onFinalSpeechCallback: ((String) -> Unit)? = null
    private var onDirectAudioCallback: ((ByteArray) -> Unit)? = null
    private var onWakeTriggeredCallback: ((String) -> Unit)? = null
    private var onDoneSpeakingCallback: (() -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                selectBestFeminineVoice(Locale.forLanguageTag("bn-BD"))
                configureUtteranceListener()
                Log.d(VOICE_TAG, "TTS initialized successfully.")
            } else {
                _voiceReadyLabel.value = "ডিভাইসে ভয়েস পাওয়া যায়নি"
                Log.e(VOICE_TAG, "TTS init failed with status=$status")
            }
        }
    }

    private fun configureUtteranceListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
                if (pulseJob?.isActive != true) {
                    startSpeechWaveAnimation()
                }
            }

            override fun onDone(utteranceId: String?) {
                val expectedFinal = finalUtteranceId
                if (expectedFinal != null && utteranceId != expectedFinal) {
                    return
                }
                _isSpeaking.value = false
                stopSpeechWaveAnimation()
                mainHandler.post {
                    onDoneSpeakingCallback?.invoke()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                stopSpeechWaveAnimation()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
                stopSpeechWaveAnimation()
            }
        })
    }

    private fun selectBestFeminineVoice(targetLocale: Locale) {
        val engine = tts ?: return
        val voices = try {
            engine.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

        val femaleHints = listOf(
            "female", "woman", "girl", "ban", "bnf", "bnd", "bnc", "baa",
            "sfg", "tpf", "iol", "iob", "gba", "sfb", "neural", "wavenet", "studio", "f00", "female-1"
        )
        val maleHints = listOf(
            "-bad", "_bad", "bn-bd-x-bad", "bn-in-x-bnm", "-bnm", "_bnm", "male", "-man", "#male"
        )

        val matchingLangVoices = voices.filter {
            it.locale.language.equals(targetLocale.language, ignoreCase = true)
        }
        val englishVoices = voices.filter {
            it.locale.language.equals("en", ignoreCase = true)
        }

        fun pickFemale(pool: List<Voice>): Voice? {
            val nonMalePool = pool.filter { voice ->
                val name = voice.name.lowercase()
                !maleHints.any { it in name }
            }
            val targetPool = if (nonMalePool.isNotEmpty()) nonMalePool else pool

            return targetPool.sortedByDescending { voice ->
                var score = 0
                val name = voice.name.lowercase()
                if (femaleHints.any { it in name }) score += 40
                if ("neural" in name || "wavenet" in name) score += 15
                if (maleHints.any { it in name }) score -= 80
                if (voice.quality >= Voice.QUALITY_VERY_HIGH) score += 9
                else if (voice.quality >= Voice.QUALITY_HIGH) score += 6
                if (voice.locale.country.equals("BD", true)) score += 8
                if (voice.locale.country.equals("IN", true) && voice.locale.language == "bn") score += 5
                score
            }.firstOrNull()
        }

        val chosen = pickFemale(matchingLangVoices) ?: pickFemale(englishVoices)
        if (chosen != null) {
            engine.voice = chosen
            val langLabel = if (chosen.locale.language == "bn") "বাংলা" else chosen.locale.displayLanguage
            val modeTag = when (voiceSourceMode) {
                VoiceSourceMode.MAYA_FEMININE -> "সুইট মেয়ে কণ্ঠ"
                VoiceSourceMode.UPLOADED_VOICE -> "কাস্টম কণ্ঠ"
                VoiceSourceMode.CUSTOM_TTS_API -> "Voice API"
            }
            _voiceReadyLabel.value = "$modeTag: $langLabel (${if (chosen.quality >= Voice.QUALITY_HIGH) "HD Natural" else "Sweet"})"
        } else {
            val bdResult = engine.setLanguage(Locale.forLanguageTag("bn-BD"))
            if (bdResult == TextToSpeech.LANG_MISSING_DATA || bdResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                val inResult = engine.setLanguage(Locale.forLanguageTag("bn-IN"))
                if (inResult == TextToSpeech.LANG_MISSING_DATA || inResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                    _voiceReadyLabel.value = "সুইট মেয়ে কণ্ঠ (বাংলা TTS প্যাক না থাকলে EN fallback)"
                } else {
                    _voiceReadyLabel.value = "সুইট মেয়ে কণ্ঠ: বাংলা (IN)"
                }
            } else {
                _voiceReadyLabel.value = "সুইট মেয়ে কণ্ঠ: বাংলা (BD)"
            }
        }
        val effectivePitch = if (voiceSourceMode == VoiceSourceMode.MAYA_FEMININE) {
            currentPitch.coerceIn(1.24f, 1.55f)
        } else {
            currentPitch.coerceIn(0.78f, 1.55f)
        }
        engine.setPitch(effectivePitch)
        engine.setSpeechRate(currentSpeed.coerceIn(0.75f, 1.30f))
    }

    private fun selectCustomTunedVoice(targetLocale: Locale, targetPitch: Float) {
        val engine = tts ?: return
        val voices = try {
            engine.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        val matchingLangVoices = voices.filter {
            it.locale.language.equals(targetLocale.language, ignoreCase = true)
        }
        val femaleHints = listOf("female", "woman", "girl", "ban", "bnf", "bnd", "bnc", "f00", "female-1")
        val maleHints = listOf("-bad", "_bad", "bn-bd-x-bad", "bn-in-x-bnm", "-bnm", "_bnm", "male", "-man", "#male")

        val isTargetFemale = targetPitch >= 1.20f
        val chosen = matchingLangVoices.firstOrNull { voice ->
            val name = voice.name.lowercase()
            if (isTargetFemale) {
                femaleHints.any { it in name } && !maleHints.any { it in name }
            } else {
                maleHints.any { it in name }
            }
        } ?: matchingLangVoices.firstOrNull()

        if (chosen != null) {
            engine.voice = chosen
        }
        engine.setPitch(targetPitch.coerceIn(0.75f, 1.60f))
        engine.setSpeechRate(currentSpeed.coerceIn(0.75f, 1.30f))
        _voiceReadyLabel.value = "কাস্টম আপলোড করা কণ্ঠ সক্রিয় (পিচ: ${String.format("%.2f", targetPitch)}x)"
    }

    fun updateVoiceTuning(
        pitch: Float,
        speed: Float,
        language: PreferredLanguage,
        sourceMode: VoiceSourceMode = voiceSourceMode,
        apiConfig: CustomApiConfig = customApiConfig
    ) {
        currentPitch = pitch.coerceIn(0.75f, 1.60f)
        currentSpeed = speed.coerceIn(0.75f, 1.35f)
        preferredLanguage = language
        voiceSourceMode = sourceMode
        customApiConfig = apiConfig
        val effectivePitch = if (voiceSourceMode == VoiceSourceMode.MAYA_FEMININE) {
            currentPitch.coerceIn(1.24f, 1.55f)
        } else {
            currentPitch.coerceIn(0.75f, 1.60f)
        }
        tts?.setPitch(effectivePitch)
        tts?.setSpeechRate(currentSpeed)
    }

    fun speak(
        text: String,
        emotion: MayaEmotion = MayaEmotion.HAPPY,
        onComplete: (() -> Unit)? = null
    ) {
        val cleanText = text
            .replace(Regex("[*_`#~]"), "")
            .replace("।", "। ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanText.isBlank()) {
            onComplete?.invoke()
            return
        }

        if (_isListening.value || _isRecordingDirectAudio.value) {
            pauseRecognizerForTurn()
        }

        onDoneSpeakingCallback = onComplete

        if (voiceSourceMode == VoiceSourceMode.CUSTOM_TTS_API &&
            (customApiConfig.customTtsEndpoint.isNotBlank() || customApiConfig.customTtsApiKey.isNotBlank())
        ) {
            scope.launch {
                val played = customVoiceManager.synthesizeAndPlayCustomTts(
                    text = cleanText,
                    config = customApiConfig,
                    onStarted = {
                        _isSpeaking.value = true
                        startSpeechWaveAnimation()
                    },
                    onCompleted = {
                        _isSpeaking.value = false
                        stopSpeechWaveAnimation()
                        onDoneSpeakingCallback?.invoke()
                    }
                )
                if (!played) {
                    speakWithAndroidTts(cleanText, emotion, onComplete)
                }
            }
            return
        }

        if (voiceSourceMode == VoiceSourceMode.MAYA_FEMININE) {
            scope.launch {
                val played = customVoiceManager.synthesizeAndPlayNaturalBengaliFemaleTts(
                    text = cleanText,
                    onStarted = {
                        _isSpeaking.value = true
                        startSpeechWaveAnimation()
                    },
                    onCompleted = {
                        _isSpeaking.value = false
                        stopSpeechWaveAnimation()
                        onDoneSpeakingCallback?.invoke()
                    }
                )
                if (!played) {
                    speakWithAndroidTts(cleanText, emotion, onComplete)
                }
            }
            return
        }

        speakWithAndroidTts(cleanText, emotion, onComplete)
    }

    private fun speakWithAndroidTts(
        cleanText: String,
        emotion: MayaEmotion,
        onComplete: (() -> Unit)?
    ) {
        val engine = tts
        if (!ttsReady || engine == null) {
            onComplete?.invoke()
            return
        }
        val hasBengaliScript = cleanText.any { it in '\u0980'..'\u09FF' }
        val locale = when {
            hasBengaliScript -> Locale.forLanguageTag("bn-BD")
            preferredLanguage == PreferredLanguage.BENGALI -> Locale.forLanguageTag("bn-BD")
            preferredLanguage == PreferredLanguage.AUTO -> Locale.forLanguageTag("bn-BD")
            else -> Locale.US
        }
        if (voiceSourceMode == VoiceSourceMode.UPLOADED_VOICE) {
            selectCustomTunedVoice(locale, currentPitch)
        } else {
            selectBestFeminineVoice(locale)
        }

        // Emotion-adaptive prosody so Maya's voice sounds expressive, sweet, and alive
        val (pitchMult, speedMult) = when (emotion) {
            MayaEmotion.FLYING_KISS, MayaEmotion.CARING -> 1.02f to 0.94f
            MayaEmotion.LAUGHING, MayaEmotion.EXCITED -> 1.05f to 1.03f
            MayaEmotion.CRYING -> 0.96f to 0.87f
            MayaEmotion.SLEEPY -> 0.97f to 0.88f
            else -> 1.0f to 0.98f
        }
        val basePitch = if (voiceSourceMode == VoiceSourceMode.MAYA_FEMININE) {
            (currentPitch * 1.02f).coerceIn(1.24f, 1.55f)
        } else {
            currentPitch.coerceIn(0.75f, 1.60f)
        }
        engine.setPitch((basePitch * pitchMult).coerceIn(0.75f, 1.65f))
        engine.setSpeechRate((currentSpeed * speedMult).coerceIn(0.75f, 1.30f))

        // Split by sentence punctuation so TTS pauses smoothly like a real human breath
        val phrases = cleanText
            .split(Regex("(?<=[।?!])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(cleanText) }

        val lastId = UUID.randomUUID().toString()
        finalUtteranceId = lastId

        phrases.forEachIndexed { idx, phrase ->
            val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val isLast = idx == phrases.lastIndex
            val uid = if (isLast) lastId else "phrase_${idx}_${UUID.randomUUID()}"
            engine.speak(phrase, queueMode, null, uid)
            if (!isLast) {
                engine.playSilentUtterance(110L, TextToSpeech.QUEUE_ADD, "pause_${idx}_${UUID.randomUUID()}")
            }
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        customVoiceManager.stopPlayback()
        _isSpeaking.value = false
        stopSpeechWaveAnimation()
    }

    fun startWakeWordListening(
        language: PreferredLanguage = preferredLanguage,
        onWakeTriggered: (String) -> Unit
    ) {
        preferredLanguage = language
        onWakeTriggeredCallback = onWakeTriggered
        _isWakeWordMode.value = true
        isPausedForSpeechOrTurn = false
        _voiceError.value = null
        launchWakeWordCaptureSession()
    }

    fun resumeWakeWordIfEnabled() {
        if (_isWakeWordMode.value && !_isSpeaking.value && !_isListening.value && !_isRecordingDirectAudio.value) {
            isPausedForSpeechOrTurn = false
            wakeRestartJob?.cancel()
            wakeRestartJob = scope.launch {
                delay(450L)
                if (_isWakeWordMode.value && !_isSpeaking.value) {
                    launchWakeWordCaptureSession()
                }
            }
        }
    }

    fun stopWakeWordListening() {
        _isWakeWordMode.value = false
        wakeRestartJob?.cancel()
        wakePartialTriggerJob?.cancel()
        stopListening()
    }

    private fun pauseRecognizerForTurn() {
        isPausedForSpeechOrTurn = true
        wakeRestartJob?.cancel()
        wakePartialTriggerJob?.cancel()
        stopListening()
        stopDirectAudioCapture()
    }

    private fun launchWakeWordCaptureSession() {
        if (!_isWakeWordMode.value || _isSpeaking.value || isPausedForSpeechOrTurn) return
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _voiceError.value = "এই ডিভাইসে ওয়েক-ওয়ার্ড স্পিচ সার্ভিস নেই; মাইক বাটনে চাপলে ডাইরেক্ট অডিওতে কথা বলতে পারবে।"
                _isWakeWordMode.value = false
                return@post
            }
            wakeTriggeredThisSession = false
            wakePartialTriggerJob?.cancel()
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _isListening.value = true
                        }

                        override fun onBeginningOfSpeech() = Unit

                        override fun onRmsChanged(rmsdB: Float) {
                            _speechAmplitude.value = ((rmsdB + 2f) / 14f).coerceIn(0.02f, 0.75f)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit

                        override fun onEndOfSpeech() {
                            _isListening.value = false
                            _speechAmplitude.value = 0f
                        }

                        override fun onError(error: Int) {
                            _isListening.value = false
                            _speechAmplitude.value = 0f
                            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                                _isWakeWordMode.value = false
                                _voiceError.value = "মায়া ডাক শোনার জন্য মাইক্রোফোন পারমিশন দাও।"
                                return
                            }
                            if (_isWakeWordMode.value && !isPausedForSpeechOrTurn && !_isSpeaking.value) {
                                scheduleWakeRestart(550L)
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            _isListening.value = false
                            _speechAmplitude.value = 0f
                            wakePartialTriggerJob?.cancel()
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                            _partialTranscript.value = ""

                            val matchedPair = matches
                                .mapNotNull { candidate -> extractAfterWakeWord(candidate)?.let { candidate to it } }
                                .firstOrNull()

                            if (matchedPair != null && !wakeTriggeredThisSession) {
                                wakeTriggeredThisSession = true
                                isPausedForSpeechOrTurn = true
                                onWakeTriggeredCallback?.invoke(matchedPair.second)
                            } else if (_isWakeWordMode.value && !isPausedForSpeechOrTurn && !_isSpeaking.value) {
                                scheduleWakeRestart(240L)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partials = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                .orEmpty()
                            val bestPartial = partials.firstOrNull()?.trim().orEmpty()
                            if (bestPartial.isNotEmpty()) {
                                _partialTranscript.value = bestPartial
                                val matchedCmd = partials.firstNotNullOfOrNull { extractAfterWakeWord(it) }
                                if (matchedCmd != null && !wakeTriggeredThisSession && wakePartialTriggerJob?.isActive != true) {
                                    wakePartialTriggerJob = scope.launch {
                                        delay(680L)
                                        if (!wakeTriggeredThisSession && _isWakeWordMode.value) {
                                            wakeTriggeredThisSession = true
                                            isPausedForSpeechOrTurn = true
                                            stopListening()
                                            val latestCmd = extractAfterWakeWord(_partialTranscript.value) ?: matchedCmd
                                            _partialTranscript.value = ""
                                            onWakeTriggeredCallback?.invoke(latestCmd)
                                        }
                                    }
                                }
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }
                val langTag = if (preferredLanguage == PreferredLanguage.ENGLISH) "en-US" else "bn-BD"
                val intent = buildSpeechIntent(langTag)
                speechRecognizer?.startListening(intent)
                _isListening.value = true
            } catch (e: Exception) {
                Log.w(VOICE_TAG, "Wake-word recognizer cycle error", e)
                _isListening.value = false
                if (_isWakeWordMode.value && !isPausedForSpeechOrTurn) {
                    scheduleWakeRestart(900L)
                }
            }
        }
    }

    private fun scheduleWakeRestart(delayMs: Long) {
        wakeRestartJob?.cancel()
        wakeRestartJob = scope.launch {
            delay(delayMs)
            if (_isWakeWordMode.value && !_isSpeaking.value && !isPausedForSpeechOrTurn) {
                launchWakeWordCaptureSession()
            }
        }
    }

    private fun extractAfterWakeWord(rawText: String): String? {
        if (rawText.isBlank()) return null
        val match = WAKE_WORD_REGEX.find(rawText) ?: return null
        return rawText.substring(match.range.last + 1)
            .trim()
            .trimStart(',', '।', '!', '?', '.', ':')
            .trim()
    }

    fun startListening(
        language: PreferredLanguage = preferredLanguage,
        onAudioFallback: ((ByteArray) -> Unit)? = null,
        onFinalResult: (String) -> Unit
    ) {
        isPausedForSpeechOrTurn = true
        wakeRestartJob?.cancel()
        wakePartialTriggerJob?.cancel()
        onFinalSpeechCallback = onFinalResult
        onDirectAudioCallback = onAudioFallback
        _voiceError.value = null

        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                // Automatic direct AudioRecord fallback so voice commands ALWAYS work!
                if (onAudioFallback != null) {
                    startDirectAudioCapture(onAudioFallback)
                } else {
                    _voiceError.value = "এই ডিভাইসে স্পিচ রিকগনিশন নেই। নিচে লিখে বা ভয়েস রেকর্ড দিয়ে কথা বলো।"
                    _isListening.value = false
                }
                return@post
            }

            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _isListening.value = true
                            _partialTranscript.value = ""
                        }

                        override fun onBeginningOfSpeech() = Unit

                        override fun onRmsChanged(rmsdB: Float) {
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                            _speechAmplitude.value = normalized
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit

                        override fun onEndOfSpeech() {
                            _isListening.value = false
                            _speechAmplitude.value = 0f
                        }

                        override fun onError(error: Int) {
                            _isListening.value = false
                            _speechAmplitude.value = 0f

                            // Fallback to direct WAV mic capture if SpeechRecognizer fails due to network/language/client
                            val shouldFallbackToDirectAudio = onDirectAudioCallback != null && (
                                error == SpeechRecognizer.ERROR_NETWORK ||
                                    error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
                                    error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                                    error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                                    error == SpeechRecognizer.ERROR_SERVER ||
                                    error == SpeechRecognizer.ERROR_CLIENT
                                )
                            if (shouldFallbackToDirectAudio) {
                                Log.w(VOICE_TAG, "SpeechRecognizer error=$error, switching to direct WAV audio capture")
                                startDirectAudioCapture(onDirectAudioCallback!!)
                                return
                            }

                            val msg = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH,
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> null
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "লাইভ কথা বলার জন্য মাইক্রোফোন পারমিশন দরকার।"
                                else -> "ভয়েস বুঝতে সমস্যা হয়েছে ($error)। ডাইরেক্ট অডিওতে বলো বা আবার চাপো।"
                            }
                            _voiceError.value = msg
                            if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                                _isWakeWordMode.value
                            ) {
                                resumeWakeWordIfEnabled()
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            _isListening.value = false
                            _speechAmplitude.value = 0f
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                            val spoken = matches.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                            _partialTranscript.value = ""
                            if (spoken.isNotEmpty()) {
                                onFinalSpeechCallback?.invoke(spoken)
                            } else if (_isWakeWordMode.value) {
                                resumeWakeWordIfEnabled()
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                            if (partial.isNotEmpty()) {
                                _partialTranscript.value = partial
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }

                val langTag = when (language) {
                    PreferredLanguage.BENGALI,
                    PreferredLanguage.AUTO -> "bn-BD"
                    PreferredLanguage.ENGLISH -> "en-US"
                }

                speechRecognizer?.startListening(buildSpeechIntent(langTag))
                _isListening.value = true
            } catch (e: Exception) {
                Log.e(VOICE_TAG, "Failed to start SpeechRecognizer, trying direct audio", e)
                _isListening.value = false
                if (onAudioFallback != null) {
                    startDirectAudioCapture(onAudioFallback)
                } else {
                    _voiceError.value = "মাইক্রোফোন চালু করা যায়নি: ${e.localizedMessage}"
                }
            }
        }
    }

    private fun buildSpeechIntent(langTag: String): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1100L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 750L)
        }
    }

    @SuppressLint("MissingPermission")
    fun startDirectAudioCapture(onWavCaptured: (ByteArray) -> Unit) {
        if (_isRecordingDirectAudio.value) {
            stopDirectAudioCapture()
            return
        }
        directAudioJob?.cancel()
        _voiceError.value = null
        _isListening.value = false
        _isRecordingDirectAudio.value = true
        _partialTranscript.value = "সরাসরি অডিও শুনছি... বলো!"

        directAudioJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            var recorder: AudioRecord? = null
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    withContext(Dispatchers.Main) {
                        _isRecordingDirectAudio.value = false
                        _partialTranscript.value = ""
                        _voiceError.value = "মাইক্রোফোন রেকর্ড চালু করা যায়নি।"
                    }
                    return@launch
                }

                val pcmOut = ByteArrayOutputStream()
                val buf = ByteArray(minBuf)
                recorder.startRecording()

                var heardVoice = false
                var silenceMs = 0L
                val startTime = System.currentTimeMillis()
                val maxRecordMs = 7500L

                while (_isRecordingDirectAudio.value && (System.currentTimeMillis() - startTime) < maxRecordMs) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        pcmOut.write(buf, 0, read)
                        var sumAbs = 0L
                        var i = 0
                        while (i + 1 < read) {
                            val sample = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xFF)).toShort().toInt()
                            sumAbs += abs(sample)
                            i += 2
                        }
                        val avgAmp = sumAbs / (read / 2).coerceAtLeast(1)
                        val norm = (avgAmp / 4500f).coerceIn(0.05f, 1f)
                        _speechAmplitude.value = norm

                        val chunkMs = ((read / 2) * 1000L) / sampleRate
                        if (avgAmp > 550) {
                            heardVoice = true
                            silenceMs = 0L
                        } else if (heardVoice) {
                            silenceMs += chunkMs
                            if (silenceMs >= 1150L) break
                        }
                    }
                }

                try {
                    recorder.stop()
                } catch (_: Exception) {
                }

                val pcmBytes = pcmOut.toByteArray()
                val wavBytes = encodePcmToWav(pcmBytes, sampleRate, 1, 16)
                withContext(Dispatchers.Main) {
                    _isRecordingDirectAudio.value = false
                    _speechAmplitude.value = 0f
                    _partialTranscript.value = ""
                    if (pcmBytes.size > sampleRate / 2) {
                        onWavCaptured(wavBytes)
                    } else {
                        _voiceError.value = "কিছু শোনা যায়নি, আরেকটু জোরে বলো।"
                    }
                }
            } catch (e: Exception) {
                Log.e(VOICE_TAG, "Direct audio recording failed", e)
                withContext(Dispatchers.Main) {
                    _isRecordingDirectAudio.value = false
                    _speechAmplitude.value = 0f
                    _partialTranscript.value = ""
                    _voiceError.value = "ভয়েস রেকর্ড ব্যর্থ হয়েছে: ${e.localizedMessage}"
                }
            } finally {
                try {
                    recorder?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stopDirectAudioCapture() {
        _isRecordingDirectAudio.value = false
    }

    private fun encodePcmToWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val totalDataLen = pcmData.size + 36
        val out = ByteArrayOutputStream(44 + pcmData.size)

        fun writeStr(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeStr("RIFF")
        writeIntLE(totalDataLen)
        writeStr("WAVE")
        writeStr("fmt ")
        writeIntLE(16)
        writeShortLE(1)
        writeShortLE(channels)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(channels * bitsPerSample / 8)
        writeShortLE(bitsPerSample)
        writeStr("data")
        writeIntLE(pcmData.size)
        out.write(pcmData)
        return out.toByteArray()
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            _isListening.value = false
            _speechAmplitude.value = 0f
        }
    }

    fun clearVoiceError() {
        _voiceError.value = null
    }

    private fun startSpeechWaveAnimation() {
        pulseJob?.cancel()
        pulseJob = scope.launch(Dispatchers.Default) {
            var phase = 0f
            while (_isSpeaking.value) {
                phase += 0.35f
                val wave = 0.45f + 0.45f * kotlin.math.abs(sin(phase))
                _speechAmplitude.value = wave
                delay(45L)
            }
            _speechAmplitude.value = 0f
        }
    }

    private fun stopSpeechWaveAnimation() {
        pulseJob?.cancel()
        pulseJob = null
        _speechAmplitude.value = 0f
    }

    fun release() {
        wakeRestartJob?.cancel()
        wakePartialTriggerJob?.cancel()
        directAudioJob?.cancel()
        stopSpeaking()
        stopListening()
        tts?.shutdown()
        mainHandler.post {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
    }

    companion object {
        private val WAKE_WORD_REGEX = Regex(
            "(?:এই\\s+|ও\\s+|হ্যালো\\s+|হাই\\s+|hey\\s+|hi\\s+|hello\\s+)?(?:মায়া|মায়া|মাইয়া|maya|maaya|maiya|mya|mia)",
            RegexOption.IGNORE_CASE
        )
    }
}
