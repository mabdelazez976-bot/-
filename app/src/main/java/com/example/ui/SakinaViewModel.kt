package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SakinaApplication
import com.example.audio.AudioPlaybackState
import com.example.audio.QuranAudioPlayer
import com.example.data.local.CachedAyahEntity
import com.example.data.local.PrayerLogEntity
import com.example.data.local.QadaCountEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AdhanSound
import com.example.data.model.CalculationMethod
import com.example.data.model.CityInfo
import com.example.data.model.DailyPrayerTimes
import com.example.data.model.DhikrCategory
import com.example.data.model.HijriDate
import com.example.data.model.NextPrayerInfo
import com.example.data.model.PrayerName
import com.example.data.model.SearchResultItem
import com.example.data.model.ThemeMode
import com.example.data.util.HijriCalendarUtil
import com.example.data.util.PrayerTimeCalculator
import com.example.data.verified.AdhkarData
import com.example.data.verified.CitiesData
import com.example.data.verified.QuranCatalog
import com.example.notifications.ReminderScheduler
import com.example.sensors.CompassReading
import com.example.sensors.CompassSensorManager
import com.example.widget.NextPrayerWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

data class QuranReaderUiState(
    val surahNumber: Int = 1,
    val ayahs: List<CachedAyahEntity> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val showTafsir: Boolean = false,
    val hideForMemorization: Boolean = false
)

class SakinaViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as SakinaApplication).repository
    private val audioPlayer = QuranAudioPlayer()
    private val compassManager = CompassSensorManager(application)

    val preferences: StateFlow<UserPreferences> = repo.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        UserPreferences()
    )

    private val _nowTick = MutableStateFlow(Calendar.getInstance())
    val nowTick: StateFlow<Calendar> = _nowTick.asStateFlow()

    val todayPrayerLog: StateFlow<PrayerLogEntity?> = repo.observeTodayPrayerLog().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null
    )

    val recentPrayerLogs: StateFlow<List<PrayerLogEntity>> = repo.observeRecentPrayerLogs().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val qadaCounts: StateFlow<Map<String, Int>> = repo.observeQadaCounts()
        .combine(MutableStateFlow(Unit)) { list, _ -> list.associate { it.key to it.count } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val dhikrProgress: StateFlow<Map<String, Int>> = repo.observeTodayDhikrProgress()
        .combine(MutableStateFlow(Unit)) { list, _ -> list.associate { it.dhikrId to it.completedCount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val cachedSurahNumbers: StateFlow<Set<Int>> = repo.observeCachedSurahNumbers()
        .combine(MutableStateFlow(Unit)) { list, _ -> list.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), setOf(1, 112, 113, 114))

    val memorizedCount: StateFlow<Int> = repo.observeMemorizedCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )

    val reviewCount: StateFlow<Int> = repo.observeReviewCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )

    val audioState: StateFlow<AudioPlaybackState> = audioPlayer.state

    val compassReading: StateFlow<CompassReading> = compassManager.observeAzimuth().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CompassReading(0f, compassManager.hasCompassSensor)
    )

    private val _selectedSurah = MutableStateFlow(1)
    private val _readerLoading = MutableStateFlow(false)
    private val _readerError = MutableStateFlow<String?>(null)
    private val _showTafsir = MutableStateFlow(false)
    private val _hideForMemorization = MutableStateFlow(false)
    private val _surahAyahs = MutableStateFlow<List<CachedAyahEntity>>(emptyList())

    val quranReaderState: StateFlow<QuranReaderUiState> = combine(
        _selectedSurah, _surahAyahs, _readerLoading, _readerError, _showTafsir
    ) { surah, ayahs, loading, error, tafsir ->
        QuranReaderUiState(
            surahNumber = surah,
            ayahs = ayahs,
            isLoading = loading,
            errorMessage = error,
            showTafsir = tafsir,
            hideForMemorization = _hideForMemorization.value
        )
    }.combine(_hideForMemorization) { st, hide ->
        st.copy(hideForMemorization = hide)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuranReaderUiState())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<SearchResultItem>>(emptyList())
    val searchResults: StateFlow<List<SearchResultItem>> = _searchResults.asStateFlow()

    private val _activeDhikrCategory = MutableStateFlow(DhikrCategory.MORNING)
    val activeDhikrCategory: StateFlow<DhikrCategory> = _activeDhikrCategory.asStateFlow()

    private val _gpsMessage = MutableStateFlow<String?>(null)
    val gpsMessage: StateFlow<String?> = _gpsMessage.asStateFlow()

    private var surahObserveJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            while (isActive) {
                _nowTick.value = Calendar.getInstance()
                delay(1000L)
            }
        }
        // Seed initial default surah
        openSurah(1)
        // Auto-select Morning or Evening Adhkar based on current time
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        _activeDhikrCategory.value = if (hour in 4..14) DhikrCategory.MORNING else DhikrCategory.EVENING
    }

    fun currentCity(prefs: UserPreferences = preferences.value): CityInfo =
        CitiesData.findById(prefs.cityId)

    fun currentPrayerTimes(prefs: UserPreferences = preferences.value, cal: Calendar = nowTick.value): DailyPrayerTimes {
        val city = currentCity(prefs)
        val lat = prefs.customLat ?: city.latitude
        val lng = prefs.customLng ?: city.longitude
        return PrayerTimeCalculator.calculate(lat, lng, city.timezoneHours, prefs.calculationMethod, cal)
    }

    fun currentNextPrayer(prefs: UserPreferences = preferences.value, cal: Calendar = nowTick.value): NextPrayerInfo =
        PrayerTimeCalculator.getNextPrayer(currentPrayerTimes(prefs, cal), cal)

    fun currentHijri(prefs: UserPreferences = preferences.value, cal: Calendar = nowTick.value): HijriDate =
        HijriCalendarUtil.toHijri(cal, prefs.hijriOffsetDays)

    fun currentQiblaAngle(prefs: UserPreferences = preferences.value): Double {
        val city = currentCity(prefs)
        val lat = prefs.customLat ?: city.latitude
        val lng = prefs.customLng ?: city.longitude
        return PrayerTimeCalculator.calculateQiblaDirection(lat, lng)
    }

    fun isRamadanActive(prefs: UserPreferences = preferences.value, cal: Calendar = nowTick.value): Boolean =
        prefs.forceRamadanPreview || currentHijri(prefs, cal).isRamadan

    fun isNightAccordingToMaghribFajr(prefs: UserPreferences = preferences.value, cal: Calendar = nowTick.value): Boolean =
        PrayerTimeCalculator.isBetweenMaghribAndFajr(currentPrayerTimes(prefs, cal), cal)

    // --- Preferences Actions ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repo.prefs.setThemeMode(mode) }
    fun setFontScale(scale: Float) = viewModelScope.launch { repo.prefs.setFontScale(scale) }

    fun selectCity(cityId: String) = viewModelScope.launch {
        repo.prefs.setCity(cityId)
        delay(120)
        syncAlertsAndWidget()
    }

    fun setCalculationMethod(method: CalculationMethod) = viewModelScope.launch {
        repo.prefs.setCalculationMethod(method)
        delay(120)
        syncAlertsAndWidget()
    }

    fun setAdhanSound(sound: AdhanSound) = viewModelScope.launch {
        repo.prefs.setAdhanSound(sound)
        if (sound != AdhanSound.SILENT) {
            audioPlayer.playGentleAlertPreview()
        }
    }

    fun previewAlertTone() {
        audioPlayer.playGentleAlertPreview()
    }

    fun togglePrayerAlert(prayer: PrayerName, enabled: Boolean) = viewModelScope.launch {
        repo.prefs.togglePrayerAlert(prayer, enabled)
        delay(120)
        syncAlertsAndWidget()
    }

    fun setReminders(kahf: Boolean? = null, monThu: Boolean? = null, whiteDays: Boolean? = null) =
        viewModelScope.launch { repo.prefs.setReminders(kahf, monThu, whiteDays) }

    fun setHijriOffset(offset: Int) = viewModelScope.launch {
        repo.prefs.setHijriOffset(offset)
        delay(120)
        NextPrayerWidgetProvider.refreshAll(getApplication())
    }

    fun setRamadanPreview(enabled: Boolean) = viewModelScope.launch {
        repo.prefs.setForceRamadanPreview(enabled)
    }

    @SuppressLint("MissingPermission")
    fun detectLocationFromGps() {
        val ctx = getApplication<Application>()
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = runCatching {
            lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()

        if (loc != null) {
            val nearest = CitiesData.findNearest(loc.latitude, loc.longitude)
            viewModelScope.launch {
                repo.prefs.setCustomLocation(loc.latitude, loc.longitude, "موقعي (${nearest.nameAr})")
                _gpsMessage.value = "تم تحديث الموقع بنجاح"
                delay(120)
                syncAlertsAndWidget()
            }
        } else {
            _gpsMessage.value = "تعذر تحديد الإحداثيات حالياً — اختر مدينتك من القائمة"
        }
    }

    fun clearGpsMessage() {
        _gpsMessage.value = null
    }

    private fun syncAlertsAndWidget() {
        val ctx = getApplication<Application>()
        val prefs = preferences.value
        val times = currentPrayerTimes(prefs)
        ReminderScheduler.scheduleTodayPrayers(ctx, times, prefs.enabledPrayerAlerts)
        NextPrayerWidgetProvider.refreshAll(ctx)
    }

    // --- Prayer Tracking & Qada ---
    fun togglePrayerDone(prayer: PrayerName) = viewModelScope.launch {
        repo.togglePrayerCompleted(prayer, todayPrayerLog.value)
    }

    fun toggleTaraweehDone() = viewModelScope.launch {
        repo.toggleTaraweeh(todayPrayerLog.value)
    }

    fun adjustQada(key: String, delta: Int) = viewModelScope.launch {
        val current = qadaCounts.value[key] ?: 0
        repo.updateQadaCount(key, (current + delta).coerceAtLeast(0))
    }

    // --- Quran Reader & Audio ---
    fun openSurah(surahNumber: Int, saveAsLastRead: Boolean = false) {
        _selectedSurah.value = surahNumber
        _readerError.value = null
        surahObserveJob?.cancel()
        surahObserveJob = viewModelScope.launch {
            repo.observeSurahAyahs(surahNumber).collect { list ->
                _surahAyahs.value = list
            }
        }
        viewModelScope.launch {
            _readerLoading.value = true
            val result = repo.ensureSurahLoaded(surahNumber)
            _readerLoading.value = false
            result.onFailure {
                _readerError.value = "تعذر جلب السورة من الخادم — تأكد من الاتصال بالإنترنت للتحميل أول مرة"
            }
            if (saveAsLastRead) {
                val meta = QuranCatalog.findSurah(surahNumber)
                repo.prefs.setLastRead(surahNumber, 1, meta.startPage)
            }
        }
    }

    fun saveLastRead(surahNumber: Int, ayahNumber: Int, page: Int) = viewModelScope.launch {
        repo.prefs.setLastRead(surahNumber, ayahNumber, page)
    }

    fun toggleShowTafsir() {
        _showTafsir.value = !_showTafsir.value
    }

    fun toggleHideForMemorization() {
        _hideForMemorization.value = !_hideForMemorization.value
    }

    fun toggleAyahMemorized(ayah: CachedAyahEntity) = viewModelScope.launch {
        repo.toggleMemorized(ayah.surahNumber, ayah.ayahNumber, !ayah.isMemorized)
    }

    fun toggleAyahNeedsReview(ayah: CachedAyahEntity) = viewModelScope.launch {
        repo.toggleNeedsReview(ayah.surahNumber, ayah.ayahNumber, !ayah.needsReview)
    }

    fun setKhatmaPagesDone(pages: Int) = viewModelScope.launch {
        repo.prefs.setKhatmaPagesDone(pages)
    }

    fun setKhatmaDailyTarget(pages: Int) = viewModelScope.launch {
        repo.prefs.setKhatmaDailyTarget(pages)
    }

    fun selectReciter(reciterId: String) = viewModelScope.launch {
        repo.prefs.setReciter(reciterId)
    }

    fun playAyahAudio(ayah: CachedAyahEntity) {
        val current = audioState.value
        if (current.isPlaying && current.currentSurah == ayah.surahNumber && current.currentAyah == ayah.ayahNumber) {
            audioPlayer.stop()
            return
        }
        val url = QuranCatalog.getAudioUrl(preferences.value.selectedReciterId, ayah.globalAyahNumber)
        audioPlayer.playAyah(url, ayah.surahNumber, ayah.ayahNumber) {
            val nextAyah = _surahAyahs.value.find { it.ayahNumber == ayah.ayahNumber + 1 }
            if (nextAyah != null) {
                playAyahAudio(nextAyah)
            }
        }
    }

    fun stopAudio() {
        audioPlayer.stop()
    }

    // --- Adhkar & Tasbih ---
    fun selectDhikrCategory(category: DhikrCategory) {
        _activeDhikrCategory.value = category
    }

    fun incrementDhikr(dhikrId: String, target: Int) = viewModelScope.launch {
        val current = dhikrProgress.value[dhikrId] ?: 0
        if (current < target) {
            repo.saveDhikrCount(dhikrId, current + 1)
        }
    }

    fun resetDhikr(dhikrId: String) = viewModelScope.launch {
        repo.saveDhikrCount(dhikrId, 0)
    }

    fun addTasbihCount(delta: Int = 1) = viewModelScope.launch {
        repo.prefs.addTasbihTotal(delta)
    }

    // --- Global & Situation Search ---
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        _searchResults.value = repo.searchAll(query)
    }

    override fun onCleared() {
        audioPlayer.stop()
        super.onCleared()
    }
}
