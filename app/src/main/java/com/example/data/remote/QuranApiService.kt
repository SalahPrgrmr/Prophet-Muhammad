package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class AlQuranSurahResponse(
  val code: Int,
  val status: String,
  val data: AlQuranSurahData,
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahData(
  val number: Int,
  val name: String,
  val englishName: String,
  val revelationType: String,
  val numberOfAyahs: Int,
  val ayahs: List<AlQuranAyahDto>,
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
  val number: Int,
  val text: String,
  val numberInSurah: Int,
  val juz: Int,
  val page: Int,
  val hizbQuarter: Int,
  val sajda: Any? = null,
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchResponse(
  val code: Int,
  val status: String,
  val data: AlQuranSearchData? = null,
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchData(
  val count: Int = 0,
  val matches: List<AlQuranSearchMatchDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchMatchDto(
  val number: Int,
  val text: String,
  val numberInSurah: Int,
  val surah: AlQuranSearchSurahRef,
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchSurahRef(
  val number: Int,
  val name: String,
)

interface QuranApiService {
  @GET("surah/{number}/{edition}")
  suspend fun getSurah(
    @Path("number") surahNumber: Int,
    @Path("edition") edition: String,
  ): AlQuranSurahResponse

  @GET("search/{keyword}/all/quran-simple-clean")
  suspend fun searchQuran(
    @Path("keyword") keyword: String,
  ): AlQuranSearchResponse
}
