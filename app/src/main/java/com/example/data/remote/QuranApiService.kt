package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AlQuranResponse(
    @Json(name = "code") val code: Int,
    @Json(name = "status") val status: String,
    @Json(name = "data") val data: AlQuranSurahData?
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahData(
    @Json(name = "number") val number: Int,
    @Json(name = "name") val name: String,
    @Json(name = "ayahs") val ayahs: List<AlQuranAyahDto>
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
    @Json(name = "number") val number: Int,
    @Json(name = "numberInSurah") val numberInSurah: Int,
    @Json(name = "text") val text: String,
    @Json(name = "juz") val juz: Int = 1,
    @Json(name = "page") val page: Int = 1
)

interface QuranApiService {
    @GET("v1/surah/{number}/{edition}")
    suspend fun getSurah(
        @Path("number") surahNumber: Int,
        @Path("edition") edition: String = "quran-uthmani"
    ): AlQuranResponse

    companion object {
        private const val BASE_URL = "https://api.alquran.cloud/"

        fun create(): QuranApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(QuranApiService::class.java)
        }
    }
}
