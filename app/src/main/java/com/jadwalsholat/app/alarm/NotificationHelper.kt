package com.jadwalsholat.app.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.jadwalsholat.app.MainActivity
import com.jadwalsholat.app.R

object NotificationHelper {
    const val CHANNEL_EXACT = "prayer_exact_channel"
    const val CHANNEL_PRE = "prayer_pre_channel"
    const val NOTIF_ID_ALARM = 4001

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val exactChannel = NotificationChannel(
            CHANNEL_EXACT,
            "Pengingat Waktu Sholat",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi prioritas tinggi saat waktu sholat tiba"
            setSound(null, null)
            enableVibration(true)
        }

        val preChannel = NotificationChannel(
            CHANNEL_PRE,
            "Pengingat Sebelum Sholat",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alarm pengingat beberapa menit sebelum waktu adzan"
            setSound(null, null)
            enableVibration(true)
        }

        nm.createNotificationChannel(exactChannel)
        nm.createNotificationChannel(preChannel)
    }

    fun buildAlarmNotification(
        context: Context,
        title: String,
        message: String,
        isPreAlarm: Boolean
    ): Notification {
        ensureChannels(context)
        val channelId = if (isPreAlarm) CHANNEL_PRE else CHANNEL_EXACT

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getBroadcast(
            context,
            101,
            Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_STOP_ALARM
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            102,
            Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_SNOOZE_ALARM
                putExtra(PrayerAlarmReceiver.EXTRA_TITLE, title)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_mosque)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openAppIntent)
            .addAction(0, "Matikan", stopIntent)
            .addAction(0, "Snooze 5 Mnt", snoozeIntent)
            .build()
    }
}
