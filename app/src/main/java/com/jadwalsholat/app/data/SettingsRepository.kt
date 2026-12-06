package com.jadwalsholat.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "jadwal_sholat_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LAT = doublePreferencesKey("latitude")
        val LON = doublePreferencesKey("longitude")
        val LOC_NAME = stringPreferencesKey("location_name")
        val LOC_UPDATED = longPreferencesKey("location_updated_ms")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val MADHAB = stringPreferencesKey("madhab")
        val AUDIO_URI = stringPreferencesKey("custom_audio_uri")
        val AUDIO_NAME = stringPreferencesKey("custom_audio_name")
        val DARK_MODE = stringPreferencesKey("dark_mode")

        fun exactKey(t: PrayerType) = booleanPreferencesKey("exact_${t.key}")
        fun preEnabledKey(t: PrayerType) = booleanPreferencesKey("pre_enabled_${t.key}")
        fun preMinutesKey(t: PrayerType) = intPreferencesKey("pre_min_${t.key}")
        fun ihtiyatKey(t: PrayerType) = intPreferencesKey("ihtiyat_${t.key}")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val configs = PrayerType.entries.associateWith { t ->
            PrayerAlarmConfig(
                exactEnabled = prefs[Keys.exactKey(t)] ?: t.isFardhu,
                preEnabled = prefs[Keys.preEnabledKey(t)] ?: false,
                preMinutes = prefs[Keys.preMinutesKey(t)] ?: 10,
                ihtiyatMinutes = prefs[Keys.ihtiyatKey(t)] ?: 0
            )
        }
        AppSettings(
            latitude = prefs[Keys.LAT] ?: -6.2088,
            longitude = prefs[Keys.LON] ?: 106.8456,
            locationName = prefs[Keys.LOC_NAME] ?: "Jakarta (Default)",
            lastLocationUpdateMillis = prefs[Keys.LOC_UPDATED] ?: 0L,
            calcMethod = prefs[Keys.CALC_METHOD]?.let {
                runCatching { CalcMethodOption.valueOf(it) }.getOrNull()
            } ?: CalcMethodOption.KEMENAG_MABIMS,
            madhab = prefs[Keys.MADHAB]?.let {
                runCatching { MadhabOption.valueOf(it) }.getOrNull()
            } ?: MadhabOption.SHAFI,
            customAudioUri = prefs[Keys.AUDIO_URI],
            customAudioName = prefs[Keys.AUDIO_NAME],
            darkMode = prefs[Keys.DARK_MODE]?.let {
                runCatching { DarkModePref.valueOf(it) }.getOrNull()
            } ?: DarkModePref.SYSTEM,
            prayerConfigs = configs
        )
    }

    suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

    suspend fun updateLocation(lat: Double, lon: Double, name: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAT] = lat
            prefs[Keys.LON] = lon
            prefs[Keys.LOC_NAME] = name
            prefs[Keys.LOC_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun updatePrayerConfig(type: PrayerType, config: PrayerAlarmConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.exactKey(type)] = config.exactEnabled
            prefs[Keys.preEnabledKey(type)] = config.preEnabled
            prefs[Keys.preMinutesKey(type)] = config.preMinutes
            prefs[Keys.ihtiyatKey(type)] = config.ihtiyatMinutes
        }
    }

    suspend fun updateCalcMethod(method: CalcMethodOption) {
        context.dataStore.edit { prefs -> prefs[Keys.CALC_METHOD] = method.name }
    }

    suspend fun updateMadhab(madhab: MadhabOption) {
        context.dataStore.edit { prefs -> prefs[Keys.MADHAB] = madhab.name }
    }

    suspend fun updateCustomAudio(uri: String?, name: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) {
                prefs.remove(Keys.AUDIO_URI)
                prefs.remove(Keys.AUDIO_NAME)
            } else {
                prefs[Keys.AUDIO_URI] = uri
                if (name != null) prefs[Keys.AUDIO_NAME] = name else prefs.remove(Keys.AUDIO_NAME)
            }
        }
    }

    suspend fun updateDarkMode(pref: DarkModePref) {
        context.dataStore.edit { prefs -> prefs[Keys.DARK_MODE] = pref.name }
    }
}
