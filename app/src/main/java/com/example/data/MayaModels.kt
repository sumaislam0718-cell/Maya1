package com.example.data

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricAqua
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RainBlue
import com.example.ui.theme.SoftRose
import com.example.ui.theme.WarmAmber

enum class MayaEmotion(
    val displayLabel: String,
    val bengaliLabel: String,
    val primaryColor: Color,
    val secondaryColor: Color
) {
    HAPPY("Happy", "খুশি", LuminousCyan, ElectricAqua),
    LAUGHING("Laughing", "হাসছে", WarmAmber, SoftRose),
    CRYING("Crying", "কাঁদছে", RainBlue, MysticViolet),
    CARING("Caring", "যত্নশীল", SoftRose, EmeraldPulse),
    EXCITED("Excited", "উচ্ছ্বসিত", ElectricAqua, WarmAmber),
    THINKING("Thinking", "ভাবছে", MysticViolet, LuminousCyan),
    SURPRISED("Surprised", "অবাক", CoralAlert, WarmAmber),
    SLEEPY("Sleepy", "ঘুমন্ত", Color(0xFF818CF8), Color(0xFF475569)),
    PROUD("Proud", "গর্বিত", EmeraldPulse, LuminousCyan),
    FLYING_KISS("Flying Kiss", "ফ্লাইং কিস", SoftRose, WarmAmber);

    companion object {
        fun fromRaw(raw: String?): MayaEmotion =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HAPPY
    }
}

enum class PreferredLanguage(val label: String) {
    BENGALI("বাংলা (Default)"),
    AUTO("Auto (বাংলা + EN)"),
    ENGLISH("English");

    companion object {
        fun fromRaw(raw: String?): PreferredLanguage =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BENGALI
    }
}

enum class MotionState(val label: String, val bengaliHint: String) {
    STILL("Resting", "স্থির আছো"),
    WALKING("Walking", "হাঁটছো"),
    ACTIVE("Moving Fast", "দ্রুত নড়াচড়া"),
    SHAKING("Shaking Phone", "ফোন নড়ছে"),
    UNKNOWN("Observing", "পর্যবেক্ষণ");

