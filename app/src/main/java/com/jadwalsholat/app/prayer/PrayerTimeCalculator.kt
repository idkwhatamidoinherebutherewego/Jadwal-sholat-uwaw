package com.jadwalsholat.app.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerAdjustments
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.jadwalsholat.app.data.AppSettings
import com.jadwalsholat.app.data.CalcMethodOption
import com.jadwalsholat.app.data.MadhabOption
import com.jadwalsholat.app.data.PrayerAlarmConfig
import com.jadwalsholat.app.data.PrayerType
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Date
import java.util.Locale

data class PrayerScheduleItem(
    val type: PrayerType,
    val timeMillis: Long,
    val formattedTime: String,
    val config: PrayerAlarmConfig
)

data class DailyPrayerSchedule(
    val date: LocalDate,
    val masehiDateText: String,
    val hijriDateText: String,
    val items: List<PrayerScheduleItem>
)

object PrayerTimeCalculator {

    private val HIJRI_MONTHS = listOf(
        "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
        "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
        "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
    )

    private val localeId = Locale("id", "ID")

    fun calculateForDate(date: LocalDate, settings: AppSettings): DailyPrayerSchedule {
        val javaDate = Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant())
        val dateComponents = DateComponents.from(javaDate)
        val coordinates = Coordinates(settings.latitude, settings.longitude)
        val params = buildParameters(settings)

        val times = PrayerTimes(coordinates, dateComponents, params)
        val timeFmt = SimpleDateFormat("HH:mm", localeId)

        val mapTimes = mapOf(
            PrayerType.FAJR to times.fajr.time,
            PrayerType.SUNRISE to times.sunrise.time,
            PrayerType.DHUHR to times.dhuhr.time,
            PrayerType.ASR to times.asr.time,
            PrayerType.MAGHRIB to times.maghrib.time,
            PrayerType.ISHA to times.isha.time
        )

        val items = PrayerType.entries.map { type ->
            val millis = mapTimes[type] ?: 0L
            val cfg = settings.prayerConfigs[type] ?: PrayerAlarmConfig(exactEnabled = type.isFardhu)
            PrayerScheduleItem(
                type = type,
                timeMillis = millis,
                formattedTime = timeFmt.format(Date(millis)),
                config = cfg
            )
        }

        return DailyPrayerSchedule(
            date = date,
            masehiDateText = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", localeId)),
            hijriDateText = formatHijri(date),
            items = items
        )
    }

    private fun buildParameters(settings: AppSettings): CalculationParameters {
        val params = when (settings.calcMethod) {
            CalcMethodOption.KEMENAG_MABIMS -> CalculationMethod.SINGAPORE.parameters.apply {
                fajrAngle = 20.0
                ishaAngle = 18.0
            }
            CalcMethodOption.MWL -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            CalcMethodOption.EGYPTIAN -> CalculationMethod.EGYPTIAN.parameters
            CalcMethodOption.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA.parameters
            CalcMethodOption.KARACHI -> CalculationMethod.KARACHI.parameters
            CalcMethodOption.ISNA -> CalculationMethod.NORTH_AMERICA.parameters
        }

        params.madhab = if (settings.madhab == MadhabOption.HANAFI) Madhab.HANAFI else Madhab.SHAFI

        val cfg = settings.prayerConfigs
        params.adjustments = PrayerAdjustments(
            cfg[PrayerType.FAJR]?.ihtiyatMinutes ?: 0,
            cfg[PrayerType.SUNRISE]?.ihtiyatMinutes ?: 0,
            cfg[PrayerType.DHUHR]?.ihtiyatMinutes ?: 0,
            cfg[PrayerType.ASR]?.ihtiyatMinutes ?: 0,
            cfg[PrayerType.MAGHRIB]?.ihtiyatMinutes ?: 0,
            cfg[PrayerType.ISHA]?.ihtiyatMinutes ?: 0
        )
        return params
    }

    private fun formatHijri(date: LocalDate): String {
        val hijrah = HijrahDate.from(date)
        val day = hijrah.get(ChronoField.DAY_OF_MONTH)
        val monthIdx = (hijrah.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)
        val year = hijrah.get(ChronoField.YEAR)
        return "$day ${HIJRI_MONTHS[monthIdx]} $year H"
    }
}
