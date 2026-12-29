package com.example.data.util

import com.example.data.model.CalculationMethod
import com.example.data.model.DailyPrayerTimes
import com.example.data.model.NextPrayerInfo
import com.example.data.model.PrayerName
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline astronomical prayer time & Qibla calculator based on standard solar equations.
 */
object PrayerTimeCalculator {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206

    fun calculate(
        latitude: Double,
        longitude: Double,
        timezoneHours: Double,
        method: CalculationMethod,
        calendar: Calendar = Calendar.getInstance()
    ): DailyPrayerTimes {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        var fajr = 5.0 / 24.0
        var sunrise = 6.0 / 24.0
        var dhuhr = 12.0 / 24.0
        var asr = 15.0 / 24.0
        var maghrib = 18.0 / 24.0
        var isha = 19.5 / 24.0

        // Single refined iteration converges to sub-minute accuracy
        repeat(2) {
            dhuhr = midDay(jd + dhuhr)
            sunrise = sunAngleTime(jd + sunrise, latitude, 0.833, ccw = true)
            maghrib = sunAngleTime(jd + maghrib, latitude, 0.833, ccw = false)
            fajr = sunAngleTime(jd + fajr, latitude, method.fajrAngle, ccw = true)
            asr = asrTime(jd + asr, latitude, shadowFactor = 1.0) // Shafi'i / Jumhur
            isha = if (method.ishaMinutesAfterMaghrib == null) {
                sunAngleTime(jd + isha, latitude, method.ishaAngle, ccw = false)
            } else {
                maghrib + method.ishaMinutesAfterMaghrib / (60.0 * 24.0)
            }
        }

        val tzOffsetHours = timezoneHours - longitude / 15.0
        fun toMinutes(dayFraction: Double): Int {
            val hours = dayFraction * 24.0 + tzOffsetHours
            val norm = ((hours % 24.0) + 24.0) % 24.0
            return (norm * 60.0).roundToInt() % 1440
        }

        val fajrMin = toMinutes(fajr)
        val sunriseMin = toMinutes(sunrise)
        val dhuhrMin = toMinutes(dhuhr) + 1 // gentle safety margin after zenith
        val asrMin = toMinutes(asr)
        val maghribMin = toMinutes(maghrib)
        val ishaMin = if (method.ishaMinutesAfterMaghrib != null) {
            (maghribMin + method.ishaMinutesAfterMaghrib) % 1440
        } else {
            toMinutes(isha)
        }

        return DailyPrayerTimes(
            fajrMinutes = fajrMin,
            sunriseMinutes = sunriseMin,
            dhuhrMinutes = dhuhrMin,
            asrMinutes = asrMin,
            maghribMinutes = maghribMin,
            ishaMinutes = ishaMin,
            imsakMinutes = ((fajrMin - 10) + 1440) % 1440
        )
    }

    fun getNextPrayer(
        times: DailyPrayerTimes,
        nowCalendar: Calendar = Calendar.getInstance()
    ): NextPrayerInfo {
        val nowSeconds = nowCalendar.get(Calendar.HOUR_OF_DAY) * 3600L +
            nowCalendar.get(Calendar.MINUTE) * 60L +
            nowCalendar.get(Calendar.SECOND)

        val ordered = listOf(
            PrayerName.FAJR,
            PrayerName.SUNRISE,
            PrayerName.DHUHR,
            PrayerName.ASR,
            PrayerName.MAGHRIB,
            PrayerName.ISHA
        )

        for (p in ordered) {
            val pSec = times.minutesFor(p) * 60L
            if (pSec > nowSeconds) {
                return NextPrayerInfo(
                    name = p,
                    timeFormatted = times.formatTime(times.minutesFor(p)),
                    remainingSeconds = pSec - nowSeconds,
                    isNextDay = false
                )
            }
        }

        val tomorrowFajrSec = (1440L + times.fajrMinutes) * 60L
        return NextPrayerInfo(
            name = PrayerName.FAJR,
            timeFormatted = times.formatTime(times.fajrMinutes),
            remainingSeconds = tomorrowFajrSec - nowSeconds,
            isNextDay = true
        )
    }

    fun isBetweenMaghribAndFajr(
        times: DailyPrayerTimes,
        nowCalendar: Calendar = Calendar.getInstance()
    ): Boolean {
        val nowMin = nowCalendar.get(Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(Calendar.MINUTE)
        return nowMin >= times.maghribMinutes || nowMin < times.fajrMinutes
    }

    /**
     * Great-circle initial bearing from (lat, lng) to the Kaaba in Makkah, degrees [0, 360).
     */
    fun calculateQiblaDirection(latitude: Double, longitude: Double): Double {
        val lat1 = toRad(latitude)
        val lat2 = toRad(KAABA_LAT)
        val dLng = toRad(KAABA_LNG - longitude)

        val y = sin(dLng)
        val x = cos(lat1) * tan(lat2) - sin(lat1) * cos(dLng)
        val bearing = toDeg(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(toRad(g)) + 0.020 * sin(toRad(2 * g)))
        val e = 23.439 - 0.00000036 * d

        val ra = toDeg(atan2(cos(toRad(e)) * sin(toRad(l)), cos(toRad(l)))) / 15.0
        val decl = toDeg(asin(sin(toRad(e)) * sin(toRad(l))))
        val eqt = q / 15.0 - fixHour(ra)
        return decl to eqt
    }

    private fun midDay(jd: Double): Double {
        val (_, eqt) = sunPosition(jd)
        return fixHour(12.0 - eqt) / 24.0
    }

    private fun sunAngleTime(jd: Double, lat: Double, angle: Double, ccw: Boolean): Double {
        val (decl, _) = sunPosition(jd)
        val noon = midDay(jd) * 24.0
        val numerator = -sin(toRad(angle)) - sin(toRad(decl)) * sin(toRad(lat))
        val denominator = cos(toRad(decl)) * cos(toRad(lat))
        val ratio = (numerator / denominator).coerceIn(-1.0, 1.0)
        val t = toDeg(acos(ratio)) / 15.0
        return (if (ccw) noon - t else noon + t) / 24.0
    }

    private fun asrTime(jd: Double, lat: Double, shadowFactor: Double): Double {
        val (decl, _) = sunPosition(jd)
        val angle = -toDeg(atan(1.0 / (shadowFactor + tan(toRad(abs(lat - decl))))))
        return sunAngleTime(jd, lat, angle, ccw = false)
    }

    private fun toRad(deg: Double): Double = deg * PI / 180.0
    private fun toDeg(rad: Double): Double = rad * 180.0 / PI
    private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
    private fun fixHour(h: Double): Double = ((h % 24.0) + 24.0) % 24.0
}
