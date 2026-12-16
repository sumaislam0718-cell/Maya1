package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AmbientSoundType
import com.example.data.MayaAccessory
import com.example.data.MayaDressPalette
import com.example.data.MayaEmotion
import com.example.data.MayaHairStyle
import com.example.data.MayaLookConfig
import com.example.data.MayaSceneTheme
import com.example.data.WellnessSessionType
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.DeepCosmicNavy
import com.example.ui.theme.MidnightVoid

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LookCustomizerSheet(
    lookConfig: MayaLookConfig,
    onUpdateLook: (MayaLookConfig) -> Unit,
    onPickCustomPhoto: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCustomPhoto(uri)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("মায়ার সাজ, চুল ও আবহাওয়া", style = MaterialTheme.typography.headlineSmall)
            }

            Text("দৃশ্য ও আবহাওয়া", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MayaSceneTheme.entries.forEach { scene ->
                    FilterChip(
                        selected = lookConfig.sceneTheme == scene,
                        onClick = {
                            if (scene == MayaSceneTheme.CUSTOM_PHOTO) {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } else {
                                onUpdateLook(lookConfig.copy(sceneTheme = scene))
                            }
                        },
                        label = { Text(scene.label) }
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("গ্যালারি থেকে নিজের পছন্দের ব্যাকগ্রাউন্ড ছবি নাও")
            }

            Text("চুলের স্টাইল", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MayaHairStyle.entries.forEach { style ->
                    FilterChip(
                        selected = lookConfig.hairStyle == style,
                        onClick = { onUpdateLook(lookConfig.copy(hairStyle = style)) },
                        label = { Text(style.label) }
                    )
                }
            }

            Text("পোশাকের রঙ", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MayaDressPalette.entries.forEach { palette ->
                    FilterChip(
                        selected = lookConfig.dressPalette == palette,
                        onClick = { onUpdateLook(lookConfig.copy(dressPalette = palette)) },
                        label = { Text(palette.label) }
                    )
                }
            }

            Text("গহনা ও ক্লিপ", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MayaAccessory.entries.forEach { acc ->
                    FilterChip(
                        selected = lookConfig.accessory == acc,
                        onClick = { onUpdateLook(lookConfig.copy(accessory = acc)) },
                        label = { Text(acc.label) }
                    )
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("সম্পন্ন")
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WellnessBuddySheet(
    ambientSound: AmbientSoundType,
    wellnessSession: WellnessSessionType,
    remainingSeconds: Int,
    onToggleAmbientSound: (AmbientSoundType) -> Unit,
    onStartFocusPomodoro: () -> Unit,
    onStartSleepMeditation: () -> Unit,
    onStopSession: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timerText = String.format("%02d:%02d", mins, secs)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("রিল্যাক্স, ঘুম ও ফোকাস সাথী", style = MaterialTheme.typography.headlineSmall)
            }

            Text(
                text = "অফলাইন প্রশান্তির শব্দ (বৃষ্টি, রাতের প্রকৃতি, লফাই ও শ্বাস-প্রশ্বাস)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AmbientSoundType.entries.forEach { sound ->
                    FilterChip(
                        selected = ambientSound == sound,
                        onClick = { onToggleAmbientSound(sound) },
                        label = { Text(sound.label) }
                    )
                }
            }

            if (wellnessSession != WellnessSessionType.NONE) {
                Surface(
                    color = CosmicSurfaceElevated,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (wellnessSession == WellnessSessionType.FOCUS_POMODORO) {
                                "ফোকাস স্টাডি চলছে"
                            } else {
                                "ঘুম ও মেডিটেশন চলছে"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(onClick = onStopSession) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("টাইমার থামাও")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartFocusPomodoro,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("২৫মি ফোকাস")
                }
                OutlinedButton(
                    onClick = onStartSleepMeditation,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("১৫মি ঘুম মোড")
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("বন্ধ করো")
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
fun FullscreenVideoCallOverlay(
    companionName: String,
    emotion: MayaEmotion,
    emotionIntensity: Float,
    speechAmplitude: Float,
    isListening: Boolean,
    isThinking: Boolean,
    isLiveLoop: Boolean,
    tiltX: Float,
    tiltY: Float,
    isGoodUserMood: Boolean,
    flyingKissNonce: Int,
    lookConfig: MayaLookConfig,
    customBgBitmap: Bitmap?,
    liveCaption: String,
    isVisionEnabled: Boolean,
    isFacePresent: Boolean,
    isFaceRecognized: Boolean,
    onSnapshotCaptured: (Bitmap) -> Unit,
    onFacePresenceUpdated: (Boolean, String?, Boolean, Boolean) -> Unit,
    onAutoPresenceSnapshot: (Bitmap, String?, Boolean) -> Unit,
    onToggleLiveVoice: () -> Unit,
    onSendFlyingKiss: () -> Unit,
    onCloseVideoCall: () -> Unit
) {
    BackHandler { onCloseVideoCall() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightVoid, DeepCosmicNavy)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Maya3DAvatar(
            emotion = emotion,
            intensity = emotionIntensity,
            speechAmplitude = speechAmplitude,
            isListening = isListening,
            isThinking = isThinking,
            tiltX = tiltX,
            tiltY = tiltY,
            isGoodUserMood = isGoodUserMood,
            flyingKissNonce = flyingKissNonce,
            lookConfig = lookConfig,
            customBgBitmap = customBgBitmap,
            onAvatarTapped = onSendFlyingKiss,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 140.dp)
                .testTag("fullscreen_video_call_avatar")
        )

        Surface(
            color = CosmicSurface.copy(alpha = 0.85f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
                    text = "$companionName লাইভ কল • ${emotion.bengaliLabel}",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (isVisionEnabled) {
            CameraVisionPip(
                isFacePresent = isFacePresent,
                isFaceRecognized = isFaceRecognized,
                onSnapshotCaptured = onSnapshotCaptured,
                onFacePresenceUpdated = onFacePresenceUpdated,
                onAutoPresenceSnapshot = onAutoPresenceSnapshot,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = CosmicSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isThinking) "$companionName ভাবছে..." else liveCaption,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onSendFlyingKiss,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = "ফ্লাইং কিস পাঠাও")
                }

                FilledIconButton(
                    onClick = onToggleLiveVoice,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isLiveLoop || isListening) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = Color(0xFF070B19)
                    ),
                    shape = CircleShape,
                    modifier = Modifier.size(68.dp)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                        contentDescription = "কথা বলো",
                        modifier = Modifier.size(30.dp)
                    )
                }

                FilledIconButton(
                    onClick = onCloseVideoCall,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("end_video_call_button")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "ভিডিও কল বন্ধ করো")
                }
            }
        }
    }
}
