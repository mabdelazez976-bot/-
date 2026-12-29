package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_ayahs", primaryKeys = ["surahNumber", "ayahNumber"])
data class CachedAyahEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val globalAyahNumber: Int,
    val textUthmani: String,
    val tafsirMuyassar: String = "",
    val page: Int = 1,
    val juz: Int = 1,
    val isMemorized: Boolean = false,
    val needsReview: Boolean = false
)

@Entity(tableName = "prayer_logs")
data class PrayerLogEntity(
    @PrimaryKey val dateKey: String, // YYYY-MM-DD
    val fajrDone: Boolean = false,
    val dhuhrDone: Boolean = false,
    val asrDone: Boolean = false,
    val maghribDone: Boolean = false,
    val ishaDone: Boolean = false,
    val taraweehDone: Boolean = false
) {
    val completedCount: Int
        get() = listOf(fajrDone, dhuhrDone, asrDone, maghribDone, ishaDone).count { it }
}

@Entity(tableName = "qada_counts")
data class QadaCountEntity(
    @PrimaryKey val key: String, // FAJR, DHUHR, ASR, MAGHRIB, ISHA, RAMADAN_FAST
    val count: Int = 0
)

@Entity(tableName = "dhikr_progress")
data class DhikrProgressEntity(
    @PrimaryKey val dhikrId: String,
    val dateKey: String,
    val completedCount: Int = 0
)

@Dao
interface QuranCacheDao {
    @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun observeSurah(surahNumber: Int): Flow<List<CachedAyahEntity>>

    @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getSurahOnce(surahNumber: Int): List<CachedAyahEntity>

    @Query("SELECT DISTINCT surahNumber FROM cached_ayahs ORDER BY surahNumber ASC")
    fun observeCachedSurahNumbers(): Flow<List<Int>>

    @Query("SELECT * FROM cached_ayahs WHERE textUthmani LIKE '%' || :query || '%' LIMIT 30")
    suspend fun searchAyahs(query: String): List<CachedAyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(ayahs: List<CachedAyahEntity>)

    @Query("UPDATE cached_ayahs SET isMemorized = :memorized WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateMemorized(surahNumber: Int, ayahNumber: Int, memorized: Boolean)

    @Query("UPDATE cached_ayahs SET needsReview = :needsReview WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateNeedsReview(surahNumber: Int, ayahNumber: Int, needsReview: Boolean)

    @Query("SELECT COUNT(*) FROM cached_ayahs WHERE isMemorized = 1")
    fun observeMemorizedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM cached_ayahs WHERE needsReview = 1")
    fun observeReviewCount(): Flow<Int>

    @Query("UPDATE cached_ayahs SET tafsirMuyassar = :tafsir WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateTafsir(surahNumber: Int, ayahNumber: Int, tafsir: String)
}

@Dao
interface PrayerLogDao {
    @Query("SELECT * FROM prayer_logs WHERE dateKey = :dateKey")
    fun observeDay(dateKey: String): Flow<PrayerLogEntity?>

    @Query("SELECT * FROM prayer_logs ORDER BY dateKey DESC LIMIT 30")
    fun observeRecentLogs(): Flow<List<PrayerLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(log: PrayerLogEntity)

    @Query("SELECT * FROM qada_counts")
    fun observeQadaCounts(): Flow<List<QadaCountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQada(entry: QadaCountEntity)
}

@Dao
interface DhikrDao {
    @Query("SELECT * FROM dhikr_progress WHERE dateKey = :dateKey")
    fun observeProgressForDate(dateKey: String): Flow<List<DhikrProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: DhikrProgressEntity)
}

@Database(
    entities = [
        CachedAyahEntity::class,
        PrayerLogEntity::class,
        QadaCountEntity::class,
        DhikrProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SakinaDatabase : RoomDatabase() {
    abstract fun quranCacheDao(): QuranCacheDao
    abstract fun prayerLogDao(): PrayerLogDao
    abstract fun dhikrDao(): DhikrDao

    companion object {
        @Volatile
        private var INSTANCE: SakinaDatabase? = null

        fun getInstance(context: Context): SakinaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SakinaDatabase::class.java,
                    "sakina_offline.db"
                ).build().also { INSTANCE = it }
            }
    }
}
