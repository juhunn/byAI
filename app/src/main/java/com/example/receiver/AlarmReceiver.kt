package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.database.AlarmDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    companion object {
        const val CHANNEL_ID = "alarm_notification_channel"
        const val NOTIFICATION_ID_BASE = 2000
    }

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra("ALARM_ID", -1)
        val alarmLabel = intent.getStringExtra("ALARM_LABEL") ?: "알람"
        val hour = intent.getIntExtra("ALARM_HOUR", 0)
        val minute = intent.getIntExtra("ALARM_MINUTE", 0)

        Log.d("AlarmReceiver", "Alarm received for ID $alarmId, label: $alarmLabel at $hour:$minute")

        // Trigger vibration
        triggerVibration(context)

        // Show notification
        showNotification(context, alarmId, alarmLabel, hour, minute)

        // Update database if it is a single-use alarm
        if (alarmId != -1) {
            CoroutineScope(Dispatchers.IO).launch {
                val db = AlarmDatabase.getDatabase(context)
                val alarm = db.alarmDao().getAlarmById(alarmId)
                if (alarm != null && alarm.isOneTime) {
                    db.alarmDao().updateAlarm(alarm.copy(isEnabled = false))
                }
            }
        }
    }

    private fun showNotification(context: Context, alarmId: Int, label: String, hour: Int, minute: Int) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "알람 및 알림",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "알람 작동 시 화면에 나타나는 소리와 진동 알림입니다."
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Open application MainActivity, pointing to active alarm simulation screen!
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("TRIGGERED_ALARM_ID", alarmId)
            putExtra("TRIGGERED_ALARM_LABEL", label)
            putExtra("TRIGGERED_ALARM_TIME", String.format("%02d:%02d", hour, minute))
        }

        val pendingOpenIntent = PendingIntent.getActivity(
            context,
            alarmId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss intent
        val dismissIntent = Intent(context, DismissReceiver::class.java).apply {
            putExtra("NOTIFICATION_ID", NOTIFICATION_ID_BASE + alarmId)
        }
        val pendingDismissIntent = PendingIntent.getBroadcast(
            context,
            alarmId,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeString = String.format("%02d:%02d", hour, minute)
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("⏰ 알람: $timeString")
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingOpenIntent)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 500, 250, 500, 250, 500))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "알람 끄기", pendingDismissIntent)

        notificationManager.notify(NOTIFICATION_ID_BASE + alarmId, builder.build())
    }

    private fun triggerVibration(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val vibrator = vibratorManager?.defaultVibrator
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400), -1))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 400, 200, 400), -1)
            }
        } catch (e: Exception) {
            Log.e("AlarmReceiver", "Failed to vibrate", e)
        }
    }
}
