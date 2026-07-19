package com.hdgdev.confession.domain.usecase

import com.hdgdev.confession.domain.model.ChurchSearchResult
import com.hdgdev.confession.domain.repository.ChurchRepository
import javax.inject.Inject

class GetNearbyChurchesUseCase @Inject constructor(
    private val repository: ChurchRepository
) {
    suspend operator fun invoke(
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
    ): ChurchSearchResult {
        return repository.searchChurches(
            latitude = latitude,
            longitude = longitude,
            minLat = minLat,
            minLng = minLng,
            maxLat = maxLat,
            maxLng = maxLng,
            dateFilter = dateFilter,
            forceRefresh = forceRefresh,
            hourMin = hourMin,
            hourMax = hourMax
        )
    }
}
