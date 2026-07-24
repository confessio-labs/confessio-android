
package com.hdgdev.confession.domain.repository

import com.hdgdev.confession.domain.model.AutocompleteSearchResult
import com.hdgdev.confession.domain.model.ChurchDetails
import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchSearchResult
import java.util.UUID

interface ChurchRepository {
    suspend fun searchChurches(
        latitude: Double? = null,
        longitude: Double? = null,
        minLat: Double? = null,
        minLng: Double? = null,
        maxLat: Double? = null,
        maxLng: Double? = null,
        dateFilter: String? = null,
        forceRefresh: Boolean = false,
        hourMin: Int = 0,
        hourMax: Int = 1439
    ): ChurchSearchResult

    suspend fun getChurchDetails(churchId: UUID): ChurchDetails
    suspend fun getChurchDetailsResult(churchId: UUID): com.hdgdev.confession.domain.model.ChurchDetailsResult

    suspend fun autocomplete(
        query: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): List<AutocompleteSearchResult>

    suspend fun searchChurchesByDiocese(
        dioceseId: UUID,
        dateFilter: String? = null,
        hourMin: Int = 0,
        hourMax: Int = 1439
    ): List<Church>

    suspend fun clearLocalCache()
}
