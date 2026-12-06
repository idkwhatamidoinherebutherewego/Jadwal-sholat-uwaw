package com.jadwalsholat.app.alarm

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.jadwalsholat.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AdzanPlayerService : Service() {

    companion object {
        const val ACTION_PLAY = "com.jadwalsholat.app.PLAY_ADZAN"
        const val ACTION_STOP = "com.jadwalsholat.app.STOP_ADZAN"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_IS_PRE = "extra_is_pre"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private val autoStopHandler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "Waktu Sholat"
        val message = intent?.getStringExtra(EXTRA_MESSAGE) ?: "Saatnya menunaikan sholat"
        val isPre = intent?.getBooleanExtra(EXTRA_IS_PRE, false) ?: false

        val notification = NotificationHelper.buildAlarmNotification(this, title, message, isPre)
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NotificationHelper.NOTIF_ID_ALARM, notification, fgType)

        serviceScope.launch {
            val settings = runCatching { SettingsRepository(applicationContext).getCurrentSettings() }.getOrNull()
            startAudio(settings?.customAudioUri, isPre)
        }

        autoStopHandler.removeCallbacks(autoStopRunnable)
        autoStopHandler.postDelayed(autoStopRunnable, 180_000L)

        return START_NOT_STICKY
    }

    private fun startAudio(customUriStr: String?, isPreAlarm: Boolean) {
        releasePlayer()

        val defaultUri = if (isPreAlarm) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        val customUri = if (!isPreAlarm && !customUriStr.isNullOrBlank()) {
            runCatching { Uri.parse(customUriStr) }.getOrNull()
        } else {
            null
        }

        val playedCustom = customUri != null && tryPlayUri(customUri, loop = false)
        if (!playedCustom && defaultUri != null) {
            tryPlayUri(defaultUri, loop = true)
        }
    }

    private fun tryPlayUri(uri: Uri, loop: Boolean): Boolean {
        return runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = loop
                setOnCompletionListener {
                    if (!loop) stopSelf()
                }
                prepare()
                start()
            }
            mediaPlayer = player
            true
        }.getOrElse {
            releasePlayer()
            false
        }
    }

    private fun releasePlayer() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    override fun onDestroy() {
        autoStopHandler.removeCallbacks(autoStopRunnable)
        releasePlayer()
        serviceScope.cancel()
        super.onDestroy()
    }
}
