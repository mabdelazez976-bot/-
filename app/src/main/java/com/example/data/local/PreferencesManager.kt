package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AdhanSound
import com.example.data.model.CalculationMethod
import com.example.data.model.PrayerName
import com.example.data.model.ThemeMode
import com.example.data.verified.CitiesData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sakinaDataStore by preferencesDataStore(name = "sakina_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DAY,
    val fontScale: Float = 1.0f,
    val cityId: String = CitiesData.defaultCity.id,
    val customLat: Double? = null,
    val customLng: Double? = null,
    val customCityLabel: String? = null,
    val calculationMethod: CalculationMethod = CalculationMethod.EGYPT,
    val adhanSound: AdhanSound = AdhanSound.MAKKAH,
    val enabledPrayerAlerts: Set<PrayerName> = setOf(
        PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA
    ),
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val lastReadPage: Int = 1,
    val khatmaPagesDone: Int = 0,
    val khatmaDailyTarget: Int = 20,
    val selectedReciterId: String = "ar.alafasy",
    val totalTasbihCount: Int = 0,
    val remindKahfFriday: Boolean = true,
    val remindMonThuFasting: Boolean = true,
    val remindWhiteDays: Boolean = true,
    val hijriOffsetDays: Int = 0,
    val forceRamadanPreview: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val CITY_ID = stringPreferencesKey("city_id")
        val CUSTOM_LAT = doublePreferencesKey("custom_lat")
        val CUSTOM_LNG = doublePreferencesKey("custom_lng")
        val CUSTOM_CITY_LABEL = stringPreferencesKey("custom_city_label")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ADHAN_SOUND = stringPreferencesKey("adhan_sound")
        val ALERT_PREFIX = "alert_"
        val LAST_SURAH = intPreferencesKey("last_read_surah")
        val LAST_AYAH = intPreferencesKey("last_read_ayah")
        val LAST_PAGE = intPreferencesKey("last_read_page")
        val KHATMA_DONE = intPreferencesKey("khatma_pages_done")
        val KHATMA_TARGET = intPreferencesKey("khatma_daily_target")
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val TASBIH_TOTAL = intPreferencesKey("tasbih_total")
        val REMIND_KAHF = booleanPreferencesKey("remind_kahf")
        val REMIND_MON_THU = booleanPreferencesKey("remind_mon_thu")
        val REMIND_WHITE = booleanPreferencesKey("remind_white_days")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset")
        val RAMADAN_PREVIEW = booleanPreferencesKey("ramadan_preview")
    }

    val preferencesFlow: Flow<UserPreferences> = context.sakinaDataStore.data.map { p ->
        val enabledAlerts = PrayerName.entries.filter { prayer ->
            if (!prayer.isObligatory) false
            else p[booleanPreferencesKey("${Keys.ALERT_PREFIX}${prayer.name}")] ?: true
        }.toSet()

        UserPreferences(
            themeMode = p[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DAY,
            fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
            cityId = p[Keys.CITY_ID] ?: CitiesData.defaultCity.id,
            customLat = p[Keys.CUSTOM_LAT],
            customLng = p[Keys.CUSTOM_LNG],
            customCityLabel = p[Keys.CUSTOM_CITY_LABEL],
            calculationMethod = p[Keys.CALC_METHOD]?.let { runCatching { CalculationMethod.valueOf(it) }.getOrNull() }
                ?: CalculationMethod.EGYPT,
            adhanSound = p[Keys.ADHAN_SOUND]?.let { runCatching { AdhanSound.valueOf(it) }.getOrNull() }
                ?: AdhanSound.MAKKAH,
            enabledPrayerAlerts = enabledAlerts,
            lastReadSurah = p[Keys.LAST_SURAH] ?: 1,
            lastReadAyah = p[Keys.LAST_AYAH] ?: 1,
            lastReadPage = p[Keys.LAST_PAGE] ?: 1,
            khatmaPagesDone = p[Keys.KHATMA_DONE] ?: 0,
            khatmaDailyTarget = p[Keys.KHATMA_TARGET] ?: 20,
            selectedReciterId = p[Keys.RECITER_ID] ?: "ar.alafasy",
            totalTasbihCount = p[Keys.TASBIH_TOTAL] ?: 0,
            remindKahfFriday = p[Keys.REMIND_KAHF] ?: true,
            remindMonThuFasting = p[Keys.REMIND_MON_THU] ?: true,
            remindWhiteDays = p[Keys.REMIND_WHITE] ?: true,
            hijriOffsetDays = p[Keys.HIJRI_OFFSET] ?: 0,
            forceRamadanPreview = p[Keys.RAMADAN_PREVIEW] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sakinaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setFontScale(scale: Float) {
        context.sakinaDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.5f) }
    }

    suspend fun setCity(cityId: String) {
        val city = CitiesData.findById(cityId)
        context.sakinaDataStore.edit {
            it[Keys.CITY_ID] = city.id
            it[Keys.CALC_METHOD] = city.defaultMethod.name
            it.remove(Keys.CUSTOM_LAT)
            it.remove(Keys.CUSTOM_LNG)
            it.remove(Keys.CUSTOM_CITY_LABEL)
        }
    }

    suspend fun setCustomLocation(lat: Double, lng: Double, label: String) {
        context.sakinaDataStore.edit {
            it[Keys.CUSTOM_LAT] = lat
            it[Keys.CUSTOM_LNG] = lng
            it[Keys.CUSTOM_CITY_LABEL] = label
        }
    }

    suspend fun setCalculationMethod(method: CalculationMethod) {
        context.sakinaDataStore.edit { it[Keys.CALC_METHOD] = method.name }
    }

    suspend fun setAdhanSound(sound: AdhanSound) {
        context.sakinaDataStore.edit { it[Keys.ADHAN_SOUND] = sound.name }
    }

    suspend fun togglePrayerAlert(prayer: PrayerName, enabled: Boolean) {
        context.sakinaDataStore.edit {
            it[booleanPreferencesKey("${Keys.ALERT_PREFIX}${prayer.name}")] = enabled
        }
    }

    suspend fun setLastRead(surah: Int, ayah: Int, page: Int) {
        context.sakinaDataStore.edit {
            it[Keys.LAST_SURAH] = surah
            it[Keys.LAST_AYAH] = ayah
            it[Keys.LAST_PAGE] = page
        }
    }

    suspend fun setKhatmaPagesDone(pages: Int) {
        context.sakinaDataStore.edit { it[Keys.KHATMA_DONE] = pages.coerceIn(0, 604) }
    }

    suspend fun setKhatmaDailyTarget(pages: Int) {
        context.sakinaDataStore.edit { it[Keys.KHATMA_TARGET] = pages.coerceIn(2, 60) }
    }

    suspend fun setReciter(reciterId: String) {
        context.sakinaDataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun addTasbihTotal(delta: Int) {
        context.sakinaDataStore.edit {
            val current = it[Keys.TASBIH_TOTAL] ?: 0
            it[Keys.TASBIH_TOTAL] = (current + delta).coerceAtLeast(0)
        }
    }

    suspend fun setReminders(kahf: Boolean? = null, monThu: Boolean? = null, whiteDays: Boolean? = null) {
        context.sakinaDataStore.edit {
            if (kahf != null) it[Keys.REMIND_KAHF] = kahf
            if (monThu != null) it[Keys.REMIND_MON_THU] = monThu
            if (whiteDays != null) it[Keys.REMIND_WHITE] = whiteDays
        }
    }

    suspend fun setHijriOffset(offsetDays: Int) {
        context.sakinaDataStore.edit { it[Keys.HIJRI_OFFSET] = offsetDays.coerceIn(-2, 2) }
    }

    suspend fun setForceRamadanPreview(enabled: Boolean) {
        context.sakinaDataStore.edit { it[Keys.RAMADAN_PREVIEW] = enabled }
    }
}
