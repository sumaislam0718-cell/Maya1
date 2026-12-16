package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PhoneActionType
import com.example.ui.MayaViewModel
import com.example.ui.StreamState
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.DeepCosmicNavy
import com.example.ui.theme.MidnightVoid

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneHubScreen(
    viewModel: MayaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val motion by viewModel.motionSnapshot.collectAsStateWithLifecycle()
    val battery by viewModel.batteryStatus.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val actionBanner by viewModel.lastActionBanner.collectAsStateWithLifecycle()
    val dailyStepGoal by viewModel.dailyStepGoal.collectAsStateWithLifecycle()
    val morningReminderEnabled by viewModel.morningReminderEnabled.collectAsStateWithLifecycle()
    val waterReminderEnabled by viewModel.waterReminderEnabled.collectAsStateWithLifecycle()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var volumeSlider by remember {
        mutableFloatStateOf(viewModel.phoneController.getCurrentMediaVolumePercent().toFloat())
    }
    val profile = (profileState as? StreamState.Success)?.data
    val totalSteps = (profile?.totalStepsToday ?: 0L) + motion.sessionSteps
    val stepProgress = (totalSteps.toFloat() / dailyStepGoal.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightVoid, DeepCosmicNavy)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Phone Control Hub",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Ask Maya by voice or tap any hardware control below.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (actionBanner != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp),
                    onClick = { viewModel.clearBanners() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = actionBanner.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Live Sensor & Battery Telemetry Card + Step Goal
            Surface(
                color = CosmicSurfaceElevated,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsWalk,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${motion.motionState.label} (${motion.motionState.bengaliHint})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "আজকের হাঁটা: $totalSteps / $dailyStepGoal কদম",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = CosmicSurface,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BatteryChargingFull,
                                    contentDescription = "Battery",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${battery.first}%",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { stepProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "দৈনিক লক্ষ্য সেট করো:",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.updateDailyStepGoal(dailyStepGoal - 500L) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "লক্ষ্য কমাও")
                            }
                            Text("$dailyStepGoal", style = MaterialTheme.typography.labelLarge)
                            IconButton(onClick = { viewModel.updateDailyStepGoal(dailyStepGoal + 500L) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "লক্ষ্য বাড়াও")
                            }
                        }
                    }
                }
            }

            // Proactive Morning & Water Notification Reminders Card
            Surface(
                color = CosmicSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("মায়ার দৈনিক যত্ন ও রিমাইন্ডার", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("সকাল ৮:৩০ শুভেচ্ছা", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "প্রতিদিন সকালে মায়া খোঁজ নেবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = morningReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) ensureNotificationPermission()
                                viewModel.toggleMorningReminder(enabled)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("পানি খাওয়ার রিমাইন্ডার", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "প্রতি ২ ঘণ্টায় মনে করিয়ে দেবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = waterReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) ensureNotificationPermission()
                                viewModel.toggleWaterReminder(enabled)
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            ensureNotificationPermission()
                            viewModel.testNotificationNow()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("টেস্ট নোটিফিকেশন পাঠাও")
                    }
                }
            }

            // Media Volume Control
            Surface(
                color = CosmicSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Media Volume: ${volumeSlider.toInt()}%",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Slider(
                        value = volumeSlider,
                        onValueChange = {
                            volumeSlider = it
                            viewModel.phoneController.setMediaVolumePercent(it.toInt())
                        },
                        valueRange = 0f..100f
                    )
                }
            }

            // Quick Phone Controls Grid (2 columns)
            val controls = listOf(
                ControlTile(
                    title = if (isTorchOn) "Flashlight ON" else "Flashlight OFF",
                    icon = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    active = isTorchOn,
                    tag = "hub_flashlight"
                ) {
                    viewModel.executeManualPhoneAction(
                        if (isTorchOn) PhoneActionType.FLASHLIGHT_OFF else PhoneActionType.FLASHLIGHT_ON
                    )
                },
                ControlTile("Wi-Fi & Internet", Icons.Rounded.Wifi, false, "hub_wifi") {
                    viewModel.executeManualPhoneAction(PhoneActionType.OPEN_WIFI_SETTINGS)
                },
                ControlTile("Bluetooth", Icons.Rounded.Bluetooth, false, "hub_bluetooth") {
                    viewModel.executeManualPhoneAction(PhoneActionType.OPEN_BLUETOOTH_SETTINGS)
                },
                ControlTile("Display & Brightness", Icons.Rounded.Brightness6, false, "hub_display") {
                    viewModel.executeManualPhoneAction(PhoneActionType.OPEN_DISPLAY_SETTINGS)
                },
                ControlTile("Set Alarm (7:00)", Icons.Rounded.Alarm, false, "hub_alarm") {
                    viewModel.executeManualPhoneAction(PhoneActionType.SET_ALARM, "07:00")
                },
                ControlTile("Phone Dialer", Icons.Rounded.Call, false, "hub_dialer") {
                    viewModel.executeManualPhoneAction(PhoneActionType.OPEN_DIAL, "")
                },
                ControlTile("Send SMS", Icons.Rounded.Sms, false, "hub_sms") {
                    viewModel.executeManualPhoneAction(PhoneActionType.SEND_SMS, "")
                },
                ControlTile("Play Music", Icons.Rounded.MusicNote, false, "hub_music") {
                    viewModel.executeManualPhoneAction(PhoneActionType.PLAY_MUSIC)
                },
                ControlTile("Google Search", Icons.Rounded.Search, false, "hub_search") {
                    viewModel.executeManualPhoneAction(PhoneActionType.WEB_SEARCH, "weather today")
                },
                ControlTile("WhatsApp / Share", Icons.AutoMirrored.Rounded.Send, false, "hub_whatsapp_share") {
                    viewModel.executeManualPhoneAction(
                        PhoneActionType.SHARE_WHATSAPP_OR_TEXT,
                        "হ্যালো! কেমন আছো? মায়ার পক্ষ থেকে শুভেচ্ছা।"
                    )
                }
            )

            controls.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { tile ->
                        Surface(
                            color = if (tile.active) MaterialTheme.colorScheme.primaryContainer else CosmicSurface,
                            shape = RoundedCornerShape(18.dp),
                            onClick = tile.onClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .testTag(tile.tag)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = if (tile.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = tile.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Installed Apps Launcher
            if (installedApps.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Installed Apps Maya Can Open",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    installedApps.forEach { app ->
                        AssistChip(
                            onClick = {
                                viewModel.executeManualPhoneAction(PhoneActionType.OPEN_APP, app.label)
                            },
                            label = { Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurface)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private data class ControlTile(
    val title: String,
    val icon: ImageVector,
    val active: Boolean,
    val tag: String,
    val onClick: () -> Unit
)
