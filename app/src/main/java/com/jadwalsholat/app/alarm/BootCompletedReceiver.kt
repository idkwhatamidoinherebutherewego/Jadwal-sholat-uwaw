package com.jadwalsholat.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jadwalsholat.app.data.SettingsRepository
import com.jadwalsholat.app.worker.PrayerSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED
        )
        if (action !in validActions) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appCtx = context.applicationContext
                val settings = SettingsRepository(appCtx).getCurrentSettings()
                PrayerAlarmScheduler.scheduleAll(appCtx, settings)
                PrayerSyncWorker.enqueuePeriodic(appCtx)
            } finally {
                pending.finish()
            }
        }
    }
}
