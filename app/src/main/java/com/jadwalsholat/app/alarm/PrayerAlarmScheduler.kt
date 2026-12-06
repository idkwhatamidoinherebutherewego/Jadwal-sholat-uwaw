package com.jadwalsholat.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.jadwalsholat.app.data.AppSettings
import com.jadwalsholat.app.data.PrayerType
import com.jadwalsholat.app.prayer.PrayerTimeCalculator
import java.time.LocalDate

object PrayerAlarmScheduler {

    private const val SNOOZE_REQUEST_CODE = 999

    fun scheduleAll(context: Context, settings: AppSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelAll(context, alarmManager)

        val now = System.currentTimeMillis()
        val today = PrayerTimeCalculator.calculateForDate(LocalDate.now(), settings)
        val tomorrow = PrayerTimeCalculator.calculateForDate(LocalDate.now().plusDays(1), settings)
        val combined = today.items + tomorrow.items

        PrayerType.entries.forEach { type ->
            val cfg = settings.prayerConfigs[type] ?: return@forEach

            if (cfg.exactEnabled) {
                val nextExact = combined.firstOrNull {
                    it.type == type && it.timeMillis > now + 2000L
                }
                if (nextExact != null) {
                    val pi = buildTriggerPendingIntent(
                        context = context,
                        requestCode = type.ordinal * 10 + 1,
                        title = "Waktu ${type.displayName} Telah Tiba",
                        message = "Lokasi: ${settings.locationName} (${nextExact.formattedTime})",
                        isPreAlarm = false
                    )
                    scheduleExactSafe(alarmManager, nextExact.timeMillis, pi)
                }
            }

            if (cfg.preEnabled && cfg.preMinutes > 0) {
                val offsetMs = cfg.preMinutes * 60_000L
                val nextPre = combined.firstOrNull {
                    it.type == type && (it.timeMillis - offsetMs) > now + 2000L
                }
                if (nextPre != null) {
                    val triggerAt = nextPre.timeMillis - offsetMs
                    val pi = buildTriggerPendingIntent(
                        context = context,
                        requestCode = type.ordinal * 10 + 2,
                        title = "${cfg.preMinutes} Menit Menuju ${type.displayName}",
                        message = "Bersiap sholat ${type.displayName} pukul ${nextPre.formattedTime}",
                        isPreAlarm = true
                    )
                    scheduleExactSafe(alarmManager, triggerAt, pi)
                }
            }
        }
    }

    fun scheduleSnooze(context: Context, title: String, minutes: Int = 5) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val pi = buildTriggerPendingIntent(
            context = context,
            requestCode = SNOOZE_REQUEST_CODE,
            title = "Pengingat Ulang: $title",
            message = "Alarm snooze ($minutes menit)",
            isPreAlarm = true
        )
        scheduleExactSafe(alarmManager, triggerAt, pi)
    }

    private fun cancelAll(context: Context, alarmManager: AlarmManager) {
        PrayerType.entries.forEach { type ->
            listOf(type.ordinal * 10 + 1, type.ordinal * 10 + 2).forEach { code ->
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = PrayerAlarmReceiver.ACTION_TRIGGER_PRAYER
                }
                val pi = PendingIntent.getBroadcast(
                    context, code, intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) alarmManager.cancel(pi)
            }
        }
    }

    private fun buildTriggerPendingIntent(
        context: Context,
        requestCode: Int,
        title: String,
        message: String,
        isPreAlarm: Boolean
    ): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_TRIGGER_PRAYER
            putExtra(PrayerAlarmReceiver.EXTRA_TITLE, title)
            putExtra(PrayerAlarmReceiver.EXTRA_MESSAGE, message)
            putExtra(PrayerAlarmReceiver.EXTRA_IS_PRE, isPreAlarm)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleExactSafe(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }
}
