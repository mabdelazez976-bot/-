package com.example.data.repository

import android.content.Context
import com.example.data.local.CachedAyahEntity
import com.example.data.local.DhikrProgressEntity
import com.example.data.local.PrayerLogEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.QadaCountEntity
import com.example.data.local.SakinaDatabase
import com.example.data.local.UserPreferences
import com.example.data.model.PrayerName
import com.example.data.model.SearchResultItem
import com.example.data.remote.QuranApiService
import com.example.data.verified.AdhkarData
import com.example.data.verified.QuranCatalog
import com.example.data.verified.VerifiedGuidesData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SakinaRepository(
    context: Context,
    private val db: SakinaDatabase = SakinaDatabase.getInstance(context),
    val prefs: PreferencesManager = PreferencesManager(context),
    private val api: QuranApiService = QuranApiService.create()
) {
    private val quranDao = db.quranCacheDao()
    private val prayerDao = db.prayerLogDao()
    private val dhikrDao = db.dhikrDao()

    val preferencesFlow: Flow<UserPreferences> = prefs.preferencesFlow

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- Quran Offline-First ---
    fun observeSurahAyahs(surahNumber: Int): Flow<List<CachedAyahEntity>> =
        quranDao.observeSurah(surahNumber)

    fun observeCachedSurahNumbers(): Flow<List<Int>> =
        quranDao.observeCachedSurahNumbers()

    fun observeMemorizedCount(): Flow<Int> = quranDao.observeMemorizedCount()
    fun observeReviewCount(): Flow<Int> = quranDao.observeReviewCount()

    suspend fun ensureSurahLoaded(surahNumber: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val existing = quranDao.getSurahOnce(surahNumber)
        if (existing.isNotEmpty() && existing.first().tafsirMuyassar.isNotEmpty()) {
            return@withContext Result.success(Unit)
        }

        // Seed bundled verified surahs immediately if available offline
        val bundled = QuranCatalog.verifiedOfflineSurahs[surahNumber]
        val meta = QuranCatalog.findSurah(surahNumber)
        if (existing.isEmpty() && bundled != null) {
            val entities = bundled.mapIndexed { idx, text ->
                CachedAyahEntity(
                    surahNumber = surahNumber,
                    ayahNumber = idx + 1,
                    globalAyahNumber = meta.globalStartAyah + idx,
                    textUthmani = text,
                    page = meta.startPage,
                    juz = meta.startJuz
                )
            }
            quranDao.upsertAll(entities)
        }

        // Fetch verified Uthmani text + Tafsir Al-Muyassar from AlQuran Cloud
        return@withContext try {
            val uthmaniRes = api.getSurah(surahNumber, "quran-uthmani")
            val ayahs = uthmaniRes.data?.ayahs
            if (ayahs.isNullOrEmpty()) {
                if (quranDao.getSurahOnce(surahNumber).isNotEmpty()) Result.success(Unit)
                else Result.failure(IllegalStateException("تعذر تحميل السورة حالياً"))
            } else {
                val tafsirMap = runCatching {
                    api.getSurah(surahNumber, "ar.muyassar").data?.ayahs
                        ?.associate { it.numberInSurah to it.text }.orEmpty()
                }.getOrDefault(emptyMap())

                val existingMap = quranDao.getSurahOnce(surahNumber).associateBy { it.ayahNumber }
                val merged = ayahs.map { dto ->
                    val prev = existingMap[dto.numberInSurah]
                    CachedAyahEntity(
                        surahNumber = surahNumber,
                        ayahNumber = dto.numberInSurah,
                        globalAyahNumber = dto.number,
                        textUthmani = dto.text,
                        tafsirMuyassar = tafsirMap[dto.numberInSurah] ?: prev?.tafsirMuyassar.orEmpty(),
                        page = dto.page,
                        juz = dto.juz,
                        isMemorized = prev?.isMemorized ?: false,
                        needsReview = prev?.needsReview ?: false
                    )
                }
                quranDao.upsertAll(merged)
                Result.success(Unit)
            }
        } catch (e: Exception) {
            if (quranDao.getSurahOnce(surahNumber).isNotEmpty()) Result.success(Unit)
            else Result.failure(e)
        }
    }

    suspend fun toggleMemorized(surahNumber: Int, ayahNumber: Int, memorized: Boolean) =
        quranDao.updateMemorized(surahNumber, ayahNumber, memorized)

    suspend fun toggleNeedsReview(surahNumber: Int, ayahNumber: Int, needsReview: Boolean) =
        quranDao.updateNeedsReview(surahNumber, ayahNumber, needsReview)

    // --- Prayer Tracking & Qada ---
    fun observeTodayPrayerLog(): Flow<PrayerLogEntity?> =
        prayerDao.observeDay(todayKey())

    fun observeRecentPrayerLogs(): Flow<List<PrayerLogEntity>> =
        prayerDao.observeRecentLogs()

    suspend fun togglePrayerCompleted(prayer: PrayerName, current: PrayerLogEntity?) {
        val base = current ?: PrayerLogEntity(dateKey = todayKey())
        val updated = when (prayer) {
            PrayerName.FAJR -> base.copy(fajrDone = !base.fajrDone)
            PrayerName.DHUHR -> base.copy(dhuhrDone = !base.dhuhrDone)
            PrayerName.ASR -> base.copy(asrDone = !base.asrDone)
            PrayerName.MAGHRIB -> base.copy(maghribDone = !base.maghribDone)
            PrayerName.ISHA -> base.copy(ishaDone = !base.ishaDone)
            PrayerName.SUNRISE -> base
        }
        prayerDao.upsertDay(updated)
    }

    suspend fun toggleTaraweeh(current: PrayerLogEntity?) {
        val base = current ?: PrayerLogEntity(dateKey = todayKey())
        prayerDao.upsertDay(base.copy(taraweehDone = !base.taraweehDone))
    }

    fun observeQadaCounts(): Flow<List<QadaCountEntity>> =
        prayerDao.observeQadaCounts()

    suspend fun updateQadaCount(key: String, newCount: Int) {
        prayerDao.upsertQada(QadaCountEntity(key = key, count = newCount.coerceAtLeast(0)))
    }

    // --- Adhkar Progress ---
    fun observeTodayDhikrProgress(): Flow<List<DhikrProgressEntity>> =
        dhikrDao.observeProgressForDate(todayKey())

    suspend fun saveDhikrCount(dhikrId: String, count: Int) {
        dhikrDao.upsertProgress(DhikrProgressEntity(dhikrId = dhikrId, dateKey = todayKey(), completedCount = count))
    }

    // --- Global & Situation Search ---
    fun searchAll(query: String): List<SearchResultItem> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()

        val results = mutableListOf<SearchResultItem>()

        // Quran Surahs
        QuranCatalog.surahs
            .filter { it.nameAr.contains(q, ignoreCase = true) || it.number.toString() == q }
            .take(6)
            .forEach { results.add(SearchResultItem.SurahResult(it)) }

        // Adhkar & Situation Duas
        AdhkarData.search(q).forEach {
            results.add(SearchResultItem.DhikrResult(it))
        }

        // Daily Hadiths
        VerifiedGuidesData.dailyHadiths
            .filter { it.text.contains(q, ignoreCase = true) || it.category.contains(q, ignoreCase = true) }
            .forEach { results.add(SearchResultItem.HadithResult(it)) }

        // Wudu & Prayer guides
        VerifiedGuidesData.wuduSteps
            .filter { it.titleAr.contains(q, ignoreCase = true) || it.descriptionAr.contains(q, ignoreCase = true) }
            .take(3)
            .forEach { results.add(SearchResultItem.GuideResult("تعليم الوضوء", it)) }

        VerifiedGuidesData.prayerSteps
            .filter { it.titleAr.contains(q, ignoreCase = true) || it.descriptionAr.contains(q, ignoreCase = true) }
            .take(3)
            .forEach { results.add(SearchResultItem.GuideResult("تعليم الصلاة", it)) }

        return results
    }
}
