package com.example.data.verified

import com.example.data.model.CalculationMethod
import com.example.data.model.CityInfo

object CitiesData {
    val cities: List<CityInfo> = listOf(
        CityInfo("cairo", "القاهرة", "مصر", 30.0444, 31.2357, 2.0, CalculationMethod.EGYPT),
        CityInfo("alex", "الإسكندرية", "مصر", 31.2001, 29.9187, 2.0, CalculationMethod.EGYPT),
        CityInfo("makkah", "مكة المكرمة", "السعودية", 21.3891, 39.8579, 3.0, CalculationMethod.UMM_AL_QURA),
        CityInfo("madinah", "المدينة المنورة", "السعودية", 24.5247, 39.5692, 3.0, CalculationMethod.UMM_AL_QURA),
        CityInfo("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, 3.0, CalculationMethod.UMM_AL_QURA),
        CityInfo("jeddah", "جدة", "السعودية", 21.4858, 39.1925, 3.0, CalculationMethod.UMM_AL_QURA),
        CityInfo("dubai", "دبي", "الإمارات", 25.2048, 55.2708, 4.0, CalculationMethod.DUBAI),
        CityInfo("abudhabi", "أبوظبي", "الإمارات", 24.4539, 54.3773, 4.0, CalculationMethod.DUBAI),
        CityInfo("doha", "الدوحة", "قطر", 25.2854, 51.5310, 3.0, CalculationMethod.UMM_AL_QURA),
        CityInfo("kuwait", "الكويت", "الكويت", 29.3759, 47.9774, 3.0, CalculationMethod.KUWAIT),
        CityInfo("amman", "عمّان", "الأردن", 31.9454, 35.9284, 3.0, CalculationMethod.MWL),
        CityInfo("jerusalem", "القدس", "فلسطين", 31.7683, 35.2137, 2.0, CalculationMethod.MWL),
        CityInfo("beirut", "بيروت", "لبنان", 33.8938, 35.5018, 2.0, CalculationMethod.MWL),
        CityInfo("damascus", "دمشق", "سوريا", 33.5138, 36.2765, 3.0, CalculationMethod.MWL),
        CityInfo("baghdad", "بغداد", "العراق", 33.3152, 44.3661, 3.0, CalculationMethod.MWL),
        CityInfo("khartoum", "الخرطوم", "السودان", 15.5007, 32.5599, 2.0, CalculationMethod.EGYPT),
        CityInfo("tunis", "تونس", "تونس", 36.8065, 10.1815, 1.0, CalculationMethod.MWL),
        CityInfo("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, 1.0, CalculationMethod.MWL),
        CityInfo("rabat", "الرباط", "المغرب", 34.0209, -6.8416, 1.0, CalculationMethod.MWL),
        CityInfo("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, 3.0, CalculationMethod.MWL),
        CityInfo("london", "لندن", "المملكة المتحدة", 51.5074, -0.1278, 0.0, CalculationMethod.MWL)
    )

    val defaultCity: CityInfo = cities.first()

    fun findById(id: String): CityInfo = cities.find { it.id == id } ?: defaultCity

    fun findNearest(lat: Double, lng: Double): CityInfo =
        cities.minByOrNull { c ->
            val dLat = c.latitude - lat
            val dLng = c.longitude - lng
            dLat * dLat + dLng * dLng
        } ?: defaultCity
}
