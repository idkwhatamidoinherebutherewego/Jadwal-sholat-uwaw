package com.jadwalsholat.app.worker

import android.content.Context
import android.location.Location
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jadwalsholat.app.alarm.PrayerAlarmScheduler
import com.jadwalsholat.app.data.SettingsRepository
import com.jadwalsholat.app.location.LocationHelper
import java.util.concurrent.TimeUnit

class PrayerSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = SettingsRepository(applicationContext)
        var settings = repo.getCurrentSettings()

        val detected = LocationHelper.fetchCurrentLocation(applicationContext)
        if (detected != null) {
            val results = FloatArray(1)
            Location.distanceBetween(
                settings.latitude, settings.longitude,
                detected.latitude, detected.longitude,
                results
            )
            if (results[0] > 3000f || settings.lastLocationUpdateMillis == 0L) {
                repo.updateLocation(detected.latitude, detected.longitude, detected.displayName)
                settings = repo.getCurrentSettings()
            }
        }

        PrayerAlarmScheduler.scheduleAll(applicationContext, settings)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "prayer_sync_periodic"

        fun enqueuePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<PrayerSyncWorker>(
                3, TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
