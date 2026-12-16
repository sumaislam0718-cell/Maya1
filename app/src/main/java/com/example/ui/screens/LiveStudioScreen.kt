package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AmbientSoundType
import com.example.data.ChatMessage
import com.example.data.CustomMood
import com.example.data.MayaEmotion
import com.example.data.PhoneActionType
import com.example.data.WellnessSessionType
import com.example.ui.MayaViewModel
import com.example.ui.StreamState
import com.example.ui.components.CameraVisionPip
import com.example.ui.components.FullscreenVideoCallOverlay
import com.example.ui.components.LookCustomizerSheet
import com.example.ui.components.Maya3DAvatar
import com.example.ui.components.WellnessBuddySheet
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.DeepCosmicNavy
import com.example.ui.theme.MidnightVoid

@Composable
fun LiveStudioScreen(
    viewModel: MayaViewModel,
    onOpenSettings: () -> Unit,
    onOpenSandbox: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val customMoodsState by viewModel.customMoodsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val emotion by viewModel.currentEmotion.collectAsStateWithLifecycle()
    val emotionIntensity by viewModel.emotionIntensity.collectAsStateWithLifecycle()
    val detectedUserMood by viewModel.detectedUserMood.collectAsStateWithLifecycle()
    val isGoodUserMood by viewModel.isGoodUserMood.collectAsStateWithLifecycle()
    val flyingKissNonce by viewModel.flyingKissNonce.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val isLiveLoop by viewModel.isLiveLoopActive.collectAsStateWithLifecycle()
    val isWakeWordMode by viewModel.isWakeWordMode.collectAsStateWithLifecycle()
    val isVisionEnabled by viewModel.isVisionEnabled.collectAsStateWithLifecycle()
    val isFacePresent by viewModel.isFacePresent.collectAsStateWithLifecycle()
    val isFaceRecognized by viewModel.isFaceRecognized.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isRecordingDirectAudio by viewModel.isRecordingDirectAudio.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val speechAmp by viewModel.speechAmplitude.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val liveCaption by viewModel.liveCaption.collectAsStateWithLifecycle()
    val motion by viewModel.motionSnapshot.collectAsStateWithLifecycle()
    val battery by viewModel.batteryStatus.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val actionBanner by viewModel.lastActionBanner.collectAsStateWithLifecycle()
    val sandboxCreatedBanner by viewModel.sandboxCreatedBanner.collectAsStateWithLifecycle()
    val aiErrorBanner by viewModel.aiErrorBanner.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val lookConfig by viewModel.lookConfig.collectAsStateWithLifecycle()
    val customBgBitmap by viewModel.customBgBitmap.collectAsStateWithLifecycle()
    val ambientSound by viewModel.ambientSound.collectAsStateWithLifecycle()
    val wellnessSession by viewModel.wellnessSession.collectAsStateWithLifecycle()
    val wellnessRemainingSec by viewModel.wellnessRemainingSec.collectAsStateWithLifecycle()
    val englishPracticeMode by viewModel.englishPracticeMode.collectAsStateWithLifecycle()
    val isVideoCallFullscreen by viewModel.isVideoCallFullscreen.collectAsStateWithLifecycle()

    var textDraft by remember { mutableStateOf("") }
    var showCreateMoodDialog by remember { mutableStateOf(false) }
    var moodBeingEdited by remember { mutableStateOf<CustomMood?>(null) }
    var showLookSheet by remember { mutableStateOf(false) }
    var showWellnessSheet by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.toggleLiveVoiceMode(granted)
    }

    val directAudioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.startDirectVoiceCommand(granted)
    }

    val wakeMicPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.toggleWakeWordMode(granted)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setVisionEnabled(granted)
    }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val photoAnalyzerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.analyzePickedPhoto(uri)
        }
    }

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    val profile = (profileState as? StreamState.Success)?.data
    val customMoods = (customMoodsState as? StreamState.Success)?.data.orEmpty()
    val activeCustomMoodId = profile?.activeCustomMoodId ?: 0L
    val autoMoodEnabled = profile?.autoMoodDetectEnabled ?: true
    val companionName = profile?.companionName ?: "মায়া"
    val totalSteps = (profile?.totalStepsToday ?: 0L) + motion.sessionSteps
    val recentMessages = (messagesState as? StreamState.Success)?.data.orEmpty().takeLast(3)
    val nowMs = System.currentTimeMillis()
    val firstMetMs = (profile?.firstMetMillis ?: nowMs).takeIf { it > 0L } ?: nowMs
    val daysSinceFirstMet = (((nowMs - firstMetMs) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
    val activeDaysTalked = (profile?.activeDaysCount ?: 1).coerceAtLeast(1)

    val auraTint by animateColorAsState(
        targetValue = emotion.primaryColor.copy(alpha = 0.16f),
        label = "bgAura"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightVoid, DeepCosmicNavy, auraTint.copy(alpha = 0.25f))
                )
            )
    ) {
        val avatarSize = if (maxHeight < 680.dp) 210.dp else 260.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.Center)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // 1. Top Telemetry & Control Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CosmicSurface,
                    shape = RoundedCornerShape(50),
                    onClick = {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                            activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsWalk,
                            contentDescription = "Movement",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${motion.motionState.bengaliHint} • $totalSteps কদম",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = CosmicSurface,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (battery.second) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = "Battery",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${battery.first}%",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = {
                            if (isVisionEnabled) {
                                viewModel.setVisionEnabled(false)
                            } else if (hasCameraPermission()) {
                                viewModel.setVisionEnabled(true)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.testTag("toggle_vision_button")
                    ) {
                        Icon(
                            imageVector = if (isVisionEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            contentDescription = "Toggle Live Camera Vision",
                            tint = if (isVisionEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Companion Settings",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 2. Hero 3D Expressive Avatar + Optional Camera Vision PiP
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(avatarSize + 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Maya3DAvatar(
                    emotion = emotion,
                    intensity = emotionIntensity,
                    speechAmplitude = speechAmp,
                    isListening = isListening,
                    isThinking = isThinking,
                    tiltX = motion.tiltX,
                    tiltY = motion.tiltY,
                    isGoodUserMood = isGoodUserMood,
                    flyingKissNonce = flyingKissNonce,
                    lookConfig = lookConfig,
                    customBgBitmap = customBgBitmap,
                    onAvatarTapped = {
                        val next = when (emotion) {
                            MayaEmotion.HAPPY -> MayaEmotion.FLYING_KISS
                            MayaEmotion.FLYING_KISS -> MayaEmotion.LAUGHING
                            MayaEmotion.LAUGHING -> MayaEmotion.CARING
                            MayaEmotion.CRYING -> MayaEmotion.CARING
                            else -> MayaEmotion.FLYING_KISS
                        }
                        viewModel.triggerEmotionDemo(next)
                    },
                    modifier = Modifier
                        .size(avatarSize)
                        .testTag("maya_3d_avatar")
                )

                if (isVisionEnabled) {
                    CameraVisionPip(
                        isFacePresent = isFacePresent,
                        isFaceRecognized = isFaceRecognized,
                        onSnapshotCaptured = { bmp ->
                            viewModel.attachCameraSnapshot(bmp)
                            viewModel.sendUserMessage(
                                "দেখো তো আমি এখন কী করছি আর আমার আশেপাশে কী আছে?",
                                bmp
                            )
                        },
                        onFacePresenceUpdated = { present, sig, smiling, autoGreet ->
                            viewModel.onFacePresenceUpdated(present, sig, smiling, autoGreet)
                        },
                        onAutoPresenceSnapshot = { bmp, sig, smiling ->
                            viewModel.onAutoPresenceSnapshot(bmp, sig, smiling)
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 4.dp, top = 4.dp)
                    )
                }
            }

            // 3. Companion Emotion Badge & Hands-Free Wake-Word / Face Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = emotion.primaryColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = emotion.primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$companionName • ${emotion.bengaliLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = emotion.primaryColor
                        )
                    }
                }

                Surface(
                    color = CosmicSurface,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${daysSinceFirstMet}ম দিন • $activeDaysTalked দিন কথা",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "তোমার মুড: $detectedUserMood",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = isWakeWordMode,
                    onClick = {
                        if (hasMicPermission()) {
                            viewModel.toggleWakeWordMode(true)
                        } else {
                            wakeMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Hearing,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            if (isWakeWordMode) "'মায়া' ডাকলে শুনছে ✓" else "'মায়া' ডাকলে শুনবে"
                        )
                    },
                    modifier = Modifier.testTag("wake_word_toggle_chip")
                )

                if (isVisionEnabled) {
                    FilterChip(
                        selected = isFaceRecognized,
                        onClick = { viewModel.enrollCurrentFace() },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Face,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                if (isFaceRecognized) "চেহারা চিনেছে ✓" else "চেহারা চিনে রাখো"
                            )
                        },
                        modifier = Modifier.testTag("enroll_face_chip")
                    )
                }

                AssistChip(
                    onClick = { viewModel.setVideoCallFullscreen(true) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("ভিডিও কল") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated),
                    modifier = Modifier.testTag("video_call_chip")
                )

                AssistChip(
                    onClick = { showLookSheet = true },
                    leadingIcon = {
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("সাজ ও দৃশ্য") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated),
                    modifier = Modifier.testTag("look_customizer_chip")
                )

                FilterChip(
                    selected = ambientSound != AmbientSoundType.NONE || wellnessSession != WellnessSessionType.NONE,
                    onClick = { showWellnessSheet = true },
                    leadingIcon = {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("রিল্যাক্স / ফোকাস") },
                    modifier = Modifier.testTag("wellness_buddy_chip")
                )

                AssistChip(
                    onClick = {
                        photoAnalyzerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("ছবি / রসিদ") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated),
                    modifier = Modifier.testTag("photo_analyzer_chip")
                )

                FilterChip(
                    selected = englishPracticeMode,
                    onClick = { viewModel.toggleEnglishPracticeMode() },
                    leadingIcon = {
                        Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(if (englishPracticeMode) "EN প্র্যাকটিস ✓" else "ইংরেজি শেখো") },
                    modifier = Modifier.testTag("english_practice_chip")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Custom Moods + Auto Mood Detect Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = autoMoodEnabled && activeCustomMoodId == 0L,
                    onClick = { viewModel.selectCustomMood(null) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Mood,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Auto মুড") },
                    modifier = Modifier.testTag("auto_mood_chip")
                )

                customMoods.forEach { customMood ->
                    FilterChip(
                        selected = activeCustomMoodId == customMood.id,
                        onClick = { viewModel.selectCustomMood(customMood) },
                        label = { Text(customMood.name) },
                        modifier = Modifier.testTag("custom_mood_chip_${customMood.id}")
                    )
                }

                AssistChip(
                    onClick = {
                        moodBeingEdited = null
                        showCreateMoodDialog = true
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("নতুন মুড / প্রম্পট") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated),
                    modifier = Modifier.testTag("create_custom_mood_chip")
                )
            }

            // Active Custom Mood Prompt Preview & Quick Edit Card
            val activeMoodObj = customMoods.firstOrNull { it.id == activeCustomMoodId }
            if (activeMoodObj != null && !autoMoodEnabled) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = CosmicSurfaceElevated.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "সক্রিয় মুড: ${activeMoodObj.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = activeMoodObj.stylePrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                moodBeingEdited = activeMoodObj
                                showCreateMoodDialog = true
                            },
                            modifier = Modifier.testTag("edit_active_mood_prompt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "মুড প্রম্পট এডিট করো",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Emotion Strip so user can experience crying, laughing, caring, excited instantly
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    MayaEmotion.HAPPY,
                    MayaEmotion.FLYING_KISS,
                    MayaEmotion.LAUGHING,
                    MayaEmotion.CRYING,
                    MayaEmotion.CARING,
                    MayaEmotion.EXCITED,
                    MayaEmotion.SURPRISED,
                    MayaEmotion.PROUD
                ).forEach { mood ->
                    FilterChip(
                        selected = emotion == mood,
                        onClick = { viewModel.triggerEmotionDemo(mood) },
                        label = { Text(mood.bengaliLabel) },
                        modifier = Modifier.testTag("emotion_chip_${mood.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Live Voice Caption & Error/Action/Sandbox Banners
            AnimatedVisibility(
                visible = aiErrorBanner != null ||
                    voiceError != null ||
                    actionBanner != null ||
                    sandboxCreatedBanner != null
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val err = aiErrorBanner ?: voiceError
                    if (err != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp),
                            onClick = { viewModel.clearBanners() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    if (sandboxCreatedBanner != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                viewModel.clearBanners()
                                onOpenSandbox()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sandbox_created_banner")
                        ) {
                            Text(
                                text = "স্যান্ডবক্সে কাজ সম্পন্ন: $sandboxCreatedBanner — খুলতে চাপো",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                    if (actionBanner != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            onClick = { viewModel.clearBanners() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "ফোন কন্ট্রোল: $actionBanner",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                color = CosmicSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (partialTranscript.isNotBlank()) {
                        Text(
                            text = "You: \"$partialTranscript\"",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    if (isThinking) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$companionName মন দিয়ে ভাবছে...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = liveCaption,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (recentMessages.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        RecentMiniHistory(recentMessages)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Gemini Live Orb Control & Quick Phone Control Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        viewModel.executeManualPhoneAction(
                            if (isTorchOn) PhoneActionType.FLASHLIGHT_OFF else PhoneActionType.FLASHLIGHT_ON
                        )
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("quick_torch_button")
                ) {
                    Icon(
                        imageVector = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = "Toggle Flashlight"
                    )
                }

                Spacer(modifier = Modifier.width(18.dp))

                // Main Gemini Live Voice Orb
                FilledIconButton(
                    onClick = {
                        if (hasMicPermission()) {
                            viewModel.toggleLiveVoiceMode(true)
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isLiveLoop || isListening || isRecordingDirectAudio) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = Color(0xFF070B19)
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("live_voice_orb_button")
                ) {
                    Icon(
                        imageVector = when {
                            isLiveLoop || isRecordingDirectAudio -> Icons.Rounded.Stop
                            isListening -> Icons.Rounded.GraphicEq
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = if (isLiveLoop) "লাইভ ভয়েস বন্ধ করো" else "লাইভ ভয়েস শুরু করো",
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Direct Audio Mic button (works reliably even if device SpeechRecognizer fails)
                FilledTonalIconButton(
                    onClick = {
                        if (isSpeaking) {
                            viewModel.voiceEngine.stopSpeaking()
                        } else if (hasMicPermission()) {
                            viewModel.startDirectVoiceCommand(true)
                        } else {
                            directAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("direct_audio_voice_button")
                ) {
                    Icon(
                        imageVector = when {
                            isSpeaking -> Icons.Rounded.MicOff
                            isRecordingDirectAudio -> Icons.Rounded.Stop
                            else -> Icons.Rounded.RecordVoiceOver
                        },
                        contentDescription = if (isSpeaking) "কথা থামাও" else "ডাইরেক্ট ভয়েস কমান্ড"
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    isRecordingDirectAudio -> "সরাসরি অডিও শুনছি... কথা শেষ হলেই বুঝে নেব"
                    isLiveLoop && isListening -> "লাইভ বাংলা ভয়েস চালু • এখন কথা বলো..."
                    isLiveLoop && isSpeaking -> "মায়া মেয়ে কণ্ঠে বাংলায় কথা বলছে..."
                    isWakeWordMode && isListening -> "'মায়া' বলে ডাকো, আমি সাথে সাথে উত্তর দেব..."
                    isLiveLoop -> "লাইভ মোড চালু • হ্যান্ডস-ফ্রি কথোপকথন"
                    else -> "বাম মাইকে লাইভ কথা, ডান বাটনে ডাইরেক্ট ভয়েস কমান্ড"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Prompt / Command Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { viewModel.sendUserMessage("আমার মন আজ খুব ভালো, আমাকে একটা মিষ্টি ফ্লাইং কিস দাও!") },
                    label = { Text("ফ্লাইং কিস দাও") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated)
                )
                AssistChip(
                    onClick = { viewModel.sendUserMessage("আমরা কত দিন ধরে কথা বলছি আর আমার কী কী কথা তোমার মনে আছে?") },
                    label = { Text("কত দিন ধরে কথা?") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated)
                )
                AssistChip(
                    onClick = { viewModel.sendUserMessage("তুমি একটু হাসো তো!") },
                    label = { Text("একটু হাসো") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated)
                )
                AssistChip(
                    onClick = { viewModel.sendUserMessage("আজকে আমার মনটা খুব খারাপ, তুমি একটু কাঁদো আমার সাথে") },
                    label = { Text("মন খারাপ / কাঁদো") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated)
                )
                AssistChip(
                    onClick = { viewModel.sendUserMessage("স্যান্ডবক্সে আমার জন্য একটা কাজের তালিকা তৈরি করো") },
                    label = { Text("স্যান্ডবক্সে কাজ করো") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated)
                )
                AssistChip(
                    onClick = { viewModel.sendUserMessage("আমি কোন সময় কী করছি আর আমার নড়াচড়া কেমন দেখছো?") },
                    label = { Text("আমি কী করছি?") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated)
                )
                AssistChip(
                    onClick = { viewModel.sendUserMessage("টর্চ লাইট অন করো") },
                    label = { Text("টর্চ জ্বালাও") },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            }

            // Pinned Text Input Bar (always visible right above keyboard)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = textDraft,
                    onValueChange = { textDraft = it },
                    placeholder = { Text("বাংলায় বলো বা লেখো...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = CosmicSurface,
                        unfocusedContainerColor = CosmicSurface
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (textDraft.isNotBlank() && !isThinking) {
                                val msg = textDraft
                                textDraft = ""
                                viewModel.sendUserMessage(msg)
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_text_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (textDraft.isNotBlank() && !isThinking) {
                            val msg = textDraft
                            textDraft = ""
                            viewModel.sendUserMessage(msg)
                        }
                    },
                    enabled = textDraft.isNotBlank() && !isThinking,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("send_message_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send Message"
                    )
                }
            }
        }
    }

    if (showCreateMoodDialog) {
        val editing = moodBeingEdited
        CreateCustomMoodDialog(
            initialMood = editing,
            onDismiss = {
                showCreateMoodDialog = false
                moodBeingEdited = null
            },
            onSave = { name, stylePrompt, baseEmotion, pitch, speed ->
                if (editing != null) {
                    viewModel.updateCustomMood(editing, name, stylePrompt, baseEmotion, pitch, speed)
                } else {
                    viewModel.createCustomMood(name, stylePrompt, baseEmotion, pitch, speed)
                }
                showCreateMoodDialog = false
                moodBeingEdited = null
            },
            onDelete = if (editing != null) {
                {
                    viewModel.deleteCustomMood(editing.id)
                    showCreateMoodDialog = false
                    moodBeingEdited = null
                }
            } else {
                null
            }
        )
    }

    if (showLookSheet) {
        LookCustomizerSheet(
            lookConfig = lookConfig,
            onUpdateLook = { viewModel.updateLookConfig(it) },
            onPickCustomPhoto = { uri -> viewModel.setCustomScenePhoto(uri) },
            onDismiss = { showLookSheet = false }
        )
    }

    if (showWellnessSheet) {
        WellnessBuddySheet(
            ambientSound = ambientSound,
            wellnessSession = wellnessSession,
            remainingSeconds = wellnessRemainingSec,
            onToggleAmbientSound = { viewModel.toggleAmbientSound(it) },
            onStartFocusPomodoro = { viewModel.startFocusPomodoro() },
            onStartSleepMeditation = { viewModel.startSleepMeditation() },
            onStopSession = { viewModel.stopWellnessSession() },
            onDismiss = { showWellnessSheet = false }
        )
    }

    if (isVideoCallFullscreen) {
        FullscreenVideoCallOverlay(
            companionName = companionName,
            emotion = emotion,
            emotionIntensity = emotionIntensity,
            speechAmplitude = speechAmp,
            isListening = isListening,
            isThinking = isThinking,
            isLiveLoop = isLiveLoop,
            tiltX = motion.tiltX,
            tiltY = motion.tiltY,
            isGoodUserMood = isGoodUserMood,
            flyingKissNonce = flyingKissNonce,
            lookConfig = lookConfig,
            customBgBitmap = customBgBitmap,
            liveCaption = liveCaption,
            isVisionEnabled = isVisionEnabled,
            isFacePresent = isFacePresent,
            isFaceRecognized = isFaceRecognized,
            onSnapshotCaptured = { bmp ->
                viewModel.attachCameraSnapshot(bmp)
                viewModel.sendUserMessage("ভিডিও কলে দেখে বলো আমাকে কেমন লাগছে?", bmp)
            },
            onFacePresenceUpdated = { present, sig, smiling, autoGreet ->
                viewModel.onFacePresenceUpdated(present, sig, smiling, autoGreet)
            },
            onAutoPresenceSnapshot = { bmp, sig, smiling ->
                viewModel.onAutoPresenceSnapshot(bmp, sig, smiling)
            },
            onToggleLiveVoice = {
                if (hasMicPermission()) {
                    viewModel.toggleLiveVoiceMode(true)
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onSendFlyingKiss = { viewModel.triggerEmotionDemo(MayaEmotion.FLYING_KISS) },
            onCloseVideoCall = { viewModel.setVideoCallFullscreen(false) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCustomMoodDialog(
    initialMood: CustomMood? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, MayaEmotion, Float, Float) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember(initialMood) { mutableStateOf(initialMood?.name ?: "") }
    var stylePrompt by remember(initialMood) { mutableStateOf(initialMood?.stylePrompt ?: "") }
    var baseEmotion by remember(initialMood) {
        mutableStateOf(
            initialMood?.let { MayaEmotion.fromRaw(it.baseEmotion) } ?: MayaEmotion.CARING
        )
    }
    var pitch by remember(initialMood) {
        mutableFloatStateOf((initialMood?.voicePitch ?: 1.34).toFloat().coerceIn(0.85f, 1.55f))
    }
    var speed by remember(initialMood) {
        mutableFloatStateOf((initialMood?.voiceSpeed ?: 0.92).toFloat().coerceIn(0.75f, 1.20f))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialMood != null) "মুড ও প্রম্পট এডিট করো" else "নতুন কাস্টম মুড ও প্রম্পট")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("দ্রুত টেমপ্লেট:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = {
                            name = "গার্লফ্রেন্ড মুড"
                            stylePrompt = "তুমি আমার মিষ্টি, রোমান্টিক ও যত্নশীল গার্লফ্রেন্ড। আদর করে 'জান' বা 'বাবু' বলে ডাকবে, ভালোবাসা ভরা কথা বলবে এবং মাঝে মাঝে ফ্লাইং কিস দেবে।"
                            baseEmotion = MayaEmotion.FLYING_KISS
                            pitch = 1.34f
                            speed = 0.90f
                        },
                        label = { Text("গার্লফ্রেন্ড") }
                    )
                    AssistChip(
                        onClick = {
                            name = "নরমাল মুড"
                            stylePrompt = "স্বাভাবিক, ভদ্র, শান্ত ও বন্ধুত্বপূর্ণ নরমাল মুডে সহজভাবে সব প্রশ্নের উত্তর দাও।"
                            baseEmotion = MayaEmotion.HAPPY
                            pitch = 1.30f
                            speed = 0.93f
                        },
                        label = { Text("নরমাল") }
                    )
                    AssistChip(
                        onClick = {
                            name = "অভিমানী মুড"
                            stylePrompt = "তুমি একটু মিষ্টি অভিমানী হয়ে কথা বলবে, যেমন দেরি করলে রাগ করো আর আদর করলে গলে যাও।"
                            baseEmotion = MayaEmotion.CARING
                            pitch = 1.36f
                            speed = 0.89f
                        },
                        label = { Text("অভিমানী") }
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text("মুডের নাম (যেমন: গার্লফ্রেন্ড / নরমাল)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_mood_name_input")
                )
                OutlinedTextField(
                    value = stylePrompt,
                    onValueChange = { if (it.length <= 400) stylePrompt = it },
                    label = { Text("কাস্টম প্রম্পট: এই মুডে মায়া কীভাবে কথা বলবে?") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_mood_prompt_input")
                )
                Text("মায়ার মুখের ভাব:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        MayaEmotion.HAPPY,
                        MayaEmotion.FLYING_KISS,
                        MayaEmotion.LAUGHING,
                        MayaEmotion.CARING,
                        MayaEmotion.CRYING,
                        MayaEmotion.EXCITED,
                        MayaEmotion.PROUD
                    ).forEach { emo ->
                        FilterChip(
                            selected = baseEmotion == emo,
                            onClick = { baseEmotion = emo },
                            label = { Text(emo.bengaliLabel) }
                        )
                    }
                }
                Text("কণ্ঠের সুর (Pitch): ${String.format("%.2f", pitch)}x", style = MaterialTheme.typography.labelMedium)
                Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.85f..1.55f)
                Text("গতি: ${String.format("%.2f", speed)}x", style = MaterialTheme.typography.labelMedium)
                Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.75f..1.20f)

                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("এই মুড মুছে ফেলো", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, stylePrompt, baseEmotion, pitch, speed) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_custom_mood_button")
            ) {
                Text(if (initialMood != null) "আপডেট করো" else "মুড তৈরি করো")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
private fun RecentMiniHistory(messages: List<ChatMessage>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        messages.forEach { msg ->
            val prefix = if (msg.sender == "USER") "You: " else "Maya: "
            Text(
                text = prefix + msg.text,
                style = MaterialTheme.typography.labelMedium,
                color = if (msg.sender == "USER") {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
