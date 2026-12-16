package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val API_PREFS_NAME = "maya_custom_api_prefs"
private const val LOCK_PREFS_NAME = "maya_privacy_lock_prefs"

class MayaRepository(
    private val db: MayaDatabase,
    appContext: Context? = null
) {
    constructor(context: Context) : this(MayaDatabase.getInstance(context), context.applicationContext)

    private val prefs = appContext?.getSharedPreferences(API_PREFS_NAME, Context.MODE_PRIVATE)
    private val lockPrefs = appContext?.getSharedPreferences(LOCK_PREFS_NAME, Context.MODE_PRIVATE)

    private val _customApiConfig = MutableStateFlow(loadCustomApiConfigFromPrefs())
    val customApiConfig: StateFlow<CustomApiConfig> = _customApiConfig.asStateFlow()

    private val _privacyLockState = MutableStateFlow(loadPrivacyLockState())
    val privacyLockState: StateFlow<PrivacyLockState> = _privacyLockState.asStateFlow()

    private val _lookConfig = MutableStateFlow(loadLookConfigFromPrefs())
    val lookConfig: StateFlow<MayaLookConfig> = _lookConfig.asStateFlow()

    private val _dailyStepGoal = MutableStateFlow(prefs?.getLong("daily_step_goal", 4000L) ?: 4000L)
    val dailyStepGoal: StateFlow<Long> = _dailyStepGoal.asStateFlow()

    private fun sha256(raw: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun loadPrivacyLockState(): PrivacyLockState {
        val lp = lockPrefs ?: return PrivacyLockState()
        val hash = lp.getString("password_hash", "").orEmpty()
        val armed = lp.getBoolean("lock_armed", false)
        return PrivacyLockState(
            hasPassword = hash.isNotBlank(),
            isLockedNow = hash.isNotBlank() && armed
        )
    }

    /**
     * Sets or updates the single app password and arms the lock immediately if [armImmediately] is true.
     */
    fun setPasswordAndMaybeLock(rawPassword: String, armImmediately: Boolean) {
        val clean = rawPassword.trim()
        if (clean.isEmpty()) return
        val hash = sha256(clean)
        lockPrefs?.edit()?.apply {
            putString("password_hash", hash)
            putBoolean("lock_armed", armImmediately)
            apply()
        }
        _privacyLockState.value = PrivacyLockState(
            hasPassword = true,
            isLockedNow = armImmediately
        )
    }

    /**
     * Arms (locks) the app using the existing password from inside Settings.
     */
    fun lockAppFromInside(): Boolean {
        val hash = lockPrefs?.getString("password_hash", "").orEmpty()
        if (hash.isBlank()) return false
        lockPrefs?.edit()?.putBoolean("lock_armed", true)?.apply()
        _privacyLockState.value = PrivacyLockState(hasPassword = true, isLockedNow = true)
        return true
    }

    /**
     * Verifies password. When verified, unlocks persistently ("sara jibon unlock") until manually locked again from inside!
     */
    fun unlockWithPassword(candidate: String): Boolean {
        val savedHash = lockPrefs?.getString("password_hash", "").orEmpty()
        if (savedHash.isBlank()) return true
        val matches = sha256(candidate.trim()) == savedHash
        if (matches) {
            lockPrefs?.edit()?.putBoolean("lock_armed", false)?.apply()
            _privacyLockState.value = PrivacyLockState(hasPassword = true, isLockedNow = false)
        }
        return matches
    }

    fun clearPasswordLock() {
        lockPrefs?.edit()?.apply {
            remove("password_hash")
            putBoolean("lock_armed", false)
            apply()
        }
        _privacyLockState.value = PrivacyLockState(hasPassword = false, isLockedNow = false)
    }

    private fun loadLookConfigFromPrefs(): MayaLookConfig {
        val p = prefs ?: return MayaLookConfig()
        val scene = MayaSceneTheme.entries.firstOrNull { it.name == p.getString("look_scene", "") }
            ?: MayaSceneTheme.COSMIC_NIGHT
        val hair = MayaHairStyle.entries.firstOrNull { it.name == p.getString("look_hair", "") }
            ?: MayaHairStyle.FLOWING_LONG
        val dress = MayaDressPalette.entries.firstOrNull { it.name == p.getString("look_dress", "") }
            ?: MayaDressPalette.PLUM_ROSE
        val acc = MayaAccessory.entries.firstOrNull { it.name == p.getString("look_acc", "") }
            ?: MayaAccessory.PEARL_PENDANT
        return MayaLookConfig(
            sceneTheme = scene,
            customBackgroundUri = p.getString("look_bg_uri", "") ?: "",
            hairStyle = hair,
            dressPalette = dress,
            accessory = acc
        )
    }

    fun saveLookConfig(config: MayaLookConfig) {
        prefs?.edit()?.apply {
            putString("look_scene", config.sceneTheme.name)
            putString("look_bg_uri", config.customBackgroundUri)
            putString("look_hair", config.hairStyle.name)
            putString("look_dress", config.dressPalette.name)
            putString("look_acc", config.accessory.name)
            apply()
        }
        _lookConfig.value = config
    }

    fun setDailyStepGoal(goal: Long) {
        val clamped = goal.coerceIn(500L, 50_000L)
        prefs?.edit()?.putLong("daily_step_goal", clamped)?.apply()
        _dailyStepGoal.value = clamped
    }

    private fun loadCustomApiConfigFromPrefs(): CustomApiConfig {
        val p = prefs ?: return CustomApiConfig()
        return CustomApiConfig(
            provider = CustomApiProvider.fromRaw(p.getString("provider", CustomApiProvider.BUILTIN_GEMINI.name)),
            baseUrl = p.getString("base_url", "") ?: "",
            apiKey = p.getString("api_key", "") ?: "",
            modelName = p.getString("model_name", "") ?: "",
            customTtsEndpoint = p.getString("tts_endpoint", "") ?: "",
            customTtsApiKey = p.getString("tts_api_key", "") ?: "",
            customTtsVoiceId = p.getString("tts_voice_id", "") ?: ""
        )
    }

    fun saveCustomApiConfig(config: CustomApiConfig) {
        prefs?.edit()?.apply {
            putString("provider", config.provider.name)
            putString("base_url", config.baseUrl.trim())
            putString("api_key", config.apiKey.trim())
            putString("model_name", config.modelName.trim())
            putString("tts_endpoint", config.customTtsEndpoint.trim())
            putString("tts_api_key", config.customTtsApiKey.trim())
            putString("tts_voice_id", config.customTtsVoiceId.trim())
            apply()
        }
        _customApiConfig.value = config.copy(
            baseUrl = config.baseUrl.trim(),
            apiKey = config.apiKey.trim(),
            modelName = config.modelName.trim(),
            customTtsEndpoint = config.customTtsEndpoint.trim(),
            customTtsApiKey = config.customTtsApiKey.trim(),
            customTtsVoiceId = config.customTtsVoiceId.trim()
        )
    }

    fun observeProfile(): Flow<UserProfile?> = db.profileDao().observeProfile()

    suspend fun ensureProfileInitialized(): Result<Unit> = runCatching {
        val existing = db.profileDao().getProfileOnce()
        val now = System.currentTimeMillis()
        val todayKey = dateKeyFor(now)
        if (existing == null) {
            db.profileDao().upsertProfile(
                UserProfile(
                    id = 1,
                    displayName = "বন্ধু",
                    companionName = "মায়া",
                    preferredLanguage = PreferredLanguage.BENGALI.name,
                    voicePitch = 1.34,
                    voiceSpeed = 0.92,
                    voiceSourceMode = VoiceSourceMode.MAYA_FEMININE.name,
                    autoMoodDetectEnabled = true,
                    currentEmotion = MayaEmotion.HAPPY.name,
                    totalStepsToday = 0L,
                    firstMetMillis = now,
                    lastTalkedDateKey = todayKey,
                    activeDaysCount = 1,
                    currentStreakDays = 1,
                    totalMessagesSent = 0L,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        } else if (existing.voicePitch < 1.25) {
            // Automatically upgrade legacy pitch from SQLite to sweet feminine voice
            db.profileDao().upsertProfile(
                existing.copy(
                    voicePitch = 1.34,
                    voiceSpeed = 0.92,
                    updatedAtMillis = now
                )
            )
        }
        val existingMoods = db.customMoodDao().getMoodsOnce()
        existingMoods.forEach { mood ->
            if (mood.voicePitch < 1.25) {
                val upgraded = when {
                    "গার্লফ্রেন্ড" in mood.name -> 1.35
                    "নরমাল" in mood.name -> 1.32
                    "মিষ্টি" in mood.name -> 1.36
                    "মজার" in mood.name -> 1.38
                    else -> 1.30
                }
                db.customMoodDao().updateMood(mood.copy(voicePitch = upgraded))
            }
        }
        val existingMoodNames = existingMoods.map { it.name }.toSet()
        val defaultMoods = listOf(
            CustomMood(
                name = "গার্লফ্রেন্ড মুড",
                stylePrompt = "তুমি ইউজারের একদম মিষ্টি, রোমান্টিক ও যত্নশীল গার্লফ্রেন্ড। আদর করে 'জান' বা 'বাবু' বলে ডাকবে, ভালোবাসা ভরা কথা বলবে এবং মাঝে মাঝে ফ্লাইং কিস দেবে।",
                baseEmotion = MayaEmotion.FLYING_KISS.name,
                voicePitch = 1.34,
                voiceSpeed = 0.90,
                createdAtMillis = now + 2000L
            ),
            CustomMood(
                name = "নরমাল মুড",
                stylePrompt = "স্বাভাবিক, ভদ্র, শান্ত ও বন্ধুত্বপূর্ণ নরমাল মুডে সহজভাবে সব প্রশ্নের উত্তর দাও।",
                baseEmotion = MayaEmotion.HAPPY.name,
                voicePitch = 1.30,
                voiceSpeed = 0.93,
                createdAtMillis = now + 1000L
            ),
            CustomMood(
                name = "মিষ্টি ও আদুরে",
                stylePrompt = "অনেক আদর, যত্ন আর মিষ্টি হাসিখুশি মেয়েলি ভঙ্গিতে কথা বলো।",
                baseEmotion = MayaEmotion.CARING.name,
                voicePitch = 1.36,
                voiceSpeed = 0.89,
                createdAtMillis = now
            ),
            CustomMood(
                name = "দুষ্টুমি ও মজার",
                stylePrompt = "বন্ধুর মতো মজা, খুনসুটি আর প্রাণবন্ত হাসি নিয়ে কথা বলো।",
                baseEmotion = MayaEmotion.LAUGHING.name,
                voicePitch = 1.38,
                voiceSpeed = 0.96,
                createdAtMillis = now - 1000L
            ),
            CustomMood(
                name = "কাজের ও ফোকাসড",
                stylePrompt = "বুদ্ধিমান, গোছানো এবং দ্রুত কাজের সমাধান দেওয়ার মুডে কথা বলো।",
                baseEmotion = MayaEmotion.PROUD.name,
                voicePitch = 1.28,
                voiceSpeed = 0.95,
                createdAtMillis = now - 2000L
            )
        )
        defaultMoods.forEach { preset ->
            if (preset.name !in existingMoodNames) {
                db.customMoodDao().insertMood(preset)
            }
        }
    }

    suspend fun recordConversationDay(): Result<UserProfile> = runCatching {
        val now = System.currentTimeMillis()
        val todayKey = dateKeyFor(now)
        val yesterdayKey = dateKeyFor(now - 86_400_000L)
        val existing = db.profileDao().getProfileOnce() ?: UserProfile(
            firstMetMillis = now,
            lastTalkedDateKey = todayKey,
            activeDaysCount = 1,
            currentStreakDays = 1
        )
        val firstMet = if (existing.firstMetMillis > 0L) existing.firstMetMillis else now
        val (newActiveDays, newStreak) = when {
            existing.lastTalkedDateKey.isBlank() -> 1 to 1
            existing.lastTalkedDateKey == todayKey -> existing.activeDaysCount.coerceAtLeast(1) to existing.currentStreakDays.coerceAtLeast(1)
            existing.lastTalkedDateKey == yesterdayKey -> (existing.activeDaysCount + 1) to (existing.currentStreakDays + 1)
            else -> (existing.activeDaysCount + 1) to 1
        }
        val updated = existing.copy(
            firstMetMillis = firstMet,
            lastTalkedDateKey = todayKey,
            activeDaysCount = newActiveDays,
            currentStreakDays = newStreak,
            totalMessagesSent = existing.totalMessagesSent + 1L,
            updatedAtMillis = now
        )
        db.profileDao().upsertProfile(updated)
        updated
    }

    suspend fun saveEnrolledFace(signatureCsv: String, description: String = "বন্ধু"): Result<Unit> = runCatching {
        val existing = db.profileDao().getProfileOnce() ?: UserProfile()
        db.profileDao().upsertProfile(
            existing.copy(
                enrolledFaceSignature = signatureCsv.trim().take(240),
                enrolledFaceDescription = description.trim().take(200),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveCustomVoiceProfile(
        voiceName: String,
        filePath: String,
        pitchFactor: Double,
        speedFactor: Double
    ): Result<Unit> = runCatching {
        val existing = db.profileDao().getProfileOnce() ?: UserProfile()
        db.profileDao().upsertProfile(
            existing.copy(
                voiceSourceMode = VoiceSourceMode.UPLOADED_VOICE.name,
                customVoiceName = voiceName.trim().ifBlank { "কাস্টম কণ্ঠ" }.take(60),
                customVoiceFilePath = filePath,
                customVoicePitchFactor = pitchFactor.coerceIn(0.75, 1.45),
                customVoiceSpeedFactor = speedFactor.coerceIn(0.8, 1.25),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun setVoiceSourceMode(mode: VoiceSourceMode): Result<Unit> = runCatching {
        val existing = db.profileDao().getProfileOnce() ?: UserProfile()
        db.profileDao().upsertProfile(
            existing.copy(
                voiceSourceMode = mode.name,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun setMoodPreferences(
        autoMoodDetect: Boolean,
        activeCustomMoodId: Long
    ): Result<Unit> = runCatching {
        val existing = db.profileDao().getProfileOnce() ?: UserProfile()
        db.profileDao().upsertProfile(
            existing.copy(
                autoMoodDetectEnabled = autoMoodDetect,
                activeCustomMoodId = activeCustomMoodId,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateProfileSettings(
        displayName: String,
        companionName: String,
        preferredLanguage: PreferredLanguage,
        voicePitch: Double,
        voiceSpeed: Double
    ): Result<Unit> = runCatching {
        val existing = db.profileDao().getProfileOnce() ?: UserProfile()
        val updated = existing.copy(
            displayName = displayName.trim().ifBlank { "বন্ধু" }.take(60),
            companionName = companionName.trim().ifBlank { "মায়া" }.take(30),
            preferredLanguage = preferredLanguage.name,
            voicePitch = voicePitch.coerceIn(0.7, 1.5),
            voiceSpeed = voiceSpeed.coerceIn(0.7, 1.5),
            updatedAtMillis = System.currentTimeMillis()
        )
        db.profileDao().upsertProfile(updated)
    }

    suspend fun updateEmotionAndSteps(
        emotion: MayaEmotion,
        totalStepsToday: Long
    ): Result<Unit> = runCatching {
        val existing = db.profileDao().getProfileOnce() ?: UserProfile()
        db.profileDao().upsertProfile(
            existing.copy(
                currentEmotion = emotion.name,
                totalStepsToday = totalStepsToday.coerceIn(0L, 1_000_000L),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    private fun dateKeyFor(millis: Long): String {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        return fmt.format(java.util.Date(millis))
    }

    fun observeCustomMoods(): Flow<List<CustomMood>> = db.customMoodDao().observeCustomMoods()

    suspend fun addCustomMood(
        name: String,
        stylePrompt: String,
        baseEmotion: MayaEmotion,
        voicePitch: Double,
        voiceSpeed: Double
    ): Result<Long> = runCatching {
        db.customMoodDao().insertMood(
            CustomMood(
                name = name.trim().take(50),
                stylePrompt = stylePrompt.trim().take(400),
                baseEmotion = baseEmotion.name,
                voicePitch = voicePitch.coerceIn(0.75, 1.4),
                voiceSpeed = voiceSpeed.coerceIn(0.75, 1.3),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateCustomMood(
        mood: CustomMood,
        newName: String,
        newPrompt: String,
        baseEmotion: MayaEmotion,
        voicePitch: Double,
        voiceSpeed: Double
    ): Result<Unit> = runCatching {
        db.customMoodDao().updateMood(
            mood.copy(
                name = newName.trim().ifBlank { mood.name }.take(50),
                stylePrompt = newPrompt.trim().take(400),
                baseEmotion = baseEmotion.name,
                voicePitch = voicePitch.coerceIn(0.75, 1.4),
                voiceSpeed = voiceSpeed.coerceIn(0.75, 1.3)
            )
        )
    }

    suspend fun deleteCustomMood(id: Long): Result<Unit> = runCatching {
        db.customMoodDao().deleteMoodById(id)
        val existing = db.profileDao().getProfileOnce()
        if (existing != null && existing.activeCustomMoodId == id) {
            db.profileDao().upsertProfile(existing.copy(activeCustomMoodId = 0L))
        }
    }

    fun observeMemories(): Flow<List<MemoryEntry>> = db.memoryDao().observeMemories()

    suspend fun addMemory(
        fact: String,
        category: MemoryCategory,
        pinned: Boolean = false,
        importance: Long = 3L
    ): Result<Unit> = runCatching {
        val cleanFact = fact.trim().take(500)
        if (cleanFact.isNotEmpty()) {
            val now = System.currentTimeMillis()
            db.memoryDao().insertMemory(
                MemoryEntry(
                    fact = cleanFact,
                    category = category.name,
                    pinned = pinned,
                    importance = importance.coerceIn(1L, 5L),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun toggleMemoryPinned(memoryId: Long, pinned: Boolean): Result<Unit> = runCatching {
        db.memoryDao().setPinned(memoryId, pinned, System.currentTimeMillis())
    }

    suspend fun deleteMemory(memoryId: Long): Result<Unit> = runCatching {
        db.memoryDao().deleteMemoryById(memoryId)
    }

    fun observeActivities(): Flow<List<ActivityLogEntry>> = db.activityDao().observeActivities()

    suspend fun logActivity(
        activityType: ActivityType,
        title: String,
        detail: String,
        motionState: MotionState,
        emotion: MayaEmotion,
        stepDelta: Long = 0L
    ): Result<Unit> = runCatching {
        db.activityDao().insertActivity(
            ActivityLogEntry(
                activityType = activityType.name,
                title = title.trim().ifBlank { activityType.label }.take(120),
                detail = detail.trim().take(400),
                motionState = motionState.name,
                emotionTag = emotion.name,
                stepDelta = stepDelta.coerceIn(0L, 500_000L),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun observeMessages(): Flow<List<ChatMessage>> = db.messageDao().observeRecentMessages()

    suspend fun addMessage(
        sender: String,
        text: String,
        emotion: MayaEmotion,
        actionTaken: String? = null,
        motionContext: String? = null
    ): Result<Unit> = runCatching {
        val cleanText = text.trim().take(4000)
        if (cleanText.isNotEmpty()) {
            db.messageDao().insertMessage(
                ChatMessage(
                    sender = if (sender == "MAYA") "MAYA" else "USER",
                    text = cleanText,
                    emotion = emotion.name,
                    actionTaken = actionTaken?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                    motionContext = motionContext?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun observeSandboxItems(): Flow<List<SandboxWorkItem>> = db.sandboxDao().observeSandboxItems()

    suspend fun addSandboxWork(
        title: String,
        workType: SandboxWorkType,
        content: String
    ): Result<Long> = runCatching {
        val now = System.currentTimeMillis()
        db.sandboxDao().insertSandboxItem(
            SandboxWorkItem(
                title = title.trim().ifBlank { "মায়ার কাজ" }.take(120),
                workType = workType.name,
                content = content.trim(),
                completedIndicesCsv = "",
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun toggleSandboxChecklistLine(item: SandboxWorkItem, lineIndex: Int): Result<Unit> = runCatching {
        val current = item.completedIndicesCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toMutableSet()
        if (lineIndex in current) {
            current.remove(lineIndex)
        } else {
            current.add(lineIndex)
        }
        val csv = current.sorted().joinToString(",")
        db.sandboxDao().updateCompletedIndices(item.id, csv, System.currentTimeMillis())
    }

    suspend fun deleteSandboxItem(id: Long): Result<Unit> = runCatching {
        db.sandboxDao().deleteSandboxItemById(id)
    }

    fun observeDiaries(): Flow<List<DailyDiaryEntry>> = db.diaryDao().observeDiaries()

    suspend fun upsertTodayDiary(
        moodLabel: String,
        emotion: MayaEmotion,
        stepsCount: Long,
        summaryText: String
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        db.diaryDao().upsertDiary(
            DailyDiaryEntry(
                dateKey = dateKeyFor(now),
                moodLabel = moodLabel.trim().ifBlank { "স্বাভাবিক" },
                emotionTag = emotion.name,
                stepsCount = stepsCount,
                summaryText = summaryText.trim().take(1200),
                updatedAtMillis = now
            )
        )
    }

    fun observeSpecialDays(): Flow<List<SpecialDayEntry>> = db.specialDayDao().observeSpecialDays()

    suspend fun addSpecialDay(title: String, monthDay: String, wishNote: String): Result<Long> = runCatching {
        db.specialDayDao().insertSpecialDay(
            SpecialDayEntry(
                title = title.trim().take(60),
                monthDay = monthDay.trim().take(10),
                wishNote = wishNote.trim().take(240),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSpecialDay(id: Long): Result<Unit> = runCatching {
        db.specialDayDao().deleteSpecialDay(id)
    }

    suspend fun getTodaysSpecialDays(): List<SpecialDayEntry> {
        val todayMd = java.text.SimpleDateFormat("MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        return db.specialDayDao().getSpecialDaysOnce().filter { it.monthDay == todayMd }
    }
}
