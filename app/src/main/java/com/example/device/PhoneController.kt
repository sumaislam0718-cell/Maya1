package com.example.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.data.PhoneActionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PHONE_TAG = "PhoneController"

data class PhoneExecutionResult(
    val success: Boolean,
    val summary: String
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

class PhoneController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    fun getBatteryStatus(): Pair<Int, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 85
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return pct to charging
    }

    fun getCurrentMediaVolumePercent(): Int {
        val am = audioManager ?: return 50
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return ((current * 100f) / max).toInt()
    }

    fun setMediaVolumePercent(percent: Int): PhoneExecutionResult {
        val am = audioManager ?: return PhoneExecutionResult(false, "Audio service unavailable")
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
        return PhoneExecutionResult(true, "Volume set to ${percent.coerceIn(0, 100)}%")
    }

    fun listInstalledUserApps(limit: Int = 18): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }
        return resolveInfos
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                InstalledAppInfo(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .take(limit)
            .toList()
    }

    fun execute(actionType: PhoneActionType, param: String): PhoneExecutionResult {
        return when (actionType) {
            PhoneActionType.NONE,
            PhoneActionType.SAVE_MEMORY,
            PhoneActionType.OPEN_CAMERA_CHECK,
            PhoneActionType.SANDBOX_WORK -> PhoneExecutionResult(true, "No external action needed")

            PhoneActionType.FLASHLIGHT_ON -> toggleTorch(true)
            PhoneActionType.FLASHLIGHT_OFF -> toggleTorch(false)

            PhoneActionType.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE, "Volume turned up")
            PhoneActionType.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER, "Volume turned down")
            PhoneActionType.VOLUME_MUTE -> adjustVolume(AudioManager.ADJUST_MUTE, "Media muted")

            PhoneActionType.OPEN_WIFI_SETTINGS -> launchSettings(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                else Settings.ACTION_WIFI_SETTINGS,
                "Opened Wi-Fi & Internet settings"
            )

            PhoneActionType.OPEN_BLUETOOTH_SETTINGS -> launchSettings(
                Settings.ACTION_BLUETOOTH_SETTINGS,
                "Opened Bluetooth settings"
            )

            PhoneActionType.OPEN_DISPLAY_SETTINGS -> launchSettings(
                Settings.ACTION_DISPLAY_SETTINGS,
                "Opened Display & Brightness settings"
            )

            PhoneActionType.SET_ALARM -> setAlarm(param)
            PhoneActionType.OPEN_DIAL -> openDialer(param)
            PhoneActionType.SEND_SMS -> openSms(param)
            PhoneActionType.WEB_SEARCH -> webSearch(param)
            PhoneActionType.PLAY_MUSIC -> openMusicPlayer()
            PhoneActionType.OPEN_APP -> launchAppByName(param)
            PhoneActionType.SHARE_WHATSAPP_OR_TEXT -> shareOrWhatsApp(param)
        }
    }

    fun toggleTorch(turnOn: Boolean): PhoneExecutionResult {
        return try {
            val cm = cameraManager ?: return PhoneExecutionResult(false, "Camera manager unavailable")
            val torchCameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (torchCameraId == null) {
                PhoneExecutionResult(false, "No flashlight hardware found on this device")
            } else {
                cm.setTorchMode(torchCameraId, turnOn)
                _isTorchOn.value = turnOn
                PhoneExecutionResult(true, if (turnOn) "Flashlight turned ON" else "Flashlight turned OFF")
            }
        } catch (e: Exception) {
            Log.e(PHONE_TAG, "Torch failed", e)
            PhoneExecutionResult(false, "Flashlight unavailable: ${e.localizedMessage}")
        }
    }

    private fun adjustVolume(direction: Int, successLabel: String): PhoneExecutionResult {
        return try {
            audioManager?.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            PhoneExecutionResult(true, successLabel)
        } catch (e: Exception) {
            PhoneExecutionResult(false, "Could not change volume: ${e.localizedMessage}")
        }
    }

    private fun launchSettings(action: String, label: String): PhoneExecutionResult {
        return try {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            PhoneExecutionResult(true, label)
        } catch (e: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                PhoneExecutionResult(true, "Opened Settings")
            } catch (ex: Exception) {
                PhoneExecutionResult(false, "Could not open settings: ${ex.localizedMessage}")
            }
        }
    }

    private fun setAlarm(param: String): PhoneExecutionResult {
        return try {
            val parts = param.trim().split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
            val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, "Maya Reminder")
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            PhoneExecutionResult(true, String.format("Alarm set for %02d:%02d", hour, minute))
        } catch (e: Exception) {
            PhoneExecutionResult(false, "No clock app available to set alarm")
        }
    }

    private fun openDialer(rawPhone: String): PhoneExecutionResult {
        return try {
            val digits = rawPhone.filter { it.isDigit() || it == '+' }
            val uri = if (digits.isNotEmpty()) Uri.parse("tel:$digits") else Uri.parse("tel:")
            val intent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            PhoneExecutionResult(true, if (digits.isNotEmpty()) "Opened dialer for $digits" else "Opened phone dialer")
        } catch (e: Exception) {
            PhoneExecutionResult(false, "Could not open dialer")
        }
    }

    private fun openSms(param: String): PhoneExecutionResult {
        return try {
            val parts = param.split("|", limit = 2)
            val phone = parts.getOrNull(0)?.filter { it.isDigit() || it == '+' }.orEmpty()
            val body = parts.getOrNull(1).orEmpty()
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
                if (body.isNotBlank()) putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            PhoneExecutionResult(true, "Opened messaging composer")
        } catch (e: Exception) {
            PhoneExecutionResult(false, "Could not open SMS app")
        }
    }

    private fun webSearch(query: String): PhoneExecutionResult {
        val cleanQuery = query.trim().ifBlank { "weather today" }
        return try {
            val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra("query", cleanQuery)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(searchIntent)
            PhoneExecutionResult(true, "Searching web for \"$cleanQuery\"")
        } catch (_: Exception) {
            try {
                val url = "https://www.google.com/search?q=${Uri.encode(cleanQuery)}"
                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(browserIntent)
                PhoneExecutionResult(true, "Opened search for \"$cleanQuery\"")
            } catch (e: Exception) {
                PhoneExecutionResult(false, "No browser available for search")
            }
        }
    }

    private fun openMusicPlayer(): PhoneExecutionResult {
        return try {
            @Suppress("DEPRECATION")
            val intent = Intent(MediaStore.INTENT_ACTION_MUSIC_PLAYER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            PhoneExecutionResult(true, "Opened music player")
        } catch (_: Exception) {
            launchAppByName("YouTube")
        }
    }

    fun launchAppByName(appName: String): PhoneExecutionResult {
        val target = appName.trim().lowercase()
        if (target.isEmpty()) return PhoneExecutionResult(false, "No app name specified")
        return try {
            val apps = listInstalledUserApps(limit = 100)
            val match = apps.firstOrNull { it.label.lowercase() == target }
                ?: apps.firstOrNull { it.label.lowercase().contains(target) }
                ?: apps.firstOrNull { it.packageName.lowercase().contains(target) }
            if (match != null) {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(match.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    return PhoneExecutionResult(true, "Opened ${match.label}")
                }
            }
            PhoneExecutionResult(false, "App \"$appName\" is not installed on this device")
        } catch (e: Exception) {
            PhoneExecutionResult(false, "Could not launch $appName")
        }
    }

    fun shareOrWhatsApp(message: String): PhoneExecutionResult {
        val cleanText = message.trim().ifBlank { "হ্যালো! মায়ার পক্ষ থেকে শুভেচ্ছা।" }
        return try {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_TEXT, cleanText)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val pm = context.packageManager
            if (waIntent.resolveActivity(pm) != null) {
                context.startActivity(waIntent)
                PhoneExecutionResult(true, "Opened WhatsApp with your drafted message")
            } else {
                val chooser = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, cleanText)
                    },
                    "মেসেজ পাঠাও"
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
                PhoneExecutionResult(true, "Opened share sheet with drafted message")
            }
        } catch (e: Exception) {
            PhoneExecutionResult(false, "Could not share message")
        }
    }
}
