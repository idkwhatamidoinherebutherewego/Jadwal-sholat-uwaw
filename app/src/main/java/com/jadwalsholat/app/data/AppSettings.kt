package com.jadwalsholat.app.data

enum class PrayerType(
    val key: String,
    val displayName: String,
    val isFardhu: Boolean
) {
    FAJR("fajr", "Subuh", true),
    SUNRISE("sunrise", "Terbit (Syuruq)", false),
    DHUHR("dhuhr", "Dzuhur", true),
    ASR("asr", "Ashar", true),
    MAGHRIB("maghrib", "Maghrib", true),
    ISHA("isha", "Isya", true)
}

enum class CalcMethodOption(val label: String) {
    KEMENAG_MABIMS("Kemenag RI / MABIMS (20° / 18°)"),
    MWL("Muslim World League"),
    EGYPTIAN("Egyptian General Authority"),
    UMM_AL_QURA("Umm al-Qura (Makkah)"),
    KARACHI("Univ. Islamic Sciences, Karachi"),
    ISNA("ISNA (Amerika Utara)")
}

enum class MadhabOption(val label: String) {
    SHAFI("Syafi'i (Standar Indonesia)"),
    HANAFI("Hanafi")
}

enum class DarkModePref(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap")
}

data class PrayerAlarmConfig(
    val exactEnabled: Boolean,
    val preEnabled: Boolean = false,
    val preMinutes: Int = 10,
    val ihtiyatMinutes: Int = 0
)

data class AppSettings(
    val latitude: Double = -6.2088,
    val longitude: Double = 106.8456,
    val locationName: String = "Jakarta (Default)",
    val lastLocationUpdateMillis: Long = 0L,
    val calcMethod: CalcMethodOption = CalcMethodOption.KEMENAG_MABIMS,
    val madhab: MadhabOption = MadhabOption.SHAFI,
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val darkMode: DarkModePref = DarkModePref.SYSTEM,
    val prayerConfigs: Map<PrayerType, PrayerAlarmConfig> = defaultPrayerConfigs()
) {
    companion object {
        fun defaultPrayerConfigs(): Map<PrayerType, PrayerAlarmConfig> =
            PrayerType.entries.associateWith { type ->
                PrayerAlarmConfig(exactEnabled = type.isFardhu)
            }
    }
}
