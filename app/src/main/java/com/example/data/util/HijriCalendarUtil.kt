package com.example.data.util

import com.example.data.model.HijriDate
import java.util.Calendar
import kotlin.math.floor

/**
 * Offline Hijri calendar converter (tabular Kuwaiti algorithm) with manual moon-sighting offset.
 */
object HijriCalendarUtil {

    private val HIJRI_MONTHS_AR = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val WEEKDAYS_AR = mapOf(
        Calendar.SATURDAY to "السبت",
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الاثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة"
    )

    fun toHijri(
        calendar: Calendar = Calendar.getInstance(),
        manualOffsetDays: Int = 0
    ): HijriDate {
        val adjusted = (calendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, manualOffsetDays)
        }

        val day = adjusted.get(Calendar.DAY_OF_MONTH)
        val month = adjusted.get(Calendar.MONTH) + 1
        val year = adjusted.get(Calendar.YEAR)

        val jd = gregorianToJd(year, month, day)
        val l = jd - 1948440 + 10632
        val n = floor((l - 1) / 10631.0).toInt()
        val l1 = l - 10631 * n + 354
        val j = (floor((10985 - l1) / 5316.0).toInt()) * (floor((50 * l1) / 17719.0).toInt()) +
            (floor(l1 / 5670.0).toInt()) * (floor((43 * l1) / 15238.0).toInt())
        val l2 = l1 - (floor((30 - j) / 15.0).toInt()) * (floor((17719 * j) / 50.0).toInt()) -
            (floor(j / 16.0).toInt()) * (floor((15238 * j) / 43.0).toInt()) + 29

        val hMonth = floor((24 * l2) / 709.0).toInt().coerceIn(1, 12)
        val hDay = (l2 - floor((709 * hMonth) / 24.0).toInt()).coerceIn(1, 30)
        val hYear = 30 * n + j - 30

        val weekday = WEEKDAYS_AR[calendar.get(Calendar.DAY_OF_WEEK)] ?: ""

        return HijriDate(
            day = hDay,
            month = hMonth,
            year = hYear,
            monthNameAr = HIJRI_MONTHS_AR[hMonth - 1],
            dayOfWeekAr = weekday
        )
    }

    fun isFriday(calendar: Calendar = Calendar.getInstance()): Boolean =
        calendar.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

    fun isMondayOrThursday(calendar: Calendar = Calendar.getInstance()): Boolean {
        val d = calendar.get(Calendar.DAY_OF_WEEK)
        return d == Calendar.MONDAY || d == Calendar.THURSDAY
    }

    private fun gregorianToJd(year: Int, month: Int, day: Int): Int {
        var y = year
        var m = month
        if (m < 3) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return (floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524).toInt()
    }
}
