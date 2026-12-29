package com.example.data.model

enum class ThemeMode(val labelAr: String, val subtitleAr: String) {
    DAY("الوضع النهاري", "خلفية كريمي هادئة مريحة للعين"),
    NIGHT("الوضع الليلي", "خلفية داكنة مريحة للقراءة ليلاً"),
    SYSTEM("حسب إعدادات الجهاز", "يتبدل تلقائياً مع نظام الهاتف"),
    MAGHRIB_FAJR("من المغرب للفجر", "ليلي تلقائياً بين المغرب والفجر")
}

enum class CalculationMethod(
    val labelAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    EGYPT("الهيئة المصرية العامة للمساحة", 19.5, 17.5),
    UMM_AL_QURA("أم القرى (مكة المكرمة)", 18.5, 0.0, 90),
    MWL("رابطة العالم الإسلامي", 18.0, 17.0),
    DUBAI("دائرة الشؤون الإسلامية بدبي", 18.2, 18.2),
    KUWAIT("وزارة الأوقاف بالكويت", 18.0, 17.5)
}

enum class AdhanSound(val labelAr: String, val descriptionAr: String) {
    MAKKAH("أذان الحرم المكي", "صوت رخيم مستوحى من روح الحرم المكي"),
    MADINAH("أذان المسجد النبوي", "نبرة هادئة ومميزة للمسجد النبوي"),
    CAIRO("الأذان المصري", "مقام هادئ بطابع مصري أصيل"),
    TAKBEER("تكبير وتنبيه لطيف", "نغمة قصيرة هادئة للتذكير"),
    SILENT("صامت (إشعار فقط)", "تنبيه مرئي بدون صوت")
}

enum class PrayerName(val labelAr: String, val isObligatory: Boolean = true) {
    FAJR("الفجر"),
    SUNRISE("الشروق", isObligatory = false),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء")
}

data class CityInfo(
    val id: String,
    val nameAr: String,
    val countryAr: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneHours: Double,
    val defaultMethod: CalculationMethod = CalculationMethod.EGYPT
)

data class DailyPrayerTimes(
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int,
    val imsakMinutes: Int = (fajrMinutes - 10).coerceAtLeast(0)
) {
    fun minutesFor(prayer: PrayerName): Int = when (prayer) {
        PrayerName.FAJR -> fajrMinutes
        PrayerName.SUNRISE -> sunriseMinutes
        PrayerName.DHUHR -> dhuhrMinutes
        PrayerName.ASR -> asrMinutes
        PrayerName.MAGHRIB -> maghribMinutes
        PrayerName.ISHA -> ishaMinutes
    }

    fun formatTime(minutes: Int): String {
        val norm = ((minutes % 1440) + 1440) % 1440
        val h24 = norm / 60
        val m = norm % 60
        val period = if (h24 < 12) "ص" else "م"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format("%d:%02d %s", h12, m, period)
    }
}

data class NextPrayerInfo(
    val name: PrayerName,
    val timeFormatted: String,
    val remainingSeconds: Long,
    val isNextDay: Boolean = false
) {
    val countdownFormatted: String
        get() {
            val s = remainingSeconds.coerceAtLeast(0)
            val h = s / 3600
            val m = (s % 3600) / 60
            val sec = s % 60
            return String.format("%02d:%02d:%02d", h, m, sec)
        }
}

data class HijriDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val monthNameAr: String,
    val dayOfWeekAr: String
) {
    val formatted: String get() = "$dayOfWeekAr $day $monthNameAr $year هـ"
    val isRamadan: Boolean get() = month == 9
    val isWhiteDay: Boolean get() = day in 13..15
}

data class SurahMeta(
    val number: Int,
    val nameAr: String,
    val ayahCount: Int,
    val revelationType: String, // مكية / مدنية
    val startPage: Int,
    val startJuz: Int,
    val globalStartAyah: Int
)

data class ReciterInfo(
    val id: String,
    val nameAr: String,
    val styleAr: String
)

enum class DhikrCategory(val titleAr: String, val shortAr: String) {
    MORNING("أذكار الصباح", "الصباح"),
    EVENING("أذكار المساء", "المساء"),
    SLEEP("أذكار النوم", "النوم"),
    WAKING("أذكار الاستيقاظ", "الاستيقاظ"),
    AFTER_PRAYER("أذكار بعد الصلاة", "بعد الصلاة"),
    SITUATIONS("أدعية المواقف", "المواقف"),
    RUQYAH("الرقية الشرعية", "الرقية")
}

data class DhikrItem(
    val id: String,
    val category: DhikrCategory,
    val titleAr: String,
    val text: String,
    val source: String,
    val virtue: String = "",
    val repeatCount: Int = 1,
    val situationTags: List<String> = emptyList()
)

data class HadithItem(
    val id: String,
    val category: String,
    val text: String,
    val narrator: String,
    val source: String
)

data class GuideStep(
    val stepNumber: Int,
    val titleAr: String,
    val descriptionAr: String,
    val source: String
)

data class FatwaAuthority(
    val nameAr: String,
    val countryAr: String,
    val url: String,
    val descriptionAr: String
)

data class TasbihPhrase(
    val id: String,
    val text: String,
    val virtue: String,
    val source: String,
    val defaultTarget: Int = 33
)

sealed class SearchResultItem {
    data class SurahResult(val surah: SurahMeta) : SearchResultItem()
    data class DhikrResult(val dhikr: DhikrItem) : SearchResultItem()
    data class HadithResult(val hadith: HadithItem) : SearchResultItem()
    data class GuideResult(val guideTitle: String, val step: GuideStep) : SearchResultItem()
}
