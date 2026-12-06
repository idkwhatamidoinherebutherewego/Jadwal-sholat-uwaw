package com.jadwalsholat.app.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jadwalsholat.app.alarm.AdzanPlayerService
import com.jadwalsholat.app.alarm.PrayerAlarmScheduler
import com.jadwalsholat.app.data.AppSettings
import com.jadwalsholat.app.data.CalcMethodOption
import com.jadwalsholat.app.data.DarkModePref
import com.jadwalsholat.app.data.MadhabOption
import com.jadwalsholat.app.data.PrayerAlarmConfig
import com.jadwalsholat.app.data.PrayerType
import com.jadwalsholat.app.data.SettingsRepository
import com.jadwalsholat.app.location.LocationHelper
import com.jadwalsholat.app.prayer.DailyPrayerSchedule
import com.jadwalsholat.app.prayer.PrayerScheduleItem
import com.jadwalsholat.app.prayer.PrayerTimeCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val todaySchedule: DailyPrayerSchedule = PrayerTimeCalculator.calculateForDate(LocalDate.now(), AppSettings()),
    val nextPrayer: PrayerScheduleItem? = null,
    val activePrayerType: PrayerType? = null,
    val countdownText: String = "00:00:00",
    val isRefreshingLocation: Boolean = false,
    val statusMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = SettingsRepository(application)
    private val nowMillisFlow = MutableStateFlow(System.currentTimeMillis())
    private val refreshingFlow = MutableStateFlow(false)
    private val statusMsgFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MainUiState> = combine(
        repo.settingsFlow,
        nowMillisFlow,
        refreshingFlow,
        statusMsgFlow
    ) { settings, nowMs, isRefreshing, msg ->
        val todayDate = LocalDate.now()
        val today = PrayerTimeCalculator.calculateForDate(todayDate, settings)
        val tomorrow = PrayerTimeCalculator.calculateForDate(todayDate.plusDays(1), settings)
        val next = today.items.firstOrNull { it.timeMillis > nowMs } ?: tomorrow.items.firstOrNull()
        val active = today.items.lastOrNull { it.timeMillis <= nowMs }?.type

        val diffSec = if (next != null) ((next.timeMillis - nowMs).coerceAtLeast(0L) / 1000L) else 0L
        val h = diffSec / 3600
        val m = (diffSec % 3600) / 60
        val s = diffSec % 60
        val countdown = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)

        MainUiState(settings, today, next, active, countdown, isRefreshing, msg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                nowMillisFlow.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
        viewModelScope.launch {
            repo.settingsFlow.collect { latest ->
                PrayerAlarmScheduler.scheduleAll(getApplication(), latest)
            }
        }
    }

    fun refreshLocation() {
        if (refreshingFlow.value) return
        viewModelScope.launch {
            refreshingFlow.value = true
            try {
                val app = getApplication<Application>()
                if (!LocationHelper.hasLocationPermission(app)) {
                    statusMsgFlow.value = "Izin lokasi belum aktif. Aktifkan di Pengaturan."
                    return@launch
                }
                val detected = LocationHelper.fetchCurrentLocation(app)
                if (detected != null) {
                    repo.updateLocation(detected.latitude, detected.longitude, detected.displayName)
                    statusMsgFlow.value = "Lokasi diperbarui: ${detected.displayName}"
                } else {
                    statusMsgFlow.value = "GPS belum mendapat sinyal. Pastikan GPS HP aktif."
                }
            } finally {
                refreshingFlow.value = false
            }
        }
    }

    fun updatePrayerConfig(type: PrayerType, config: PrayerAlarmConfig) {
        viewModelScope.launch { repo.updatePrayerConfig(type, config) }
    }

    fun updateCalcMethod(method: CalcMethodOption) {
        viewModelScope.launch { repo.updateCalcMethod(method) }
    }

    fun updateMadhab(madhab: MadhabOption) {
        viewModelScope.launch { repo.updateMadhab(madhab) }
    }

    fun updateCustomAudio(uri: String?, name: String?) {
        viewModelScope.launch {
            repo.updateCustomAudio(uri, name)
            statusMsgFlow.value = if (uri == null) "Suara direset ke default sistem" else "Audio dipilih: ${name ?: "File Kustom"}"
        }
    }

    fun updateDarkMode(pref: DarkModePref) {
        viewModelScope.launch { repo.updateDarkMode(pref) }
    }

    fun testAlarmNow() {
        val app = getApplication<Application>()
        val intent = Intent(app, AdzanPlayerService::class.java).apply {
            action = AdzanPlayerService.ACTION_PLAY
            putExtra(AdzanPlayerService.EXTRA_TITLE, "Uji Alarm Adzan")
            putExtra(AdzanPlayerService.EXTRA_MESSAGE, "Tekan Matikan atau Snooze pada notifikasi")
            putExtra(AdzanPlayerService.EXTRA_IS_PRE, false)
        }
        ContextCompat.startForegroundService(app, intent)
    }

    fun clearStatusMessage() {
        statusMsgFlow.value = null
    }
}