    companion object {
        fun fromRaw(raw: String?): MotionState =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

enum class MemoryCategory(val label: String) {
    PREFERENCE("Preference"),
    ACTIVITY("Activity"),
    HABIT("Habit"),
    EMOTION("Emotion"),
    PERSONAL("Personal");

    companion object {
        fun fromRaw(raw: String?): MemoryCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PERSONAL
    }
}

enum class ActivityType(val label: String) {
    MOVEMENT("Movement"),
    PHONE_ACTION("Phone Control"),
    EMOTION("Mood Shift"),
    VISION("Live Vision"),
    SANDBOX("Sandbox Work");

    companion object {
        fun fromRaw(raw: String?): ActivityType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MOVEMENT
    }
}

enum class SandboxWorkType(val label: String) {
    DOCUMENT("লেখা / নোট"),
    CHECKLIST("কাজের তালিকা"),
    INTERACTIVE_WIDGET("লাইভ টুল / অ্যাপ"),
    CODE("কোড");

    companion object {
        fun fromRaw(raw: String?): SandboxWorkType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DOCUMENT
    }
}

enum class PhoneActionType {
    NONE,
    FLASHLIGHT_ON,
    FLASHLIGHT_OFF,
    OPEN_WIFI_SETTINGS,
    OPEN_BLUETOOTH_SETTINGS,
    OPEN_DISPLAY_SETTINGS,
    SET_ALARM,
    OPEN_DIAL,
    SEND_SMS,
    WEB_SEARCH,
    OPEN_CAMERA_CHECK,
    VOLUME_UP,
    VOLUME_DOWN,
    VOLUME_MUTE,
    PLAY_MUSIC,
    OPEN_APP,
    SAVE_MEMORY,
    SANDBOX_WORK,
    SHARE_WHATSAPP_OR_TEXT;

    companion object {
        fun fromRaw(raw: String?): PhoneActionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class CustomApiProvider(val label: String) {
    BUILTIN_GEMINI("বিল্ট-ইন Gemini AI (Default)"),
    OPENAI_COMPATIBLE("OpenAI / Groq / OpenRouter / Any /v1"),
    CUSTOM_GEMINI_KEY("কাস্টম Gemini API Key"),
    CUSTOM_WEBHOOK("কাস্টম REST / Webhook API");

    companion object {
        fun fromRaw(raw: String?): CustomApiProvider =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BUILTIN_GEMINI
    }
}

enum class VoiceSourceMode(val label: String) {
    MAYA_FEMININE("মায়ার মেয়ে কণ্ঠ (Smooth Female)"),
    UPLOADED_VOICE("আপলোড করা কণ্ঠ (Custom Voice)"),
    CUSTOM_TTS_API("কাস্টম Voice / ElevenLabs API");

    companion object {
        fun fromRaw(raw: String?): VoiceSourceMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MAYA_FEMININE
    }
}

data class CustomApiConfig(
    val provider: CustomApiProvider = CustomApiProvider.BUILTIN_GEMINI,
    val baseUrl: String = "",
    val apiKey: String = "",
    val modelName: String = "",
    val customTtsEndpoint: String = "",
    val customTtsApiKey: String = "",
    val customTtsVoiceId: String = ""
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "বন্ধু",
    val companionName: String = "মায়া",
    val preferredLanguage: String = PreferredLanguage.BENGALI.name,
    val voicePitch: Double = 1.32,
    val voiceSpeed: Double = 0.94,
    val voiceSourceMode: String = VoiceSourceMode.MAYA_FEMININE.name,
    val customVoiceName: String = "",
    val customVoiceFilePath: String = "",
    val customVoicePitchFactor: Double = 1.32,
    val customVoiceSpeedFactor: Double = 0.96,
    val autoMoodDetectEnabled: Boolean = true,
    val activeCustomMoodId: Long = 0L,
    val currentEmotion: String = MayaEmotion.HAPPY.name,
    val totalStepsToday: Long = 0L,
    val firstMetMillis: Long = System.currentTimeMillis(),
    val lastTalkedDateKey: String = "",
    val activeDaysCount: Int = 1,
    val currentStreakDays: Int = 1,
    val totalMessagesSent: Long = 0L,
    val enrolledFaceSignature: String = "",
    val enrolledFaceDescription: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_moods")
data class CustomMood(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String = "",
    val stylePrompt: String = "",
    val baseEmotion: String = MayaEmotion.HAPPY.name,
    val voicePitch: Double = 1.32,
    val voiceSpeed: Double = 0.94,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "memories")
data class MemoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fact: String = "",
    val category: String = MemoryCategory.PERSONAL.name,
    val pinned: Boolean = false,
    val importance: Long = 3L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "activities")
data class ActivityLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activityType: String = ActivityType.MOVEMENT.name,
    val title: String = "",
    val detail: String = "",
    val motionState: String = MotionState.STILL.name,
    val emotionTag: String = MayaEmotion.HAPPY.name,
    val stepDelta: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sender: String = "USER",
    val text: String = "",
    val emotion: String = MayaEmotion.HAPPY.name,
    val actionTaken: String? = null,
    val motionContext: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "sandbox_work")
data class SandboxWorkItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val workType: String = SandboxWorkType.DOCUMENT.name,
    val content: String = "",
    val completedIndicesCsv: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class MayaAiReply(
    val replyText: String,
    val emotion: MayaEmotion,
    val emotionIntensity: Float,
    val detectedUserMood: String,
    val actionType: PhoneActionType,
    val actionParam: String,
    val memoryFact: String,
    val memoryCategory: MemoryCategory,
    val sandboxType: SandboxWorkType?,
    val sandboxTitle: String,
    val sandboxContent: String
)

enum class MayaSceneTheme(val label: String) {
    COSMIC_NIGHT("রাতের কসমিক আকাশ"),
    RAINY_WINDOW("বৃষ্টিভেজা সন্ধ্যা"),
    STARRY_FIREFLIES("জোনাকি ও তারা"),
    COZY_CAFE("উষ্ণ কফিশপ"),
    CUSTOM_PHOTO("গ্যালারির ছবি")
}

enum class MayaHairStyle(val label: String) {
    FLOWING_LONG("লম্বা উড়ন্ত চুল"),
    HIGH_PONYTAIL("মিষ্টি পনিটেইল"),
    CUTE_BUN("চুলের খোঁপা")
}

enum class MayaDressPalette(val label: String, val primary: Color, val secondary: Color) {
    PLUM_ROSE("প্লাম ও রোজ", Color(0xFF9D4EDD), Color(0xFFFF758F)),
    SKY_AQUA("নীল ও একোয়া", Color(0xFF38BDF8), Color(0xFF818CF8)),
    EMERALD_SILK("সবুজ সিল্ক", Color(0xFF10B981), Color(0xFF34D399)),
    CRIMSON_VELVET("লাল ভেলভেট", Color(0xFFE11D48), Color(0xFFFB7185)),
    GOLDEN_PEACH("সোনালি পিচ", Color(0xFFF59E0B), Color(0xFFF472B6))
}

enum class MayaAccessory(val label: String) {
    PEARL_PENDANT("মুক্তার লকেট"),
    FLOWER_CLIP("ফুলের ক্লিপ"),
    SPARKLE_CHOKER("ডায়মন্ড চোকার")
}

data class MayaLookConfig(
    val sceneTheme: MayaSceneTheme = MayaSceneTheme.COSMIC_NIGHT,
    val customBackgroundUri: String = "",
    val hairStyle: MayaHairStyle = MayaHairStyle.FLOWING_LONG,
    val dressPalette: MayaDressPalette = MayaDressPalette.PLUM_ROSE,
    val accessory: MayaAccessory = MayaAccessory.PEARL_PENDANT
)

enum class AmbientSoundType(val label: String) {
    NONE("শব্দ বন্ধ"),
    RAIN("মৃদু বৃষ্টি"),
    NIGHT_CRICKETS("রাতের প্রকৃতি"),
    LOFI_CHORD("শান্ত লফাই সুর"),
    BREATHING("গভীর শ্বাস-প্রশ্বাস")
}

enum class WellnessSessionType {
    NONE,
    FOCUS_POMODORO,
    SLEEP_MEDITATION
}

data class PrivacyLockState(
    val hasPassword: Boolean = false,
    val isLockedNow: Boolean = false
)

@Entity(tableName = "daily_diaries")
data class DailyDiaryEntry(
    @PrimaryKey val dateKey: String,
    val moodLabel: String = "স্বাভাবিক",
    val emotionTag: String = MayaEmotion.HAPPY.name,
    val stepsCount: Long = 0L,
    val summaryText: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "special_days")
data class SpecialDayEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val monthDay: String = "", // MM-dd
    val wishNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

