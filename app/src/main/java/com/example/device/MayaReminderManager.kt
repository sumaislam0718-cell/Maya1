package com.example.device

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

private const val CHANNEL_ID = "maya_daily_care_channel"
private const val PREFS_REMINDER = "maya_reminder_prefs"

class MayaReminderManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_REMINDER, Context.MODE_PRIVATE)
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    init {
        ensureNotificationChannel()
    }

    fun isMorningCheckInEnabled(): Boolean = prefs.getBoolean("morning_enabled", false)
    fun isWaterReminderEnabled(): Boolean = prefs.getBoolean("water_enabled", false)

    fun setMorningCheckIn(enabled: Boolean) {
        prefs.edit().putBoolean("morning_enabled", enabled).apply()
        val pi = buildAlarmIntent(REQ_MORNING, "সকালের শুভেচ্ছা", "গুড মর্নিং বন্ধু! তোমার মায়া অপেক্ষা করছে, কেমন ঘুম হলো?")
        if (enabled) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 8)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pi
            )
        } else {
            alarmManager.cancel(pi)
        }
    }

    fun setWaterReminder(enabled: Boolean) {
        prefs.edit().putBoolean("water_enabled", enabled).apply()
        val pi = buildAlarmIntent(REQ_WATER, "পানি খাওয়ার সময় হয়েছে 💧", "অনেকক্ষণ কাজ করছো, একটু পানি খেয়ে নাও তো!")
        if (enabled) {
            val triggerAt = System.currentTimeMillis() + 2 * 60 * 60 * 1000L
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                2 * 60 * 60 * 1000L,
                pi
            )
        } else {
            alarmManager.cancel(pi)
        }
    }

    fun showImmediateReminder(title: String, body: String) {
        ensureNotificationChannel()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify((System.currentTimeMillis() % 10000).toInt(), notification)
    }

    private fun buildAlarmIntent(reqCode: Int, title: String, body: String): PendingIntent {
        val intent = Intent(context, MayaAlarmReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("body", body)
            putExtra("id", reqCode)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "মায়ার দৈনিক রিমাইন্ডার",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "সকালের শুভেচ্ছা, পানি খাওয়া ও বিশেষ দিনের রিমাইন্ডার"
            }
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val REQ_MORNING = 2101
        private const val REQ_WATER = 2102
    }
}

class MayaAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "মায়া ডাকছে!"
        val body = intent.getStringExtra("body") ?: "হ্যালো বন্ধু, একটু সময় করে মায়ার সাথে কথা বলো।"
        MayaReminderManager(context).showImmediateReminder(title, body)
    }
}
