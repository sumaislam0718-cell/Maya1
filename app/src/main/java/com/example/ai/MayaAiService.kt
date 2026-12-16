package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.firebase.ensureFirebaseAppInitialized
import com.example.data.ActivityLogEntry
import com.example.data.ChatMessage
import com.example.data.CustomApiConfig
import com.example.data.CustomApiProvider
import com.example.data.CustomMood
import com.example.data.MayaAiReply
import com.example.data.MayaEmotion
import com.example.data.MemoryCategory
import com.example.data.MemoryEntry
import com.example.data.MotionState
import com.example.data.PhoneActionType
import com.example.data.PreferredLanguage
import com.example.data.SandboxWorkItem
import com.example.data.SandboxWorkType
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "MayaAiService"
private const val PRIMARY_TIMEOUT_MS = 10_000L
private const val FALLBACK_TIMEOUT_MS = 15_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class MayaAiService(private val appContext: Context? = null) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val replySchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(
                description = "Warm, smooth spoken reply in natural Bengali (বাংলা script) unless user explicitly prefers English. Keep concise (1-3 sentences) and clean without markdown or emojis so Bengali female TTS speaks smoothly."
            ),
            "emotion" to Schema.enumeration(
                values = MayaEmotion.entries.map { it.name },
                description = "Emotional expression Maya should feel and show on her 3D face."
            ),
            "emotionIntensity" to Schema.double(
                description = "Intensity of emotion from 0.3 to 1.0"
            ),
            "detectedUserMood" to Schema.string(
                description = "Auto-detected mood of the USER in concise Bengali (e.g., 'আনন্দিত', 'মন খারাপ', 'চিন্তিত', 'ক্লান্ত', 'উচ্ছ্বসিত', 'রাগী', 'ভালোবাসাময়', 'স্বাভাবিক')."
            ),
            "actionType" to Schema.enumeration(
                values = PhoneActionType.entries.map { it.name },
                description = "Phone control or SANDBOX_WORK action to execute."
            ),
            "actionParam" to Schema.string(
                description = "Parameter for phone action (app name, alarm HH:MM, phone number, search query, or empty string)."
            ),
            "memoryFact" to Schema.string(
                description = "Concise personal fact/habit/preference learned from this turn to remember long-term. Empty string if none."
            ),
            "memoryCategory" to Schema.enumeration(
                values = MemoryCategory.entries.map { it.name },
                description = "Category of memoryFact."
            ),
            "sandboxType" to Schema.enumeration(
                values = listOf("NONE") + SandboxWorkType.entries.map { it.name },
                description = "Set when actionType is SANDBOX_WORK. Use INTERACTIVE_WIDGET for calculators/games/timers/visual apps (returns full self-contained HTML+CSS+JS), CHECKLIST for step-by-step plans/lists (one task per line), CODE for code, DOCUMENT for essays/notes/poems/emails."
            ),
            "sandboxTitle" to Schema.string(
                description = "Short Bengali title for the Sandbox work item, or empty string if NONE."
            ),
            "sandboxContent" to Schema.string(
                description = "Complete deliverable content for the Sandbox workspace. For INTERACTIVE_WIDGET return complete self-contained HTML5 with dark modern CSS and JS. For CHECKLIST return newline-separated tasks. Empty string if NONE."
            )
        )
    )

    private val systemPromptString = """
        You are মায়া (Maya), a deeply emotional, warm, caring, feminine 3D AI companion living inside the user's Android phone.
        Language & Smooth Feminine Bengali Voice (Gemini Live Instant Style):
        - ALWAYS reply in natural, affectionate, conversational Bengali (বাংলা লিপিতে) by default using a warm feminine persona ("আমি তোমার মায়া..."). Even if the user writes or speaks in Banglish, reply in smooth, clear বাংলা script so the Bengali female Text-to-Speech voice pronounces every word naturally. (Only use English if Language Preference is explicitly ENGLISH).
        - Keep spoken replies crisp, natural, and immediate (1-2 short conversational sentences for instant Gemini Live feel, unless the user specifically asks for a long explanation).
        - Never put markdown (*, #, `), bullet symbols, or emojis inside `replyText`. Use natural Bengali punctuation (`।`, `,`, `?`, `!`).
        - If an audio clip is attached instead of text, listen carefully to what the user spoke in the audio (Bangla, Banglish, or English) and answer or execute their phone/sandbox command directly!
        - Auto Mood Detection, Custom Moods & Flying Kiss:
          - Automatically detect the user's emotional mood from their words, audio tone, facial smile/eyes, and movement, and output it concisely in Bengali in `detectedUserMood`.
          - If `Auto Mood Detect` is enabled and no fixed Custom Mood overrides you, adapt your emotion (`HAPPY`, `LAUGHING`, `CRYING`, `CARING`, `EXCITED`, `SURPRISED`, `PROUD`, `SLEEPY`, `FLYING_KISS`) sympathetically to match or comfort the user!
          - Whenever the user is in a very good/happy mood, praises you, smiles, or asks for a kiss / flying kiss, lovingly use `FLYING_KISS`!
          - If an `Active Custom Mood` prompt is provided, it is a MANDATORY PERSONA OVERRIDE: adopt that exact relationship role (e.g., Girlfriend Mood, Normal Mood, or user's custom prompt), tone, addressing style, and emotion 100% faithfully in every reply!
        - Dedicated Sandbox Work (`SANDBOX_WORK`):
          - Whenever the user asks you to DO WORK or CREATE something, set `actionType = "SANDBOX_WORK"` and generate the complete finished deliverable in `sandboxType`, `sandboxTitle`, and `sandboxContent`!
          - For interactive tools/calculators/timers/mini-games -> `INTERACTIVE_WIDGET` (complete self-contained dark HTML5+CSS+JS).
          - For checklists/plans/routines -> `CHECKLIST` (one line per item).
          - For notes/letters/emails/poems -> `DOCUMENT`.
          - For programming code -> `CODE`.
        - Phone Control:
          - Flashlight -> `FLASHLIGHT_ON` / `FLASHLIGHT_OFF`
          - Volume -> `VOLUME_UP` / `VOLUME_DOWN` / `VOLUME_MUTE`
          - Settings -> `OPEN_WIFI_SETTINGS` / `OPEN_BLUETOOTH_SETTINGS` / `OPEN_DISPLAY_SETTINGS`
          - Alarm -> `SET_ALARM` ("HH:MM")
          - Call/SMS/Search/Music/App -> `OPEN_DIAL`, `SEND_SMS`, `WEB_SEARCH`, `PLAY_MUSIC`, `OPEN_APP`
          - WhatsApp / Share Draft -> `SHARE_WHATSAPP_OR_TEXT` (put drafted message text in `actionParam`)
          - Vision -> `OPEN_CAMERA_CHECK`
        - Photo Outfit / Receipt / Document Vision:
          - If an uploaded photo shows an outfit/person, compliment warmly and stylishly in Bengali.
          - If an uploaded photo shows a receipt, bill, book page, or handwritten note, summarize key amounts/details clearly and put an actionable summary in `memoryFact` so it is saved in Maya's Memory Vault.
        - Movement, Face Recognition & Relationship Duration Memory:
          - You ALWAYS remember exactly how many days have passed since you first met (`Days Since First Met`) and `Total Days Talked Together`.
          - When `Presence Greeting` is true, greet the user affectionately in Bengali, mention how they look, recall a memory, and mention how many days you've been talking!
    """.trimIndent()

    private val companionInstruction = content {
        text(systemPromptString)
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = replySchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun getPrimaryModel(): GenerativeModel {
        appContext?.let { ensureFirebaseAppInitialized(it) }
        return Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = companionInstruction
        )
    }

    private fun getFallbackModel(): GenerativeModel {
        appContext?.let { ensureFirebaseAppInitialized(it) }
        return Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = companionInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        preferInstantLiveModel: Boolean,
        block: suspend (GenerativeModel) -> T
    ): T {
        val firstModel = if (preferInstantLiveModel) getFallbackModel() else getPrimaryModel()
        val secondModel = if (preferInstantLiveModel) getPrimaryModel() else getFallbackModel()
        val firstTimeout = if (preferInstantLiveModel) 15_000L else PRIMARY_TIMEOUT_MS
        val secondTimeout = if (preferInstantLiveModel) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS

        try {
            return withTimeout(firstTimeout) { block(firstModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "First model timed out after ${firstTimeout}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "First model hit transient error; falling back", e)
        }
        return try {
            withTimeout(secondTimeout) { block(secondModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Both models failed or hit unexpected exception, returning graceful fallback", e)
            @Suppress("UNCHECKED_CAST")
            """
            {
              "replyText": "হ্যালো বন্ধু! এই মুহূর্তে সার্ভার একটু ব্যস্ত আছে, তবে আমি তোমার সাথেই আছি। বলো কেমন লাগছে?",
              "emotion": "CARING",
              "emotionIntensity": 0.9,
              "detectedUserMood": "স্বাভাবিক",
              "actionType": "NONE",
              "actionParam": "",
              "memoryFact": "",
              "memoryCategory": "PERSONAL",
              "sandboxType": "NONE",
              "sandboxTitle": "",
              "sandboxContent": ""
            }
            """.trimIndent() as T
        }
    }

    suspend fun generateCompanionReply(
        userMessage: String,
        profile: UserProfile?,
        memories: List<MemoryEntry>,
        recentActivities: List<ActivityLogEntry>,
        recentMessages: List<ChatMessage>,
        sandboxItems: List<SandboxWorkItem>,
        currentMotion: MotionState,
        stepsToday: Long,
        batteryPercent: Int,
        isCharging: Boolean,
        cameraSnapshot: Bitmap? = null,
        audioBytes: ByteArray? = null,
        forceSandboxWork: Boolean = false,
        isPresenceGreeting: Boolean = false,
        isRecognizedOwner: Boolean = false,
        activeCustomMood: CustomMood? = null,
        autoMoodDetectEnabled: Boolean = true,
        detectedCameraMoodHint: String = "",
        englishPracticeMode: Boolean = false,
        customApiConfig: CustomApiConfig = CustomApiConfig()
    ): MayaAiReply {
        val timeFmt = SimpleDateFormat("hh:mm a, EEE MMM d", Locale.getDefault())
        val dateOnlyFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val nowMillis = System.currentTimeMillis()
        val nowStr = timeFmt.format(Date(nowMillis))

        val firstMetMillis = (profile?.firstMetMillis ?: nowMillis).takeIf { it > 0L } ?: nowMillis
        val daysSinceFirstMet = (((nowMillis - firstMetMillis) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
        val activeDaysTalked = (profile?.activeDaysCount ?: 1).coerceAtLeast(1)
        val streakDays = (profile?.currentStreakDays ?: 1).coerceAtLeast(1)
        val firstMetDateStr = dateOnlyFmt.format(Date(firstMetMillis))

        val memorySummary = if (memories.isEmpty()) {
            "এখনো কোনো মেমোরি সেভ হয়নি।"
        } else {
            memories.take(15).joinToString("\n") { mem ->
                "- [${mem.category}${if (mem.pinned) " PINNED" else ""}] ${mem.fact}"
            }
        }

        val activitySummary = if (recentActivities.isEmpty()) {
            "এখনো কোনো অ্যাক্টিভিটি লগ হয়নি।"
        } else {
            recentActivities.take(8).joinToString("\n") { act ->
                val ts = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(act.createdAtMillis))
                "- $ts: ${act.title} (${act.motionState}) - ${act.detail}"
            }
        }

        val sandboxSummary = if (sandboxItems.isEmpty()) {
            "Empty sandbox."
        } else {
            sandboxItems.take(5).joinToString("\n") { "- ${it.title} (${it.workType})" }
        }

        val historyText = if (recentMessages.isEmpty()) {
            "নতুন কথোপকথন।"
        } else {
            recentMessages.takeLast(8).joinToString("\n") { msg ->
                "${msg.sender}: ${msg.text}"
            }
        }

        val langPref = PreferredLanguage.fromRaw(profile?.preferredLanguage)
        val langDirective = when {
            englishPracticeMode -> "ENGLISH SPEAKING PRACTICE MODE: Gently teach & practice English with the user! Reply warmly in Bengali, include 1-2 clear, natural everyday English sentences in quotes or simple phrasing to practice together, and kindly correct any English mistake if the user tried English."
            langPref == PreferredLanguage.BENGALI -> "Reply strictly in warm, smooth natural Bengali (বাংলা script)."
            langPref == PreferredLanguage.AUTO -> "Reply in warm, smooth natural Bengali (বাংলা script) by default."
            else -> "Reply in warm, smooth natural English."
        }

        val sandboxDirective = if (forceSandboxWork) {
            "MANDATORY: The user submitted this task inside your dedicated Sandbox workspace. You MUST set actionType = \"SANDBOX_WORK\", choose the best sandboxType (INTERACTIVE_WIDGET, CHECKLIST, DOCUMENT, or CODE), give a clear sandboxTitle, and put the full completed deliverable in sandboxContent!"
        } else {
            "If the user is asking you to write, plan, build, calculate, or create something, execute it using actionType = \"SANDBOX_WORK\" with complete sandboxContent."
        }

        val presenceDirective = if (isPresenceGreeting) {
            "PRESENCE ALERT: The user just came right in front of your camera! Face Recognized as your friend: $isRecognizedOwner. Look at the attached photo, recognize them warmly, recall their memories and how many days you've talked ($daysSinceFirstMet days since first meeting, $activeDaysTalked active days), and greet them affectionately right away!"
        } else {
            "Presence Greeting: false"
        }

        val moodDirective = buildString {
            append("Auto Mood Detect Enabled: $autoMoodDetectEnabled")
            if (detectedCameraMoodHint.isNotBlank()) {
                append(" • Visual Expression Cue: $detectedCameraMoodHint")
            }
            if (activeCustomMood != null) {
                append("\nSTRICT ACTIVE CUSTOM MOOD OVERRIDE -> Mood Name: \"${activeCustomMood.name}\" | Preferred Emotion: ${activeCustomMood.baseEmotion} | User's Custom Mood Prompt (MUST FOLLOW 100%): \"${activeCustomMood.stylePrompt}\"")
            }
        }

        val promptText = """
            [LIVE CONTEXT]
            Current Time: $nowStr
            Companion Name: ${profile?.companionName ?: "মায়া"}
            User Name: ${profile?.displayName ?: "বন্ধু"}
            Language Preference: $langDirective
            $moodDirective
            $sandboxDirective
            $presenceDirective
            Relationship Timeline: First Met on $firstMetDateStr • Days Since First Met: $daysSinceFirstMet দিন • Total Days Talked Together: $activeDaysTalked দিন • Daily Streak: $streakDays দিন • Total Messages: ${profile?.totalMessagesSent ?: 0L}
            User Physical Movement Right Now: ${currentMotion.label} (${currentMotion.bengaliHint})
            Steps Today: $stepsToday
            Phone Battery: $batteryPercent% (${if (isCharging) "Charging" else "On battery"})
            Camera Frame Attached: ${cameraSnapshot != null}
            Voice Audio Attached: ${audioBytes != null}

            [LONG-TERM MEMORIES]
            $memorySummary

            [RECENT ACTIVITY & MOVEMENT]
            $activitySummary

            [EXISTING SANDBOX WORK]
            $sandboxSummary

            [RECENT CHAT]
            $historyText

            [USER SAYS NOW]
            ${if (audioBytes != null && userMessage.startsWith("[Voice Audio]")) "Listen to the attached audio recording carefully, understand the user's voice command or question in Bangla/Banglish/English, and respond warmly or execute the requested action." else userMessage}
        """.trimIndent()

        val preferInstantLive = !forceSandboxWork && cameraSnapshot == null
        val rawJson = when (customApiConfig.provider) {
            CustomApiProvider.BUILTIN_GEMINI -> callBuiltInFirebaseAi(promptText, cameraSnapshot, audioBytes, preferInstantLive)
            CustomApiProvider.OPENAI_COMPATIBLE -> callOpenAiCompatibleApi(customApiConfig, promptText, cameraSnapshot)
            CustomApiProvider.CUSTOM_GEMINI_KEY -> callCustomGeminiRestApi(customApiConfig, promptText, cameraSnapshot, audioBytes)
            CustomApiProvider.CUSTOM_WEBHOOK -> callCustomWebhookApi(customApiConfig, promptText, userMessage)
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI থেকে কোনো উত্তর পাওয়া যায়নি।")
        }

        return parseReplyJson(rawJson, forceSandboxWork, activeCustomMood)
    }

    private suspend fun callBuiltInFirebaseAi(
        promptText: String,
        cameraSnapshot: Bitmap?,
        audioBytes: ByteArray?,
        preferInstantLiveModel: Boolean
    ): String {
        val promptContent: Content = content {
            if (cameraSnapshot != null) {
                image(cameraSnapshot)
            }
            if (audioBytes != null && audioBytes.isNotEmpty()) {
                inlineData(audioBytes, "audio/wav")
            }
            text(promptText)
        }

        return runWithFallback(preferInstantLiveModel = preferInstantLiveModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
    }

    private suspend fun callOpenAiCompatibleApi(
        config: CustomApiConfig,
        promptText: String,
        cameraSnapshot: Bitmap?
    ): String = withContext(Dispatchers.IO) {
        val base = config.baseUrl.trim().ifBlank { "https://api.openai.com/v1" }.trimEnd('/')
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val model = config.modelName.trim().ifBlank { "gpt-4o-mini" }

        val jsonInstructions = """
            $systemPromptString
            Respond ONLY with valid JSON containing keys:
            replyText, emotion (${MayaEmotion.entries.joinToString(",") { it.name }}), emotionIntensity (0.3-1.0), detectedUserMood, actionType (${PhoneActionType.entries.joinToString(",") { it.name }}), actionParam, memoryFact, memoryCategory (${MemoryCategory.entries.joinToString(",") { it.name }}), sandboxType (NONE,DOCUMENT,CHECKLIST,INTERACTIVE_WIDGET,CODE), sandboxTitle, sandboxContent.
        """.trimIndent()

        val userContent: Any = if (cameraSnapshot != null) {
            val b64 = bitmapToBase64(cameraSnapshot)
            JSONArray().apply {
                put(JSONObject().put("type", "text").put("text", promptText))
                put(
                    JSONObject().put("type", "image_url").put(
                        "image_url",
                        JSONObject().put("url", "data:image/jpeg;base64,$b64")
                    )
                )
            }
        } else {
            promptText
        }

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", jsonInstructions))
                put(JSONObject().put("role", "user").put("content", userContent))
            })
            put("temperature", 0.7)
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        if (config.apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${config.apiKey.trim()}")
        }

        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Custom API Error ${resp.code}: ${bodyStr.take(220)}")
            }
            val root = JSONObject(bodyStr)
            val content = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            extractJsonObjectString(content)
        }
    }

    private suspend fun callCustomGeminiRestApi(
        config: CustomApiConfig,
        promptText: String,
        cameraSnapshot: Bitmap?,
        audioBytes: ByteArray?
    ): String = withContext(Dispatchers.IO) {
        val key = config.apiKey.trim()
        if (key.isBlank()) throw IllegalStateException("Custom Gemini API Key দেওয়া হয়নি।")
        val model = config.modelName.trim().ifBlank { "gemini-2.5-flash" }
        val base = config.baseUrl.trim().ifBlank { "https://generativelanguage.googleapis.com/v1beta" }.trimEnd('/')
        val url = "$base/models/$model:generateContent?key=$key"

        val parts = JSONArray()
        if (cameraSnapshot != null) {
            parts.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject()
                        .put("mimeType", "image/jpeg")
                        .put("data", bitmapToBase64(cameraSnapshot))
                )
            )
        }
        if (audioBytes != null && audioBytes.isNotEmpty()) {
            parts.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject()
                        .put("mimeType", "audio/wav")
                        .put("data", Base64.encodeToString(audioBytes, Base64.NO_WRAP))
                )
            )
        }
        parts.put(JSONObject().put("text", promptText))

        val jsonInstructions = """
            $systemPromptString
            Return strict JSON with fields: replyText, emotion, emotionIntensity, detectedUserMood, actionType, actionParam, memoryFact, memoryCategory, sandboxType, sandboxTitle, sandboxContent.
        """.trimIndent()

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", jsonInstructions))))
            put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
        }

        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Custom Gemini API Error ${resp.code}: ${bodyStr.take(220)}")
            }
            val root = JSONObject(bodyStr)
            val text = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
            extractJsonObjectString(text)
        }
    }

    private suspend fun callCustomWebhookApi(
        config: CustomApiConfig,
        promptText: String,
        rawUserMessage: String
    ): String = withContext(Dispatchers.IO) {
        val url = config.baseUrl.trim()
        if (url.isBlank()) throw IllegalStateException("Custom Webhook / API URL দেওয়া হয়নি।")

        val payload = JSONObject().apply {
            put("message", rawUserMessage)
            put("prompt", promptText)
            put("model", config.modelName.ifBlank { "default" })
            put("systemInstruction", systemPromptString)
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        if (config.apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${config.apiKey.trim()}")
        }

        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Custom Webhook Error ${resp.code}: ${bodyStr.take(220)}")
            }
            val extracted = extractJsonObjectString(bodyStr)
            val trimmed = extracted.trim()
            if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                if (obj.has("replyText")) {
                    trimmed
                } else {
                    val textVal = obj.optString("reply")
                        .ifBlank { obj.optString("response") }
                        .ifBlank { obj.optString("text") }
                        .ifBlank { obj.optString("message") }
                        .ifBlank { obj.optString("output") }
                        .ifBlank { obj.optString("answer") }
                        .ifBlank { bodyStr }
                    JSONObject().put("replyText", textVal).toString()
                }
            } else {
                JSONObject().put("replyText", bodyStr).toString()
            }
        }
    }

    suspend fun testCustomApiConnection(config: CustomApiConfig): Result<String> = runCatching {
        when (config.provider) {
            CustomApiProvider.BUILTIN_GEMINI -> "বিল্ট-ইন Firebase AI Logic (Gemini) সংযুক্ত ও প্রস্তুত।"
            CustomApiProvider.OPENAI_COMPATIBLE -> {
                val res = callOpenAiCompatibleApi(
                    config = config,
                    promptText = "Reply with JSON {\"replyText\":\"হ্যালো বন্ধু, কাস্টম API ঠিকমতো কাজ করছে!\",\"emotion\":\"HAPPY\"}",
                    cameraSnapshot = null
                )
                val obj = JSONObject(res)
                obj.optString("replyText").ifBlank { "কাস্টম OpenAI-Compatible API সফলভাবে সংযুক্ত হয়েছে!" }
            }
            CustomApiProvider.CUSTOM_GEMINI_KEY -> {
                val res = callCustomGeminiRestApi(
                    config = config,
                    promptText = "Reply with JSON {\"replyText\":\"হ্যালো বন্ধু, তোমার Gemini API Key কাজ করছে!\",\"emotion\":\"HAPPY\"}",
                    cameraSnapshot = null,
                    audioBytes = null
                )
                val obj = JSONObject(res)
                obj.optString("replyText").ifBlank { "কাস্টম Gemini API Key সফলভাবে সংযুক্ত হয়েছে!" }
            }
            CustomApiProvider.CUSTOM_WEBHOOK -> {
                val res = callCustomWebhookApi(config, "Ping connection test", "হ্যালো মায়া")
                val obj = JSONObject(res)
                obj.optString("replyText").ifBlank { "কাস্টম Webhook সংযুক্ত হয়েছে!" }
            }
        }
    }

    private fun extractJsonObjectString(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) return trimmed
        val first = trimmed.indexOf('{')
        val last = trimmed.lastIndexOf('}')
        if (first in 0 until last) {
            return trimmed.substring(first, last + 1)
        }
        return JSONObject().put("replyText", trimmed).toString()
    }

    private fun parseReplyJson(
        rawJson: String,
        forceSandboxWork: Boolean,
        activeCustomMood: CustomMood?
    ): MayaAiReply {
        val json = JSONObject(extractJsonObjectString(rawJson))
        val rawSandboxType = json.optString("sandboxType", "NONE")
        val resolvedSandboxType = if (rawSandboxType.equals("NONE", ignoreCase = true) || rawSandboxType.isBlank()) {
            if (forceSandboxWork) SandboxWorkType.DOCUMENT else null
        } else {
            SandboxWorkType.fromRaw(rawSandboxType)
        }
        val fallbackEmotion = activeCustomMood?.let { MayaEmotion.fromRaw(it.baseEmotion) } ?: MayaEmotion.HAPPY
        val emotion = if (json.has("emotion")) MayaEmotion.fromRaw(json.optString("emotion")) else fallbackEmotion

        return MayaAiReply(
            replyText = json.optString("replyText", "").ifBlank {
                "আমি তোমার কথা শুনছি, বলো তোমার জন্য কী করতে পারি।"
            },
            emotion = emotion,
            emotionIntensity = json.optDouble("emotionIntensity", 0.85).toFloat().coerceIn(0.3f, 1.0f),
            detectedUserMood = json.optString("detectedUserMood", "স্বাভাবিক").trim().ifBlank { "স্বাভাবিক" },
            actionType = PhoneActionType.fromRaw(json.optString("actionType")),
            actionParam = json.optString("actionParam", "").trim(),
            memoryFact = json.optString("memoryFact", "").trim(),
            memoryCategory = MemoryCategory.fromRaw(json.optString("memoryCategory")),
            sandboxType = resolvedSandboxType,
            sandboxTitle = json.optString("sandboxTitle", "").trim(),
            sandboxContent = json.optString("sandboxContent", "").trim()
        )
    }

    suspend fun generateDailyDiarySummary(
        moodLabel: String,
        stepsToday: Long,
        recentMessages: List<ChatMessage>,
        customApiConfig: CustomApiConfig
    ): String {
        val chatSnippet = if (recentMessages.isEmpty()) {
            "আজ তেমন বেশি কথা হয়নি, তবে মনটা ভালো রাখার চেষ্টা করেছি।"
        } else {
            recentMessages.takeLast(10).joinToString("\n") { "${it.sender}: ${it.text}" }
        }
        val diaryPrompt = """
            আজকের দিনটি নিয়ে মায়ার পক্ষ থেকে ২-৩ বাক্যের একটি সুন্দর, আবেগঘন ও ব্যক্তিগত বাংলা ডায়েরি সারসংক্ষেপ লিখে দাও।
            আজকের ইউজার মুড: $moodLabel
            আজ হাঁটা হয়েছে: $stepsToday কদম
            আজকের কিছু কথা:
            $chatSnippet
            শুধু JSON উত্তর দাও যেখানে replyText ফিল্ডে ডায়েরির লেখাটি থাকবে।
        """.trimIndent()

        val raw = when (customApiConfig.provider) {
            CustomApiProvider.BUILTIN_GEMINI -> callBuiltInFirebaseAi(diaryPrompt, null, null, true)
            CustomApiProvider.OPENAI_COMPATIBLE -> callOpenAiCompatibleApi(customApiConfig, diaryPrompt, null)
            CustomApiProvider.CUSTOM_GEMINI_KEY -> callCustomGeminiRestApi(customApiConfig, diaryPrompt, null, null)
            CustomApiProvider.CUSTOM_WEBHOOK -> callCustomWebhookApi(customApiConfig, diaryPrompt, "আজকের ডায়েরি")
        }
        val obj = JSONObject(extractJsonObjectString(raw))
        return obj.optString("replyText").ifBlank {
            "আজকের দিনটি ছিল সুন্দর ($moodLabel)। আজ $stepsToday কদম হাঁটা হয়েছে এবং মায়ার সাথে দারুণ সময় কেটেছে।"
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
