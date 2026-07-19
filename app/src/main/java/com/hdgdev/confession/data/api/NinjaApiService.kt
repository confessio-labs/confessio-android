package com.hdgdev.confession.data.api

import com.hdgdev.confession.data.model.AutocompleteItem
import com.hdgdev.confession.data.model.ChurchDetailsOut
import com.hdgdev.confession.data.model.SearchResult
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.UUID

interface NinjaApiService {

    @GET("front/api/search")
    suspend fun searchChurches(
        @Query("latitude") latitude: Double? = null,
        @Query("longitude") longitude: Double? = null,
        @Query("min_lat") minLat: Double? = null,
        @Query("min_lng") minLng: Double? = null,
        @Query("max_lat") maxLat: Double? = null,
        @Query("max_lng") maxLng: Double? = null,
        @Query("date_filter") dateFilter: String? = null,
        @Query("hour_min") hourMin: Int = 0,
        @Query("hour_max") hourMax: Int = 1439
    ): SearchResult

    @GET("front/api/autocomplete")
    suspend fun autocomplete(
        @Query("query") query: String = "",
        @Query("latitude") latitude: Double? = null,
        @Query("longitude") longitude: Double? = null
    ): List<AutocompleteItem>

    @GET("front/api/search/diocese/{diocese_uuid}")
    suspend fun searchChurchesByDiocese(
        @Path("diocese_uuid") dioceseUuid: UUID,
        @Query("date_filter") dateFilter: String? = null,
        @Query("hour_min") hourMin: Int = 0,
        @Query("hour_max") hourMax: Int = 1439
    ): SearchResult

    @GET("front/api/church/{church_uuid}")
    suspend fun getChurchDetails(
        @Path("church_uuid") churchUuid: UUID,
        @Query("date_filter") dateFilter: String? = null,
        @Query("hour_min") hourMin: Int = 0,
        @Query("hour_max") hourMax: Int = 1439
    ): ChurchDetailsOut
}
