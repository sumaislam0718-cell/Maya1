package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.CustomApiConfig
import com.example.data.CustomApiProvider
import com.example.data.PreferredLanguage
import com.example.data.PrivacyLockState
import com.example.data.UserProfile
import com.example.data.VoiceSourceMode
import com.example.ui.theme.CosmicSurfaceElevated

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    profile: UserProfile?,
    customApiConfig: CustomApiConfig,
    privacyLockState: PrivacyLockState,
    voiceReadyLabel: String,
    voiceUploadNotice: String?,
    customApiTestResult: String?,
    onTestVoice: (Float, Float, PreferredLanguage) -> Unit,
    onUploadCustomVoice: (Uri) -> Unit,
    onPlayUploadedSample: () -> Unit,
    onSelectVoiceSourceMode: (VoiceSourceMode) -> Unit,
    onToggleAutoMoodDetect: (Boolean) -> Unit,
    onSetPasswordAndLock: (String) -> Unit,
    onLockAppNow: () -> Unit,
    onClearPasswordLock: () -> Unit,
    onSaveCustomApi: (CustomApiConfig) -> Unit,
    onTestCustomApi: (CustomApiConfig) -> Unit,
    onSave: (String, String, PreferredLanguage, Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSection by remember { mutableIntStateOf(0) }

    var displayName by remember(profile) { mutableStateOf(profile?.displayName ?: "বন্ধু") }
    var companionName by remember(profile) { mutableStateOf(profile?.companionName ?: "মায়া") }
    var selectedLang by remember(profile) {
        mutableStateOf(PreferredLanguage.fromRaw(profile?.preferredLanguage))
    }
    var pitch by remember(profile) {
        mutableFloatStateOf((profile?.voicePitch ?: 1.32).toFloat().coerceIn(0.80f, 1.55f))
    }
    var speed by remember(profile) {
        mutableFloatStateOf((profile?.voiceSpeed ?: 0.95).toFloat().coerceIn(0.75f, 1.35f))
    }
    var autoMoodEnabled by remember(profile) {
        mutableStateOf(profile?.autoMoodDetectEnabled ?: true)
    }
    val voiceMode = VoiceSourceMode.fromRaw(profile?.voiceSourceMode)
    var lockPasswordDraft by remember { mutableStateOf("") }
    var showLockPassword by remember { mutableStateOf(false) }

    // Custom API draft state
    var apiProvider by remember(customApiConfig) { mutableStateOf(customApiConfig.provider) }
    var apiBaseUrl by remember(customApiConfig) { mutableStateOf(customApiConfig.baseUrl) }
    var apiKey by remember(customApiConfig) { mutableStateOf(customApiConfig.apiKey) }
    var apiModel by remember(customApiConfig) { mutableStateOf(customApiConfig.modelName) }
    var ttsEndpoint by remember(customApiConfig) { mutableStateOf(customApiConfig.customTtsEndpoint) }
    var ttsApiKey by remember(customApiConfig) { mutableStateOf(customApiConfig.customTtsApiKey) }
    var ttsVoiceId by remember(customApiConfig) { mutableStateOf(customApiConfig.customTtsVoiceId) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadCustomVoice(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "মায়া কন্ট্রোল, কণ্ঠ ও কাস্টম API",
                style = MaterialTheme.typography.headlineSmall
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    icon = { Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null) },
                    modifier = Modifier.testTag("settings_tab_general")
                ) {
                    Text("সাধারণ")
                }
                SegmentedButton(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                    modifier = Modifier.testTag("settings_tab_voice")
                ) {
                    Text("কণ্ঠ আপলোড")
                }
                SegmentedButton(
                    selected = selectedSection == 2,
                    onClick = { selectedSection = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    icon = { Icon(Icons.Rounded.Api, contentDescription = null) },
                    modifier = Modifier.testTag("settings_tab_api")
                ) {
                    Text("Custom API")
                }
            }

            if (selectedSection == 0) {
                Surface(
                    color = CosmicSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "সক্রিয় AI: ${apiProvider.label}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "ভয়েস ও অটো মুড সক্রিয় রয়েছে।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Connected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = companionName,
                    onValueChange = { if (it.length <= 30) companionName = it },
                    label = { Text("সঙ্গীর নাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_companion_name_input")
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 60) displayName = it },
                    label = { Text("তোমার নাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_user_name_input")
                )

                Surface(
                    color = CosmicSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("অটো মুড ডিটেকশন", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "কথা, ভয়েস ও ক্যামেরা দেখে তোমার মুড নিজেই বুঝবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoMoodEnabled,
                            onCheckedChange = {
                                autoMoodEnabled = it
                                onToggleAutoMoodDetect(it)
                            }
                        )
                    }
                }

                // Single Password Persistent Privacy Lock Card
                Surface(
                    color = CosmicSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("অ্যাপ পাসওয়ার্ড লক", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = when {
                                !privacyLockState.hasPassword -> "স্ট্যাটাস: কোনো পাসওয়ার্ড দেওয়া নেই।"
                                privacyLockState.isLockedNow -> "স্ট্যাটাস: লক চালু আছে।"
                                else -> "স্ট্যাটাস: চিরস্থায়ী আনলক অবস্থায় আছে (ভেতর থেকে আবার লক না করা পর্যন্ত আর পাসওয়ার্ড চাইবে না)।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedTextField(
                            value = lockPasswordDraft,
                            onValueChange = { lockPasswordDraft = it },
                            label = { Text(if (privacyLockState.hasPassword) "নতুন পাসওয়ার্ড (পরিবর্তন করতে)" else "পাসওয়ার্ড সেট করো") },
                            singleLine = true,
                            visualTransformation = if (showLockPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showLockPassword = !showLockPassword }) {
                                    Icon(
                                        imageVector = if (showLockPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "পাসওয়ার্ড দেখাও বা লুকাও"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_lock_password_input")
                        )
                        Button(
                            onClick = {
                                if (lockPasswordDraft.isNotBlank()) {
                                    onSetPasswordAndLock(lockPasswordDraft)
                                    lockPasswordDraft = ""
                                    onDismiss()
                                }
                            },
                            enabled = lockPasswordDraft.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_set_password_lock_button")
                        ) {
                            Text("পাসওয়ার্ড সেভ ও লক চালু করো")
                        }
                        if (privacyLockState.hasPassword) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onLockAppNow()
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_lock_now_button")
                                ) {
                                    Text("এখনই লক করো")
                                }
                                OutlinedButton(
                                    onClick = { onClearPasswordLock() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_clear_lock_button")
                                ) {
                                    Text("লক মুছে ফেলো", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                Text(text = "কথোপকথনের ভাষা", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PreferredLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLang == lang,
                            onClick = { selectedLang = lang },
                            label = { Text(lang.label) }
                        )
                    }
                }

                Surface(
                    color = CosmicSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = voiceReadyLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "সুন্দর কণ্ঠের প্রিসেট:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = pitch in 1.32f..1.36f && speed in 0.88f..0.92f,
                                onClick = {
                                    pitch = 1.34f
                                    speed = 0.90f
                                },
                                label = { Text("মিষ্টি রোমান্টিক (মেয়ে)") }
                            )
                            FilterChip(
                                selected = pitch in 1.37f..1.42f && speed in 0.90f..0.94f,
                                onClick = {
                                    pitch = 1.38f
                                    speed = 0.92f
                                },
                                label = { Text("কিউট মেয়ে কণ্ঠ") }
                            )
                            FilterChip(
                                selected = pitch in 1.26f..1.30f && speed in 0.92f..0.96f,
                                onClick = {
                                    pitch = 1.28f
                                    speed = 0.94f
                                },
                                label = { Text("ন্যাচারাল সফট (মেয়ে)") }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "মেয়ে কণ্ঠের সুর (Pitch): ${String.format("%.2f", pitch)}x",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = pitch,
                            onValueChange = { pitch = it },
                            valueRange = 0.85f..1.55f
                        )
                        Text(
                            text = "কথা বলার গতি (Smoothness): ${String.format("%.2f", speed)}x",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = speed,
                            onValueChange = { speed = it },
                            valueRange = 0.75f..1.20f
                        )
                        OutlinedButton(
                            onClick = { onTestVoice(pitch, speed, selectedLang) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("test_voice_button")
                        ) {
                            Text("নতুন মেয়ে কণ্ঠ টেস্ট করো")
                        }
                    }
                }
            } else if (selectedSection == 1) {
                Text(
                    text = "কণ্ঠ নির্বাচন ও কাস্টম ভয়েস আপলোড",
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceSourceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = voiceMode == mode,
                            onClick = { onSelectVoiceSourceMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Surface(
                    color = CosmicSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "যেকোনো মানুষের কণ্ঠ আপলোড করো",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "ফোন থেকে MP3, WAV বা M4A ভয়েস ক্লিপ আপলোড করলে মায়া সেই কণ্ঠের পিচ ও বলার গতি বিশ্লেষণ করে সেই সুরেই বাংলায় কথা বলবে।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upload_custom_voice_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ফোন থেকে কণ্ঠ আপলোড করো")
                        }

                        if (!profile?.customVoiceName.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "সেভ করা কণ্ঠ: ${profile?.customVoiceName}",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            text = "পিচ: ${String.format("%.2f", profile?.customVoicePitchFactor ?: 1.12)}x • গতি: ${String.format("%.2f", profile?.customVoiceSpeedFactor ?: 0.96)}x",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(onClick = onPlayUploadedSample) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "স্যাম্পল শোনো", modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("শোনো")
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = voiceUploadNotice != null) {
                            Text(
                                text = voiceUploadNotice.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "যেকোনো সাইডের Custom AI & Voice API",
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomApiProvider.entries.forEach { provider ->
                        FilterChip(
                            selected = apiProvider == provider,
                            onClick = { apiProvider = provider },
                            label = { Text(provider.label) },
                            modifier = Modifier.testTag("api_provider_${provider.name.lowercase()}")
                        )
                    }
                }

                if (apiProvider != CustomApiProvider.BUILTIN_GEMINI) {
                    OutlinedTextField(
                        value = apiBaseUrl,
                        onValueChange = { apiBaseUrl = it },
                        label = {
                            Text(
                                when (apiProvider) {
                                    CustomApiProvider.OPENAI_COMPATIBLE -> "Base URL (e.g. https://api.groq.com/openai/v1)"
                                    CustomApiProvider.CUSTOM_GEMINI_KEY -> "Base URL (ঐচ্ছিক, ডিফল্ট Google Gemini)"
                                    CustomApiProvider.CUSTOM_WEBHOOK -> "Custom Endpoint URL (https://...)"
                                    else -> ""
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_api_url_input")
                    )

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key / Bearer Token") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_api_key_input")
                    )

                    OutlinedTextField(
                        value = apiModel,
                        onValueChange = { apiModel = it },
                        label = { Text("Model Name (e.g. gpt-4o-mini, llama-3.3-70b, gemini-2.5-flash)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_api_model_input")
                    )
                }

                Surface(
                    color = CosmicSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "ঐচ্ছিক: কাস্টম Voice / ElevenLabs TTS API",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedTextField(
                            value = ttsEndpoint,
                            onValueChange = { ttsEndpoint = it },
                            label = { Text("TTS Endpoint (blank for ElevenLabs default)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = ttsApiKey,
                            onValueChange = { ttsApiKey = it },
                            label = { Text("Voice API Key") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = ttsVoiceId,
                            onValueChange = { ttsVoiceId = it },
                            label = { Text("Voice ID (cloned / custom voice ID)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                val draftConfig = CustomApiConfig(
                    provider = apiProvider,
                    baseUrl = apiBaseUrl,
                    apiKey = apiKey,
                    modelName = apiModel,
                    customTtsEndpoint = ttsEndpoint,
                    customTtsApiKey = ttsApiKey,
                    customTtsVoiceId = ttsVoiceId
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTestCustomApi(draftConfig) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_custom_api_button")
                    ) {
                        Text("টেস্ট করো")
                    }
                    Button(
                        onClick = { onSaveCustomApi(draftConfig) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_custom_api_button")
                    ) {
                        Text("API সেভ করো")
                    }
                }

                AnimatedVisibility(visible = customApiTestResult != null) {
                    Text(
                        text = customApiTestResult.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("cancel_settings_button")
                ) {
                    Text("বন্ধ করো")
                }

                Button(
                    onClick = {
                        onSave(displayName, companionName, selectedLang, pitch, speed)
                        onSaveCustomApi(
                            CustomApiConfig(
                                provider = apiProvider,
                                baseUrl = apiBaseUrl,
                                apiKey = apiKey,
                                modelName = apiModel,
                                customTtsEndpoint = ttsEndpoint,
                                customTtsApiKey = ttsApiKey,
                                customTtsVoiceId = ttsVoiceId
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_settings_button")
                ) {
                    Text("সব সেভ করো")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
