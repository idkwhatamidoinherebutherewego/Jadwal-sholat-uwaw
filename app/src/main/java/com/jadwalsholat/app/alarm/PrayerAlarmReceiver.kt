package com.jadwalsholat.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.jadwalsholat.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TRIGGER_PRAYER = "com.jadwalsholat.app.TRIGGER_PRAYER"
        const val ACTION_STOP_ALARM = "com.jadwalsholat.app.RECEIVER_STOP"
        const val ACTION_SNOOZE_ALARM = "com.jadwalsholat.app.RECEIVER_SNOOZE"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_IS_PRE = "extra_is_pre"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TRIGGER_PRAYER -> {
                val serviceIntent = Intent(context, AdzanPlayerService::class.java).apply {
                    action = AdzanPlayerService.ACTION_PLAY
                    putExtra(AdzanPlayerService.EXTRA_TITLE, intent.getStringExtra(EXTRA_TITLE))
                    putExtra(AdzanPlayerService.EXTRA_MESSAGE, intent.getStringExtra(EXTRA_MESSAGE))
                    putExtra(AdzanPlayerService.EXTRA_IS_PRE, intent.getBooleanExtra(EXTRA_IS_PRE, false))
                }
                ContextCompat.startForegroundService(context, serviceIntent)

                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val settings = SettingsRepository(context.applicationContext).getCurrentSettings()
                        PrayerAlarmScheduler.scheduleAll(context.applicationContext, settings)
                    } finally {
                        pending.finish()
                    }
                }
            }

            ACTION_STOP_ALARM -> {
                context.stopService(Intent(context, AdzanPlayerService::class.java))
            }

            ACTION_SNOOZE_ALARM -> {
                context.stopService(Intent(context, AdzanPlayerService::class.java))
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Waktu Sholat"
                PrayerAlarmScheduler.scheduleSnooze(context.applicationContext, title, 5)
            }
        }
    }
}
