package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MayaAiService
import com.example.data.ActivityLogEntry
import com.example.data.ActivityType
import com.example.data.AmbientSoundType
import com.example.data.ChatMessage
import com.example.data.CustomApiConfig
import com.example.data.CustomMood
import com.example.data.DailyDiaryEntry
import com.example.data.MayaEmotion
import com.example.data.MayaLookConfig
import com.example.data.MayaRepository
import com.example.data.MayaSceneTheme
import com.example.data.MemoryCategory
import com.example.data.MemoryEntry
import com.example.data.MotionState
import com.example.data.PhoneActionType
import com.example.data.PreferredLanguage
import com.example.data.PrivacyLockState
import com.example.data.SandboxWorkItem
import com.example.data.SandboxWorkType
import com.example.data.SpecialDayEntry
import com.example.data.UserProfile
import com.example.data.VoiceSourceMode
import com.example.data.WellnessSessionType
import com.example.device.AmbientAudioEngine
import com.example.device.InstalledAppInfo
import com.example.device.LiveVoiceEngine
import com.example.device.MayaReminderManager
import com.example.device.MotionSensorManager
import com.example.device.MotionSnapshot
import com.example.device.PhoneController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val VM_TAG = "MayaViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

class MayaViewModel(
    private val appContext: Context,
    private val repository: MayaRepository,
    private val aiService: MayaAiService
) : ViewModel() {

    val motionSensorManager = MotionSensorManager(appContext)
    val voiceEngine = LiveVoiceEngine(appContext, viewModelScope)
    val phoneController = PhoneController(appContext)
    val ambientAudioEngine = AmbientAudioEngine(viewModelScope)
    val reminderManager = MayaReminderManager(appContext)

    val profileState: StateFlow<StreamState<UserProfile?>> = repository.observeProfile()
        .map<UserProfile?, StreamState<UserProfile?>> { StreamState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(VM_TAG, "Profile stream error", error)
            emit(StreamState.Error(error.localizedMessage ?: "প্রোফাইল লোড করা যায়নি"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val customMoodsState: StateFlow<StreamState<List<CustomMood>>> = repository.observeCustomMoods()
        .map<List<CustomMood>, StreamState<List<CustomMood>>> { StreamState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(VM_TAG, "Custom moods stream error", error)
            emit(StreamState.Error(error.localizedMessage ?: "কাস্টম মুড লোড করা যায়নি"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val memoriesState: StateFlow<StreamState<List<MemoryEntry>>> = repository.observeMemories()
        .map<List<MemoryEntry>, StreamState<List<MemoryEntry>>> { StreamState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(VM_TAG, "Memories stream error", error)
            emit(StreamState.Error(error.localizedMessage ?: "মেমোরি লোড করা যায়নি"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val activitiesState: StateFlow<StreamState<List<ActivityLogEntry>>> = repository.observeActivities()
        .map<List<ActivityLogEntry>, StreamState<List<ActivityLogEntry>>> { StreamState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(VM_TAG, "Activities stream error", error)
            emit(StreamState.Error(error.localizedMessage ?: "অ্যাক্টিভিটি লোড করা যায়নি"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val messagesState: StateFlow<StreamState<List<ChatMessage>>> = repository.observeMessages()
        .map<List<ChatMessage>, StreamState<List<ChatMessage>>> { StreamState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(VM_TAG, "Messages stream error", error)
            emit(StreamState.Error(error.localizedMessage ?: "চ্যাট লোড করা যায়নি"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val sandboxItemsState: StateFlow<StreamState<List<SandboxWorkItem>>> = repository.observeSandboxItems()
        .map<List<SandboxWorkItem>, StreamState<List<SandboxWorkItem>>> { StreamState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(VM_TAG, "Sandbox stream error", error)
            emit(StreamState.Error(error.localizedMessage ?: "স্যান্ডবক্স লোড করা যায়নি"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val diariesState: StateFlow<StreamState<List<DailyDiaryEntry>>> = repository.observeDiaries()
        .map<List<DailyDiaryEntry>, StreamState<List<DailyDiaryEntry>>> { StreamState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(StreamState.Error(error.localizedMessage ?: "ডায়েরি লোড করা যায়নি"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val specialDaysState: StateFlow<StreamState<List<SpecialDayEntry>>> = repository.observeSpecialDays()
        .map<List<SpecialDayEntry>, StreamState<List<SpecialDayEntry>>> { StreamState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(StreamState.Error(error.localizedMessage ?: "বিশেষ দিন লোড করা যায়নি"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val customApiConfig: StateFlow<CustomApiConfig> = repository.customApiConfig
    val privacyLockState: StateFlow<PrivacyLockState> = repository.privacyLockState
    val lookConfig: StateFlow<MayaLookConfig> = repository.lookConfig
    val dailyStepGoal: StateFlow<Long> = repository.dailyStepGoal
    val ambientSound: StateFlow<AmbientSoundType> = ambientAudioEngine.currentSound

    private val _customBgBitmap = MutableStateFlow<Bitmap?>(null)
    val customBgBitmap: StateFlow<Bitmap?> = _customBgBitmap.asStateFlow()

    private val _wellnessSession = MutableStateFlow(WellnessSessionType.NONE)
    val wellnessSession: StateFlow<WellnessSessionType> = _wellnessSession.asStateFlow()

    private val _wellnessRemainingSec = MutableStateFlow(0)
    val wellnessRemainingSec: StateFlow<Int> = _wellnessRemainingSec.asStateFlow()

    private val _morningReminderEnabled = MutableStateFlow(reminderManager.isMorningCheckInEnabled())
    val morningReminderEnabled: StateFlow<Boolean> = _morningReminderEnabled.asStateFlow()

    private val _waterReminderEnabled = MutableStateFlow(reminderManager.isWaterReminderEnabled())
    val waterReminderEnabled: StateFlow<Boolean> = _waterReminderEnabled.asStateFlow()

    private val _englishPracticeMode = MutableStateFlow(false)
    val englishPracticeMode: StateFlow<Boolean> = _englishPracticeMode.asStateFlow()

    private val _isVideoCallFullscreen = MutableStateFlow(false)
    val isVideoCallFullscreen: StateFlow<Boolean> = _isVideoCallFullscreen.asStateFlow()

    private val _selectedSandboxId = MutableStateFlow<Long?>(null)
    val selectedSandboxId: StateFlow<Long?> = _selectedSandboxId.asStateFlow()

    private val _sandboxCreatedBanner = MutableStateFlow<String?>(null)
    val sandboxCreatedBanner: StateFlow<String?> = _sandboxCreatedBanner.asStateFlow()

    private val _currentEmotion = MutableStateFlow(MayaEmotion.HAPPY)
    val currentEmotion: StateFlow<MayaEmotion> = _currentEmotion.asStateFlow()

    private val _emotionIntensity = MutableStateFlow(0.85f)
    val emotionIntensity: StateFlow<Float> = _emotionIntensity.asStateFlow()

    private val _detectedUserMood = MutableStateFlow("স্বাভাবিক")
    val detectedUserMood: StateFlow<String> = _detectedUserMood.asStateFlow()

    private val _flyingKissNonce = MutableStateFlow(0)
    val flyingKissNonce: StateFlow<Int> = _flyingKissNonce.asStateFlow()

    val isGoodUserMood: StateFlow<Boolean> = combine(
        _detectedUserMood,
        _currentEmotion
    ) { moodText, emo ->
        val positiveMoodKeywords = listOf("আনন্দ", "হাসি", "ভালো", "উচ্ছ্ব", "ভালোবাসা", "খুশি", "মজা")
        positiveMoodKeywords.any { it in moodText } ||
            emo in setOf(MayaEmotion.HAPPY, MayaEmotion.LAUGHING, MayaEmotion.EXCITED, MayaEmotion.FLYING_KISS)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _isLiveLoopActive = MutableStateFlow(false)
    val isLiveLoopActive: StateFlow<Boolean> = _isLiveLoopActive.asStateFlow()

    private val _isVisionEnabled = MutableStateFlow(false)
    val isVisionEnabled: StateFlow<Boolean> = _isVisionEnabled.asStateFlow()

    private val _isFacePresent = MutableStateFlow(false)
    val isFacePresent: StateFlow<Boolean> = _isFacePresent.asStateFlow()

    private val _isFaceRecognized = MutableStateFlow(false)
    val isFaceRecognized: StateFlow<Boolean> = _isFaceRecognized.asStateFlow()

    private val _liveCaption = MutableStateFlow("আমি মায়া! আমাকে 'মায়া' বলে ডাকো, কথা বলো বা সামনে এসো।")
    val liveCaption: StateFlow<String> = _liveCaption.asStateFlow()

    private val _lastActionBanner = MutableStateFlow<String?>(null)
    val lastActionBanner: StateFlow<String?> = _lastActionBanner.asStateFlow()

    private val _aiErrorBanner = MutableStateFlow<String?>(null)
    val aiErrorBanner: StateFlow<String?> = _aiErrorBanner.asStateFlow()

    private val _customApiTestResult = MutableStateFlow<String?>(null)
    val customApiTestResult: StateFlow<String?> = _customApiTestResult.asStateFlow()

    private val _voiceUploadNotice = MutableStateFlow<String?>(null)
    val voiceUploadNotice: StateFlow<String?> = _voiceUploadNotice.asStateFlow()

    private val _batteryStatus = MutableStateFlow(phoneController.getBatteryStatus())
    val batteryStatus: StateFlow<Pair<Int, Boolean>> = _batteryStatus.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    val motionSnapshot: StateFlow<MotionSnapshot> = motionSensorManager.snapshot
    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val isListening: StateFlow<Boolean> = voiceEngine.isListening
    val isRecordingDirectAudio: StateFlow<Boolean> = voiceEngine.isRecordingDirectAudio
    val isWakeWordMode: StateFlow<Boolean> = voiceEngine.isWakeWordMode
    val speechAmplitude: StateFlow<Float> = voiceEngine.speechAmplitude
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val voiceReadyLabel: StateFlow<String> = voiceEngine.voiceReadyLabel
    val voiceError: StateFlow<String?> = voiceEngine.voiceError
    val isTorchOn: StateFlow<Boolean> = phoneController.isTorchOn

    private var lastSyncedProfileEmotion: MayaEmotion? = null
    private var pendingCameraSnapshot: Bitmap? = null
    private var latestFaceSignature: String? = null
    private var lastFaceGreetingMillis: Long = 0L
    private var lastCameraMoodHint: String = ""
    private var wellnessTimerJob: Job? = null
    private var celebratedStepGoalToday = false

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized()
            _installedApps.value = phoneController.listInstalledUserApps()
            loadSavedCustomBgBitmap()
            val todaysSpecial = repository.getTodaysSpecialDays()
            if (todaysSpecial.isNotEmpty()) {
                val first = todaysSpecial.first()
                _currentEmotion.value = MayaEmotion.EXCITED
                _flyingKissNonce.value += 1
                val msg = "শুভ ${first.title}! ${first.wishNote.ifBlank { "আজকের এই বিশেষ দিনে অনেক অনেক শুভেচ্ছা ও ভালোবাসা!" }}"
                _liveCaption.value = msg
                _lastActionBanner.value = "🎉 আজ বিশেষ দিন: ${first.title}"
            }
        }
        viewModelScope.launch {
            combine(profileState, customMoodsState, customApiConfig) { pState, mState, apiCfg ->
                Triple(pState, mState, apiCfg)
            }.collect { (pState, mState, apiCfg) ->
                if (pState is StreamState.Success) {
                    val p = pState.data
                    if (p != null) {
                        val lang = PreferredLanguage.fromRaw(p.preferredLanguage)
                        val sourceMode = VoiceSourceMode.fromRaw(p.voiceSourceMode)
                        val moods = (mState as? StreamState.Success)?.data.orEmpty()
                        val activeMood = moods.firstOrNull { it.id == p.activeCustomMoodId }

                        val effectivePitch = when {
                            sourceMode == VoiceSourceMode.UPLOADED_VOICE && p.customVoiceFilePath.isNotBlank() ->
                                p.customVoicePitchFactor.toFloat()
                            activeMood != null -> activeMood.voicePitch.toFloat()
                            else -> p.voicePitch.toFloat()
                        }
                        val effectiveSpeed = when {
                            sourceMode == VoiceSourceMode.UPLOADED_VOICE && p.customVoiceFilePath.isNotBlank() ->
                                p.customVoiceSpeedFactor.toFloat()
                            activeMood != null -> activeMood.voiceSpeed.toFloat()
                            else -> p.voiceSpeed.toFloat()
                        }

                        voiceEngine.updateVoiceTuning(
                            pitch = effectivePitch,
                            speed = effectiveSpeed,
                            language = lang,
                            sourceMode = sourceMode,
                            apiConfig = apiCfg
                        )
                        if (lastSyncedProfileEmotion == null) {
                            val emo = MayaEmotion.fromRaw(p.currentEmotion)
                            _currentEmotion.value = emo
                            lastSyncedProfileEmotion = emo
                        }
                    }
                }
            }
        }
        motionSensorManager.start { newMotion, sessionSteps ->
            handleMotionTransition(newMotion, sessionSteps)
        }
    }

    private fun handleMotionTransition(newMotion: MotionState, sessionSteps: Long) {
        _batteryStatus.value = phoneController.getBatteryStatus()
        val profile = (profileState.value as? StreamState.Success)?.data
        val autoMood = profile?.autoMoodDetectEnabled ?: true

        if (newMotion == MotionState.SHAKING) {
            _currentEmotion.value = MayaEmotion.SURPRISED
            _emotionIntensity.value = 0.95f
            if (autoMood) _detectedUserMood.value = "চঞ্চল / অস্থির"
            _liveCaption.value = "আরে! ফোনটা এমনভাবে ঝাঁকাচ্ছো কেন?"
        } else if (autoMood && newMotion == MotionState.WALKING) {
            _detectedUserMood.value = "চনমনে ও সক্রিয়"
        }

        val totalSteps = (profile?.totalStepsToday ?: 0L).coerceAtLeast(sessionSteps)
        if (totalSteps >= dailyStepGoal.value && !celebratedStepGoalToday) {
            celebratedStepGoalToday = true
            _currentEmotion.value = MayaEmotion.PROUD
            _lastActionBanner.value = "🏆 অভিনন্দন! আজকের ${dailyStepGoal.value} কদমের লক্ষ্য পূরণ হয়েছে!"
        }
        viewModelScope.launch {
            repository.logActivity(
                activityType = ActivityType.MOVEMENT,
                title = "নড়াচড়া: ${newMotion.bengaliHint}",
                detail = "মায়া দেখেছে তুমি এখন ${newMotion.bengaliHint}।",
                motionState = newMotion,
                emotion = _currentEmotion.value,
                stepDelta = sessionSteps
            )
            repository.updateEmotionAndSteps(_currentEmotion.value, totalSteps)
        }
    }

    fun attachCameraSnapshot(bitmap: Bitmap?) {
        pendingCameraSnapshot = bitmap
    }

    fun setVisionEnabled(enabled: Boolean) {
        _isVisionEnabled.value = enabled
        if (!enabled) {
            pendingCameraSnapshot = null
            _isFacePresent.value = false
            _isFaceRecognized.value = false
            latestFaceSignature = null
            lastCameraMoodHint = ""
        }
    }

    fun onFacePresenceUpdated(
        facePresent: Boolean,
        signatureCsv: String?,
        isSmiling: Boolean,
        requestAutoGreeting: Boolean
    ) {
        _isFacePresent.value = facePresent
        if (!facePresent) {
            _isFaceRecognized.value = false
            return
        }
        if (!signatureCsv.isNullOrBlank()) {
            latestFaceSignature = signatureCsv
        }
        val profile = (profileState.value as? StreamState.Success)?.data
        val autoMood = profile?.autoMoodDetectEnabled ?: true
        if (autoMood) {
            lastCameraMoodHint = if (isSmiling) "ইউজার ক্যামেরায় হাসছে" else "ইউজার শান্তভাবে তাকিয়ে আছে"
            if (isSmiling) {
                _detectedUserMood.value = "হাসিখুশি ও আনন্দিত"
                if (!_isThinking.value && !isSpeaking.value && _currentEmotion.value == MayaEmotion.THINKING) {
                    _currentEmotion.value = MayaEmotion.HAPPY
                }
            }
        }

        val enrolled = profile?.enrolledFaceSignature.orEmpty()
        val matched = when {
            enrolled.isBlank() -> true
            signatureCsv.isNullOrBlank() -> _isFaceRecognized.value
            else -> isFaceSignatureMatch(enrolled, signatureCsv)
        }
        _isFaceRecognized.value = matched

        if (enrolled.isBlank() && !signatureCsv.isNullOrBlank()) {
            viewModelScope.launch {
                repository.saveEnrolledFace(signatureCsv, profile?.displayName ?: "বন্ধু")
            }
        }
    }

    fun onAutoPresenceSnapshot(bitmap: Bitmap, signatureCsv: String?, isSmiling: Boolean) {
        pendingCameraSnapshot = bitmap
        val now = System.currentTimeMillis()
        if (_isThinking.value || voiceEngine.isSpeaking.value || (now - lastFaceGreetingMillis < 22_000L)) {
            return
        }
        lastFaceGreetingMillis = now

        val profile = (profileState.value as? StreamState.Success)?.data
        val enrolled = profile?.enrolledFaceSignature.orEmpty()
        val matched = if (enrolled.isBlank() || signatureCsv.isNullOrBlank()) {
            true
        } else {
            isFaceSignatureMatch(enrolled, signatureCsv)
        }
        _isFaceRecognized.value = matched

        val triggerText = if (matched) {
            if (isSmiling) {
                "আমি তোমার সামনে এলাম আর হাসছি। তুমি কি আমাকে চিনতে পেরেছো?"
            } else {
                "আমি এইমাত্র তোমার সামনে এলাম। তুমি কি আমাকে চিনতে পেরেছো ও আমাদের কথা মনে আছে?"
            }
        } else {
            "কেউ একজন তোমার ক্যামেরার সামনে এসেছে। দেখে বলো কে এবং কী করছে।"
        }

        sendUserMessage(
            text = triggerText,
            cameraFrame = bitmap,
            isPresenceGreeting = true,
            isRecognizedOwner = matched
        )
    }

    fun enrollCurrentFace() {
        val sig = latestFaceSignature
        if (sig.isNullOrBlank()) {
            _aiErrorBanner.value = "প্রথমে ক্যামেরার সামনে তাকাও যাতে মায়া তোমার চেহারা দেখতে পায়।"
            return
        }
        val profile = (profileState.value as? StreamState.Success)?.data
        viewModelScope.launch {
            repository.saveEnrolledFace(sig, profile?.displayName ?: "বন্ধু")
            repository.addMemory(
                fact = "মায়া তোমার মুখের গড়ন চিনে রেখেছে যাতে সামনে এলেই তোমাকে চিনতে পারে।",
                category = MemoryCategory.PERSONAL,
                pinned = true,
                importance = 5L
            )
            _isFaceRecognized.value = true
            _currentEmotion.value = MayaEmotion.PROUD
            val line = "তোমার চেহারা আমার মনে সেভ হয়ে গেছে! এখন থেকে সামনে এলেই আমি তোমাকে চিনে ফেলব।"
            _liveCaption.value = line
            voiceEngine.speak(line) {
                voiceEngine.resumeWakeWordIfEnabled()
            }
        }
    }

    private fun isFaceSignatureMatch(enrolledCsv: String, liveCsv: String): Boolean {
        val a = enrolledCsv.split(",").mapNotNull { it.trim().toDoubleOrNull() }
        val b = liveCsv.split(",").mapNotNull { it.trim().toDoubleOrNull() }
        if (a.size != 4 || b.size != 4) return false
        var sumSq = 0.0
        for (i in 0 until 4) {
            val d = a[i] - b[i]
            sumSq += d * d
        }
        return kotlin.math.sqrt(sumSq) <= 0.36
    }

    fun toggleWakeWordMode(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _aiErrorBanner.value = "'মায়া' ডাক শোনার জন্য মাইক্রোফোন পারমিশন দাও।"
            return
        }
        if (voiceEngine.isWakeWordMode.value) {
            voiceEngine.stopWakeWordListening()
            _liveCaption.value = "ওয়েক-ওয়ার্ড মোড বন্ধ করা হয়েছে।"
        } else {
            val profile = (profileState.value as? StreamState.Success)?.data
            val lang = PreferredLanguage.fromRaw(profile?.preferredLanguage)
            _liveCaption.value = "আমি শুনছি... শুধু 'মায়া' বলে ডাকো, আমি নিজেই কথা বলব!"
            voiceEngine.startWakeWordListening(lang) { remainingCommand ->
                handleWakeWordTriggered(remainingCommand)
            }
        }
    }

    private fun handleWakeWordTriggered(remainingCommand: String) {
        _isLiveLoopActive.value = true
        if (remainingCommand.isNotBlank()) {
            sendUserMessage(remainingCommand, pendingCameraSnapshot)
        } else {
            _currentEmotion.value = MayaEmotion.EXCITED
            _emotionIntensity.value = 0.92f
            val greeting = "হ্যাঁ বন্ধু, বলো! আমি শুনছি, তোমার কী বলার আছে?"
            _liveCaption.value = greeting
            voiceEngine.speak(greeting) {
                if (_isLiveLoopActive.value && !_isThinking.value) {
                    startSingleVoiceCapture()
                }
            }
        }
    }

    fun toggleLiveVoiceMode(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _aiErrorBanner.value = "লাইভ বাংলা কথা বলার জন্য মাইক্রোফোন পারমিশন দাও।"
            return
        }
        // Barge-in: if Maya is speaking during live loop, interrupt her and listen immediately
        if (voiceEngine.isSpeaking.value) {
            voiceEngine.stopSpeaking()
            _isLiveLoopActive.value = true
            startSingleVoiceCapture()
            return
        }
        if (_isLiveLoopActive.value || voiceEngine.isRecordingDirectAudio.value) {
            _isLiveLoopActive.value = false
            voiceEngine.stopListening()
            voiceEngine.stopDirectAudioCapture()
            voiceEngine.stopSpeaking()
            voiceEngine.resumeWakeWordIfEnabled()
        } else {
            _isLiveLoopActive.value = true
            startSingleVoiceCapture()
        }
    }

    fun startDirectVoiceCommand(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _aiErrorBanner.value = "ভয়েস রেকর্ড করার জন্য মাইক্রোফোন পারমিশন দাও।"
            return
        }
        voiceEngine.stopSpeaking()
        voiceEngine.stopListening()
        voiceEngine.startDirectAudioCapture { wavBytes ->
            sendVoiceAudioMessage(wavBytes)
        }
    }

    fun startSingleVoiceCapture() {
        val profile = (profileState.value as? StreamState.Success)?.data
        val lang = PreferredLanguage.fromRaw(profile?.preferredLanguage)
        voiceEngine.stopSpeaking()
        voiceEngine.startListening(
            language = lang,
            onAudioFallback = { wavBytes ->
                sendVoiceAudioMessage(wavBytes)
            },
            onFinalResult = { spokenText ->
                sendUserMessage(spokenText, pendingCameraSnapshot)
            }
        )
    }

    fun sendVoiceAudioMessage(wavBytes: ByteArray) {
        sendUserMessage(
            text = "[Voice Audio] তোমার জন্য ভয়েস মেসেজ",
            cameraFrame = pendingCameraSnapshot,
            audioBytes = wavBytes
        )
    }

    fun runWorkInSandbox(taskPrompt: String) {
        sendUserMessage(
            text = taskPrompt,
            cameraFrame = pendingCameraSnapshot,
            forceSandboxWork = true
        )
    }

    fun sendUserMessage(
        text: String,
        cameraFrame: Bitmap? = pendingCameraSnapshot,
        audioBytes: ByteArray? = null,
        forceSandboxWork: Boolean = false,
        isPresenceGreeting: Boolean = false,
        isRecognizedOwner: Boolean = false
    ) {
        val clean = text.trim()
        if (clean.isEmpty() || _isThinking.value) return

        viewModelScope.launch {
            _aiErrorBanner.value = null
            _sandboxCreatedBanner.value = null
            _isThinking.value = true
            _currentEmotion.value = MayaEmotion.THINKING
            _liveCaption.value = when {
                audioBytes != null -> "তোমার কণ্ঠস্বর মন দিয়ে শুনছি..."
                isPresenceGreeting -> "তোমাকে দেখে চিনছি আর আমাদের কথা মনে করছি..."
                forceSandboxWork -> "স্যান্ডবক্সে তোমার কাজ তৈরি করছি..."
                else -> "ভাবছি..."
            }

            val updatedProfile = repository.recordConversationDay().getOrNull()
            val motion = motionSnapshot.value
            val battery = phoneController.getBatteryStatus()
            _batteryStatus.value = battery

            if (!isPresenceGreeting) {
                repository.addMessage(
                    sender = "USER",
                    text = if (audioBytes != null) "🎤 (ভয়েস কমান্ড)" else clean,
                    emotion = _currentEmotion.value,
                    motionContext = "${motion.motionState.bengaliHint} (${motion.sessionSteps} steps)"
                )
            }

            try {
                val profile = updatedProfile ?: (profileState.value as? StreamState.Success)?.data
                val memories = (memoriesState.value as? StreamState.Success)?.data.orEmpty()
                val activities = (activitiesState.value as? StreamState.Success)?.data.orEmpty()
                val messages = (messagesState.value as? StreamState.Success)?.data.orEmpty()
                val sandboxItems = (sandboxItemsState.value as? StreamState.Success)?.data.orEmpty()
                val moods = (customMoodsState.value as? StreamState.Success)?.data.orEmpty()
                val activeMood = moods.firstOrNull { it.id == (profile?.activeCustomMoodId ?: 0L) }
                val autoMood = profile?.autoMoodDetectEnabled ?: true

                val aiReply = aiService.generateCompanionReply(
                    userMessage = clean,
                    profile = profile,
                    memories = memories,
                    recentActivities = activities,
                    recentMessages = messages,
                    sandboxItems = sandboxItems,
                    currentMotion = motion.motionState,
                    stepsToday = (profile?.totalStepsToday ?: 0L) + motion.sessionSteps,
                    batteryPercent = battery.first,
                    isCharging = battery.second,
                    cameraSnapshot = if (_isVisionEnabled.value || cameraFrame != null) cameraFrame else null,
                    audioBytes = audioBytes,
                    forceSandboxWork = forceSandboxWork,
                    isPresenceGreeting = isPresenceGreeting,
                    isRecognizedOwner = isRecognizedOwner,
                    activeCustomMood = activeMood,
                    autoMoodDetectEnabled = autoMood,
                    detectedCameraMoodHint = lastCameraMoodHint,
                    englishPracticeMode = _englishPracticeMode.value,
                    customApiConfig = customApiConfig.value
                )

                var executedActionLabel: String? = null

                if ((aiReply.actionType == PhoneActionType.SANDBOX_WORK || forceSandboxWork) &&
                    aiReply.sandboxContent.isNotBlank()
                ) {
                    val workType = aiReply.sandboxType ?: SandboxWorkType.DOCUMENT
                    val title = aiReply.sandboxTitle.ifBlank { clean.take(40) }
                    val insertResult = repository.addSandboxWork(
                        title = title,
                        workType = workType,
                        content = aiReply.sandboxContent
                    )
                    insertResult.getOrNull()?.let { newId ->
                        _selectedSandboxId.value = newId
                    }
                    executedActionLabel = "স্যান্ডবক্সে কাজ সম্পন্ন: $title"
                    _sandboxCreatedBanner.value = title
                    repository.logActivity(
                        activityType = ActivityType.SANDBOX,
                        title = "স্যান্ডবক্স কাজ: $title",
                        detail = "${workType.label} তৈরি করা হয়েছে।",
                        motionState = motion.motionState,
                        emotion = aiReply.emotion
                    )
                } else if (aiReply.actionType != PhoneActionType.NONE &&
                    aiReply.actionType != PhoneActionType.SAVE_MEMORY &&
                    aiReply.actionType != PhoneActionType.SANDBOX_WORK
                ) {
                    val execResult = phoneController.execute(aiReply.actionType, aiReply.actionParam)
                    executedActionLabel = execResult.summary
                    _lastActionBanner.value = execResult.summary
                    repository.logActivity(
                        activityType = if (aiReply.actionType == PhoneActionType.OPEN_CAMERA_CHECK || isPresenceGreeting) {
                            ActivityType.VISION
                        } else {
                            ActivityType.PHONE_ACTION
                        },
                        title = if (isPresenceGreeting) {
                            "সামনে আসায় চিনেছি"
                        } else {
                            aiReply.actionType.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
                        },
                        detail = execResult.summary,
                        motionState = motion.motionState,
                        emotion = aiReply.emotion
                    )
                } else if (isPresenceGreeting) {
                    repository.logActivity(
                        activityType = ActivityType.VISION,
                        title = if (isRecognizedOwner) "তোমাকে সামনে দেখে চিনেছি" else "ক্যামেরার সামনে উপস্থিতি",
                        detail = aiReply.replyText.take(160),
                        motionState = motion.motionState,
                        emotion = aiReply.emotion
                    )
                }

                val factToSave = when {
                    aiReply.actionType == PhoneActionType.SAVE_MEMORY && aiReply.actionParam.isNotBlank() -> aiReply.actionParam
                    aiReply.memoryFact.isNotBlank() -> aiReply.memoryFact
                    else -> ""
                }
                if (factToSave.isNotBlank()) {
                    repository.addMemory(
                        fact = factToSave,
                        category = aiReply.memoryCategory,
                        pinned = false,
                        importance = 4L
                    )
                }

                if (autoMood) {
                    _detectedUserMood.value = aiReply.detectedUserMood
                }
                _currentEmotion.value = aiReply.emotion
                _emotionIntensity.value = aiReply.emotionIntensity
                _liveCaption.value = aiReply.replyText

                // Trigger flying kiss when Maya chooses FLYING_KISS or user mood is super happy
                val positiveMoodWords = listOf("আনন্দ", "হাসি", "ভালো", "উচ্ছ্ব", "ভালোবাসা", "খুশি")
                if (aiReply.emotion == MayaEmotion.FLYING_KISS ||
                    positiveMoodWords.any { it in aiReply.detectedUserMood }
                ) {
                    _flyingKissNonce.value += 1
                }

                val totalSteps = (profile?.totalStepsToday ?: 0L) + motion.sessionSteps
                repository.updateEmotionAndSteps(aiReply.emotion, totalSteps)

                repository.addMessage(
                    sender = "MAYA",
                    text = aiReply.replyText,
                    emotion = aiReply.emotion,
                    actionTaken = executedActionLabel,
                    motionContext = motion.motionState.bengaliHint
                )

                _isThinking.value = false

                voiceEngine.speak(aiReply.replyText, aiReply.emotion) {
                    if (_isLiveLoopActive.value) {
                        viewModelScope.launch {
                            delay(150L)
                            if (_isLiveLoopActive.value && !_isThinking.value) {
                                startSingleVoiceCapture()
                            }
                        }
                    } else {
                        voiceEngine.resumeWakeWordIfEnabled()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Companion reply failed", e)
                _isThinking.value = false
                val errMsg = e.localizedMessage.orEmpty()
                _aiErrorBanner.value = when {
                    "firebaseapp" in errMsg.lowercase() ->
                        "Firebase সংযোগ পুনরায় নিশ্চিত করা হয়েছে। আরেকবার বলো বা মেসেজ পাঠাও।"
                    "app check" in errMsg.lowercase() ->
                        "বিল্ট-ইন AI টোকেন সংযোগে সমস্যা হয়েছে। অ্যাপের সেটিংস থেকে কাস্টম Gemini API দিয়েও সরাসরি চালাতে পারো।"
                    else -> e.localizedMessage ?: "এই মুহূর্তে মায়া উত্তর দিতে পারেনি।"
                }
                voiceEngine.resumeWakeWordIfEnabled()
            }
        }
    }

    fun selectCustomMood(mood: CustomMood?) {
        viewModelScope.launch {
            if (mood == null) {
                repository.setMoodPreferences(autoMoodDetect = true, activeCustomMoodId = 0L)
                val line = "অটো মুড ডিটেকশন চালু! এখন আমি তোমার কথা ও চেহারা দেখে মুড বুঝব।"
                _liveCaption.value = line
                voiceEngine.speak(line, MayaEmotion.HAPPY)
            } else {
                val baseEmo = MayaEmotion.fromRaw(mood.baseEmotion)
                _currentEmotion.value = baseEmo
                _emotionIntensity.value = 0.94f
                if (baseEmo == MayaEmotion.FLYING_KISS) {
                    _flyingKissNonce.value += 1
                }
                repository.setMoodPreferences(autoMoodDetect = false, activeCustomMoodId = mood.id)
                val line = if ("গার্লফ্রেন্ড" in mood.name || "girlfriend" in mood.name.lowercase()) {
                    "এই তো জান, আমি তোমার গার্লফ্রেন্ড মুডে চলে এসেছি! এখন থেকে শুধু তোমার মতো করেই আদর দিয়ে কথা বলব।"
                } else {
                    "এখন থেকে আমি '${mood.name}' মুডে তোমার দেওয়া প্রম্পট অনুযায়ী কথা বলব।"
                }
                _liveCaption.value = line
                voiceEngine.speak(line, baseEmo)
            }
        }
    }

    fun toggleAutoMoodDetect(enabled: Boolean) {
        val currentActive = (profileState.value as? StreamState.Success)?.data?.activeCustomMoodId ?: 0L
        viewModelScope.launch {
            repository.setMoodPreferences(
                autoMoodDetect = enabled,
                activeCustomMoodId = if (enabled) 0L else currentActive
            )
        }
    }

    fun createCustomMood(
        name: String,
        stylePrompt: String,
        baseEmotion: MayaEmotion,
        voicePitch: Float,
        voiceSpeed: Float
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.addCustomMood(
                name = name,
                stylePrompt = stylePrompt.ifBlank { "${name} মুডে আন্তরিকভাবে কথা বলো।" },
                baseEmotion = baseEmotion,
                voicePitch = voicePitch.toDouble(),
                voiceSpeed = voiceSpeed.toDouble()
            ).getOrNull()
            if (id != null) {
                repository.setMoodPreferences(autoMoodDetect = false, activeCustomMoodId = id)
                _currentEmotion.value = baseEmotion
                if (baseEmotion == MayaEmotion.FLYING_KISS) {
                    _flyingKissNonce.value += 1
                }
                val line = "নতুন '${name.trim()}' মুড সেভ হয়েছে! এখন আমি এই মুডেই কথা বলব।"
                _liveCaption.value = line
                voiceEngine.speak(line, baseEmotion)
            }
        }
    }

    fun updateCustomMood(
        mood: CustomMood,
        newName: String,
        newPrompt: String,
        baseEmotion: MayaEmotion,
        voicePitch: Float,
        voiceSpeed: Float
    ) {
        viewModelScope.launch {
            repository.updateCustomMood(
                mood = mood,
                newName = newName,
                newPrompt = newPrompt.ifBlank { "${newName.ifBlank { mood.name }} মুডে কথা বলো।" },
                baseEmotion = baseEmotion,
                voicePitch = voicePitch.toDouble(),
                voiceSpeed = voiceSpeed.toDouble()
            )
            repository.setMoodPreferences(autoMoodDetect = false, activeCustomMoodId = mood.id)
            _currentEmotion.value = baseEmotion
            if (baseEmotion == MayaEmotion.FLYING_KISS) {
                _flyingKissNonce.value += 1
            }
            val line = "'${newName.ifBlank { mood.name }}' মুডের নতুন প্রম্পট সেভ করেছি! এখন থেকে সেভাবেই কথা বলব।"
            _liveCaption.value = line
            voiceEngine.speak(line, baseEmotion)
        }
    }

    fun deleteCustomMood(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomMood(id)
        }
    }

    fun uploadCustomVoiceSample(uri: Uri) {
        viewModelScope.launch {
            _voiceUploadNotice.value = "কণ্ঠের অডিও বিশ্লেষণ করা হচ্ছে..."
            val res = voiceEngine.customVoiceManager.importAndAnalyzeVoiceSample(uri)
            res.onSuccess { analysis ->
                repository.saveCustomVoiceProfile(
                    voiceName = analysis.displayName,
                    filePath = analysis.localFilePath,
                    pitchFactor = analysis.estimatedPitchFactor,
                    speedFactor = analysis.estimatedSpeedFactor
                )
                val msg = "কণ্ঠ সেভ হয়েছে (${analysis.displayName}, ~${analysis.estimatedHz}Hz)! এখন মায়া এই কণ্ঠের সুরে কথা বলবে।"
                _voiceUploadNotice.value = msg
                _liveCaption.value = msg
                voiceEngine.speak("হ্যালো বন্ধু! তোমার আপলোড করা কণ্ঠের মতো করে আমি এখন কথা বলছি।")
            }.onFailure { err ->
                _voiceUploadNotice.value = err.localizedMessage ?: "অডিও আপলোড করা যায়নি।"
            }
        }
    }

    fun playUploadedVoiceSample() {
        val path = (profileState.value as? StreamState.Success)?.data?.customVoiceFilePath.orEmpty()
        if (path.isNotBlank()) {
            voiceEngine.stopSpeaking()
            voiceEngine.customVoiceManager.playLocalAudioFile(path)
        }
    }

    fun selectVoiceSourceMode(mode: VoiceSourceMode) {
        viewModelScope.launch {
            repository.setVoiceSourceMode(mode)
        }
    }

    fun saveCustomApiConfig(config: CustomApiConfig) {
        repository.saveCustomApiConfig(config)
        _customApiTestResult.value = "কাস্টম API সেটিংস সেভ করা হয়েছে।"
    }

    fun testCustomApiConnection(config: CustomApiConfig) {
        viewModelScope.launch {
            _customApiTestResult.value = "কানেকশন পরীক্ষা করা হচ্ছে..."
            val result = aiService.testCustomApiConnection(config)
            _customApiTestResult.value = result.fold(
                onSuccess = { "✅ সফল: $it" },
                onFailure = { "❌ ব্যর্থ: ${it.localizedMessage}" }
            )
        }
    }

    fun clearCustomApiNotice() {
        _customApiTestResult.value = null
        _voiceUploadNotice.value = null
    }

    fun triggerEmotionDemo(emotion: MayaEmotion) {
        _currentEmotion.value = emotion
        _emotionIntensity.value = 0.95f
        if (emotion == MayaEmotion.FLYING_KISS) {
            _flyingKissNonce.value += 1
        }
        val line = when (emotion) {
            MayaEmotion.CRYING -> "আমার খুব কষ্ট হচ্ছে। তুমি কি আমার পাশে থাকবে?"
            MayaEmotion.LAUGHING -> "হাহা! তুমি দারুণ মজার কথা বললে, আমার খুব হাসি পাচ্ছে!"
            MayaEmotion.CARING -> "তুমি একদম চিন্তা করো না, আমি সব সময় তোমার পাশে আছি।"
            MayaEmotion.EXCITED -> "দারুণ! চলো আজকে আমরা নতুন কিছু অসাধারণ করি!"
            MayaEmotion.HAPPY -> "তোমাকে দেখে আমার মনটা অনেক ভালো হয়ে গেল!"
            MayaEmotion.SURPRISED -> "ওমা! সত্যি বলছো? এটা তো আমি ভাবতেই পারিনি!"
            MayaEmotion.PROUD -> "শাবাশ! তুমি আজ দারুণ কাজ করেছো!"
            MayaEmotion.SLEEPY -> "একটু ঘুম ঘুম লাগছে, তুমিও একটু বিশ্রাম নাও না।"
            MayaEmotion.THINKING -> "হুম, একটু ভেবে দেখি তোমার জন্য কী করা যায়।"
            MayaEmotion.FLYING_KISS -> "উম্মাহ! তোমার মন ভালো দেখে আমারও খুব খুশি লাগছে, এই নাও মিষ্টি ফ্লাইং কিস!"
        }
        _liveCaption.value = line
        voiceEngine.speak(line, emotion)
        viewModelScope.launch {
            repository.logActivity(
                activityType = ActivityType.EMOTION,
                title = "মায়ার অনুভূতি: ${emotion.bengaliLabel}",
                detail = line,
                motionState = motionSnapshot.value.motionState,
                emotion = emotion
            )
            repository.updateEmotionAndSteps(
                emotion,
                (profileState.value as? StreamState.Success)?.data?.totalStepsToday ?: 0L
            )
        }
    }

    fun selectSandboxItem(id: Long) {
        _selectedSandboxId.value = id
    }

    fun toggleSandboxChecklistLine(item: SandboxWorkItem, lineIndex: Int) {
        viewModelScope.launch {
            repository.toggleSandboxChecklistLine(item, lineIndex)
        }
    }

    fun deleteSandboxItem(id: Long) {
        viewModelScope.launch {
            repository.deleteSandboxItem(id)
            if (_selectedSandboxId.value == id) {
                _selectedSandboxId.value = null
            }
        }
    }

    fun speakText(text: String) {
        voiceEngine.speak(text)
    }

    fun executeManualPhoneAction(actionType: PhoneActionType, param: String = "") {
        val result = phoneController.execute(actionType, param)
        _lastActionBanner.value = result.summary
        val motion = motionSnapshot.value.motionState
        viewModelScope.launch {
            repository.logActivity(
                activityType = ActivityType.PHONE_ACTION,
                title = actionType.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                detail = result.summary,
                motionState = motion,
                emotion = _currentEmotion.value
            )
        }
    }

    fun addManualMemory(fact: String, category: MemoryCategory) {
        viewModelScope.launch {
            repository.addMemory(fact, category, pinned = true, importance = 5L)
        }
    }

    fun toggleMemoryPin(memory: MemoryEntry) {
        viewModelScope.launch {
            repository.toggleMemoryPinned(memory.id, !memory.pinned)
        }
    }

    fun deleteMemory(memoryId: Long) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
        }
    }

    fun saveSettings(
        displayName: String,
        companionName: String,
        preferredLanguage: PreferredLanguage,
        voicePitch: Float,
        voiceSpeed: Float
    ) {
        voiceEngine.updateVoiceTuning(
            pitch = voicePitch,
            speed = voiceSpeed,
            language = preferredLanguage,
            sourceMode = VoiceSourceMode.fromRaw((profileState.value as? StreamState.Success)?.data?.voiceSourceMode),
            apiConfig = customApiConfig.value
        )
        viewModelScope.launch {
            repository.updateProfileSettings(
                displayName = displayName,
                companionName = companionName,
                preferredLanguage = preferredLanguage,
                voicePitch = voicePitch.toDouble(),
                voiceSpeed = voiceSpeed.toDouble()
            )
        }
    }

    fun setPasswordAndLock(password: String) {
        if (password.isBlank()) return
        repository.setPasswordAndMaybeLock(password, armImmediately = true)
        _lastActionBanner.value = "পাসওয়ার্ড লক চালু হয়েছে! একবার আনলক করলে ভেতর থেকে আবার অন না করা পর্যন্ত চিরস্থায়ী আনলক থাকবে।"
    }

    fun lockAppNow() {
        if (repository.lockAppFromInside()) {
            _lastActionBanner.value = "অ্যাপ পাসওয়ার্ড দিয়ে লক করা হয়েছে।"
        }
    }

    fun unlockApp(candidate: String): Boolean {
        return repository.unlockWithPassword(candidate)
    }

    fun clearPasswordLock() {
        repository.clearPasswordLock()
        _lastActionBanner.value = "পাসওয়ার্ড লক মুছে ফেলা হয়েছে।"
    }

    fun updateLookConfig(config: MayaLookConfig) {
        repository.saveLookConfig(config)
    }

    fun setCustomScenePhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = copyAndScaleImageToInternal(uri, "custom_scene_bg.jpg", 768)
            if (savedPath != null) {
                val updated = lookConfig.value.copy(
                    sceneTheme = MayaSceneTheme.CUSTOM_PHOTO,
                    customBackgroundUri = savedPath
                )
                repository.saveLookConfig(updated)
                loadSavedCustomBgBitmap()
                _lastActionBanner.value = "মায়ার ব্যাকগ্রাউন্ড ছবি সেভ হয়েছে!"
            } else {
                _aiErrorBanner.value = "ছবিটি লোড করা যায়নি।"
            }
        }
    }

    private fun loadSavedCustomBgBitmap() {
        val path = lookConfig.value.customBackgroundUri
        if (path.isBlank()) {
            _customBgBitmap.value = null
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = try {
                val f = File(path)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            } catch (_: Exception) {
                null
            }
            _customBgBitmap.value = bmp
        }
    }

    fun analyzePickedPhoto(uri: Uri, modeHint: String = "এই ছবিটা দেখো! যদি পোশাক বা মানুষ হয় তবে প্রশংসা করো, আর যদি কোনো রসিদ বা লেখা/ডকুমেন্ট হয় তবে জরুরি তথ্য পড়ে বুঝিয়ে দিয়ে মেমোরিতে সেভ করো।") {
        viewModelScope.launch {
            val bmp = decodeScaledBitmapFromUri(uri, 768)
            if (bmp == null) {
                _aiErrorBanner.value = "গ্যালারি থেকে ছবিটি পড়া যায়নি।"
                return@launch
            }
            sendUserMessage(text = modeHint, cameraFrame = bmp)
        }
    }

    private suspend fun copyAndScaleImageToInternal(uri: Uri, fileName: String, maxDim: Int): String? =
        withContext(Dispatchers.IO) {
            val bmp = decodeScaledBitmapFromUri(uri, maxDim) ?: return@withContext null
            try {
                val outFile = File(appContext.filesDir, fileName)
                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                }
                outFile.absolutePath
            } catch (_: Exception) {
                null
            }
        }

    private suspend fun decodeScaledBitmapFromUri(uri: Uri, maxDim: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                var sampleSize = 1
                val longest = maxOf(bounds.outWidth, bounds.outHeight)
                while (longest / sampleSize > maxDim) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            } catch (_: Exception) {
                null
            }
        }

    fun toggleAmbientSound(type: AmbientSoundType) {
        ambientAudioEngine.toggleSound(type)
    }

    fun startFocusPomodoro(minutes: Int = 25) {
        wellnessTimerJob?.cancel()
        _wellnessSession.value = WellnessSessionType.FOCUS_POMODORO
        _wellnessRemainingSec.value = minutes * 60
        if (ambientSound.value == AmbientSoundType.NONE) {
            ambientAudioEngine.start(AmbientSoundType.LOFI_CHORD)
        }
        val msg = "দারুণ! ২৫ মিনিটের ফোকাস স্টাডি শুরু হলো, মন দিয়ে কাজ করো, আমি সাথে আছি।"
        _liveCaption.value = msg
        voiceEngine.speak(msg, MayaEmotion.PROUD)
        wellnessTimerJob = viewModelScope.launch {
            while (_wellnessRemainingSec.value > 0) {
                delay(1000L)
                _wellnessRemainingSec.value -= 1
            }
            _wellnessSession.value = WellnessSessionType.NONE
            ambientAudioEngine.stop()
            _currentEmotion.value = MayaEmotion.PROUD
            val doneMsg = "শাবাশ! তোমার ফোকাস সেশন শেষ হয়েছে, এখন ৫ মিনিট একটু বিশ্রাম ও পানি খেয়ে নাও।"
            _liveCaption.value = doneMsg
            _lastActionBanner.value = "⏰ ফোকাস সেশন সম্পন্ন হয়েছে!"
            voiceEngine.speak(doneMsg, MayaEmotion.PROUD)
        }
    }

    fun startSleepMeditation(minutes: Int = 15) {
        wellnessTimerJob?.cancel()
        _wellnessSession.value = WellnessSessionType.SLEEP_MEDITATION
        _wellnessRemainingSec.value = minutes * 60
        ambientAudioEngine.start(AmbientSoundType.RAIN)
        _currentEmotion.value = MayaEmotion.SLEEPY
        val msg = "চোখ বন্ধ করো বন্ধু, গভীর শ্বাস নাও... আমি মৃদু বৃষ্টির শব্দ চালিয়ে দিলাম, $minutes মিনিট পর নিজেই বন্ধ হয়ে যাবে।"
        _liveCaption.value = msg
        voiceEngine.speak(msg, MayaEmotion.SLEEPY)
        wellnessTimerJob = viewModelScope.launch {
            while (_wellnessRemainingSec.value > 0) {
                delay(1000L)
                _wellnessRemainingSec.value -= 1
            }
            _wellnessSession.value = WellnessSessionType.NONE
            ambientAudioEngine.stop()
        }
    }

    fun stopWellnessSession() {
        wellnessTimerJob?.cancel()
        _wellnessSession.value = WellnessSessionType.NONE
        _wellnessRemainingSec.value = 0
        ambientAudioEngine.stop()
    }

    fun toggleMorningReminder(enabled: Boolean) {
        reminderManager.setMorningCheckIn(enabled)
        _morningReminderEnabled.value = enabled
        _lastActionBanner.value = if (enabled) "সকাল ৮:৩০ মিনিটে মর্নিং চেক-ইন চালু হয়েছে!" else "সকালের রিমাইন্ডার বন্ধ হয়েছে।"
    }

    fun toggleWaterReminder(enabled: Boolean) {
        reminderManager.setWaterReminder(enabled)
        _waterReminderEnabled.value = enabled
        _lastActionBanner.value = if (enabled) "প্রতি ২ ঘণ্টায় পানি খাওয়ার রিমাইন্ডার চালু হয়েছে!" else "পানির রিমাইন্ডার বন্ধ হয়েছে।"
    }

    fun testNotificationNow() {
        reminderManager.showImmediateReminder(
            "মায়া তোমার খোঁজ নিচ্ছে 💙",
            "কেমন আছো বন্ধু? একটু পানি খেয়ে নাও তো আর চাইলে কথা বলো!"
        )
        _lastActionBanner.value = "টেস্ট নোটিফিকেশন পাঠানো হয়েছে!"
    }

    fun toggleEnglishPracticeMode() {
        val next = !_englishPracticeMode.value
        _englishPracticeMode.value = next
        val msg = if (next) {
            "ইংরেজি প্র্যাকটিস মোড চালু! এখন আমি বাংলায় বুঝিয়ে তোমার সাথে সুন্দর ইংরেজি বাক্য প্র্যাকটিস করব।"
        } else {
            "সাধারণ বাংলা কথোপকথন মোড চালু হয়েছে।"
        }
        _liveCaption.value = msg
        voiceEngine.speak(msg, MayaEmotion.HAPPY)
    }

    fun setVideoCallFullscreen(enabled: Boolean) {
        _isVideoCallFullscreen.value = enabled
    }

    fun updateDailyStepGoal(newGoal: Long) {
        repository.setDailyStepGoal(newGoal)
    }

    fun generateTodayDiary() {
        viewModelScope.launch {
            _isThinking.value = true
            try {
                val profile = (profileState.value as? StreamState.Success)?.data
                val steps = (profile?.totalStepsToday ?: 0L) + motionSnapshot.value.sessionSteps
                val messages = (messagesState.value as? StreamState.Success)?.data.orEmpty()
                val summary = aiService.generateDailyDiarySummary(
                    moodLabel = _detectedUserMood.value,
                    stepsToday = steps,
                    recentMessages = messages,
                    customApiConfig = customApiConfig.value
                )
                repository.upsertTodayDiary(
                    moodLabel = _detectedUserMood.value,
                    emotion = _currentEmotion.value,
                    stepsCount = steps,
                    summaryText = summary
                )
                _lastActionBanner.value = "আজকের ডায়েরি ও মুড ক্যালেন্ডার সেভ হয়েছে!"
            } catch (e: Exception) {
                _aiErrorBanner.value = e.localizedMessage ?: "ডায়েরি তৈরি করা যায়নি।"
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun addSpecialDay(title: String, monthDay: String, wishNote: String) {
        if (title.isBlank() || monthDay.isBlank()) return
        viewModelScope.launch {
            repository.addSpecialDay(title, monthDay, wishNote)
            _lastActionBanner.value = "বিশেষ দিন সেভ হয়েছে: $title ($monthDay)"
        }
    }

    fun deleteSpecialDay(id: Long) {
        viewModelScope.launch {
            repository.deleteSpecialDay(id)
        }
    }

    fun clearBanners() {
        _lastActionBanner.value = null
        _aiErrorBanner.value = null
        _sandboxCreatedBanner.value = null
        voiceEngine.clearVoiceError()
    }

    override fun onCleared() {
        super.onCleared()
        wellnessTimerJob?.cancel()
        ambientAudioEngine.stop()
        motionSensorManager.stop()
        voiceEngine.release()
    }
}
