package com.hdgdev.confession.data.repository

import android.util.Log
import com.hdgdev.confession.data.api.NinjaApiService
import com.hdgdev.confession.data.cache.ChurchCache
import com.hdgdev.confession.data.cache.ChurchDetailsCache
import com.hdgdev.confession.data.cache.MemoryChurchCache
import com.hdgdev.confession.data.model.AutocompleteItem
import com.hdgdev.confession.data.model.toDomain
import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchDetails
import com.hdgdev.confession.domain.model.ChurchSearchResult
import com.hdgdev.confession.domain.model.AutocompleteSearchResult
import com.hdgdev.confession.domain.model.ChurchSearchResultSource
import com.hdgdev.confession.domain.repository.ChurchRepository
import javax.inject.Inject
import java.util.UUID

private const val TAG = "ChurchRepository"

class ChurchRepositoryImpl @Inject constructor(
    private val apiService: NinjaApiService,
    private val churchCache: ChurchCache,
    private val churchDetailsCache: ChurchDetailsCache,
    private val memoryCache: MemoryChurchCache
) : ChurchRepository {

    override suspend fun searchChurches(
        latitude: Double?,
        longitude: Double?,
        minLat: Double?,
        minLng: Double?,
        maxLat: Double?,
        maxLng: Double?,
        dateFilter: String?,
        forceRefresh: Boolean,
        hourMin: Int,
        hourMax: Int
    ): ChurchSearchResult {
        val memoryKey = if (minLat != null && minLng != null && maxLat != null && maxLng != null) {
            memoryCache.generateBoundsKey(
                minLat = minLat,
                minLng = minLng,
                maxLat = maxLat,
                maxLng = maxLng,
                dateFilter = dateFilter,
                hourMin = hourMin,
                hourMax = hourMax
            )
        } else {
            null
        }

        if (!forceRefresh) {
            memoryKey?.let { key ->
                memoryCache.getChurches(key)?.let { cached ->
                    Log.d(TAG, "Memory cache HIT: ${cached.size} churches")
                    return ChurchSearchResult(
                        churches = cached,
                        source = ChurchSearchResultSource.MEMORY_CACHE
                    )
                }
            }
        }

        val persistentKey = churchCache.generateKey(
            latitude = latitude,
            longitude = longitude,
            minLat = minLat,
            minLng = minLng,
            maxLat = maxLat,
            maxLng = maxLng,
            dateFilter = dateFilter,
            hourMin = hourMin,
            hourMax = hourMax
        )

        if (!forceRefresh) {
            churchCache.get(persistentKey)?.let { cached ->
                Log.d(TAG, "Persistent cache HIT: ${cached.size} churches")
                memoryKey?.let { memoryCache.putChurches(it, cached) }
                return ChurchSearchResult(
                    churches = cached,
                    source = ChurchSearchResultSource.PERSISTENT_CACHE
                )
            }
        }

        Log.d(TAG, "Cache MISS - Fetching from API")

        try {
            val primaryResult = fetchSearchChurches(
                latitude = latitude,
                longitude = longitude,
                minLat = minLat,
                minLng = minLng,
                maxLat = maxLat,
                maxLng = maxLng,
                dateFilter = dateFilter,
                hourMin = hourMin,
                hourMax = hourMax
            )

            if (primaryResult.isCompleteForBounds) {
                churchCache.put(persistentKey, primaryResult.churches)
                memoryKey?.let { memoryCache.putChurches(it, primaryResult.churches) }
            } else {
                Log.d(
                    TAG,
                    "Skipping cache for partial bounds response: ${primaryResult.aggregations.size} aggregations"
                )
            }

            return primaryResult
        } catch (e: Exception) {
            Log.w(TAG, "API fetch failed, attempting local fallback", e)
            if (minLat != null && minLng != null && maxLat != null && maxLng != null) {
                val allCached = churchCache.getAll(dateFilter)
                val filtered = allCached.filter { church ->
                    church.latitude >= minLat && church.latitude <= maxLat &&
                    church.longitude >= minLng && church.longitude <= maxLng
                }
                Log.d(TAG, "Offline fallback: found ${filtered.size} churches in bounds from local cache")
                return ChurchSearchResult(
                    churches = filtered,
                    aggregations = emptyList(),
                    source = ChurchSearchResultSource.PERSISTENT_CACHE
                )
            }
            throw e
        }
    }

    override suspend fun getChurchDetails(churchId: UUID): ChurchDetails {
        memoryCache.getChurchDetails(churchId)?.let {
            Log.d(TAG, "Memory cache HIT for details: $churchId")
            return it
        }

        churchDetailsCache.get(churchId)?.let {
            Log.d(TAG, "Persistent cache HIT for details: $churchId")
            memoryCache.putChurchDetails(churchId, it)
            return it
        }

        Log.d(TAG, "Cache MISS for details - Fetching from API: $churchId")

        val details = apiService.getChurchDetails(churchId).toDomain()

        churchDetailsCache.put(churchId, details)
        memoryCache.putChurchDetails(churchId, details)

        return details
    }

    override suspend fun autocomplete(
        query: String,
        latitude: Double?,
        longitude: Double?
    ): List<AutocompleteSearchResult> {
        return apiService.autocomplete(
            query = query.trim(),
            latitude = latitude,
            longitude = longitude
        ).map { it.toDomain() }
    }

    override suspend fun searchChurchesByDiocese(
        dioceseId: UUID,
        dateFilter: String?,
        hourMin: Int,
        hourMax: Int
    ): List<Church> {
        return apiService.searchChurchesByDiocese(
            dioceseUuid = dioceseId,
            dateFilter = dateFilter,
            hourMin = hourMin,
            hourMax = hourMax
        ).churches.map { churchOut ->
            churchOut.toDomain(
                hasMatchingConfession = if (dateFilter != null) {
                    true
                } else {
                    churchOut.events.isNotEmpty()
                }
            )
        }
    }

    private suspend fun fetchSearchChurches(
        latitude: Double?,
        longitude: Double?,
        minLat: Double?,
        minLng: Double?,
        maxLat: Double?,
        maxLng: Double?,
        dateFilter: String?,
        hourMin: Int,
        hourMax: Int
    ): ChurchSearchResult {
        val result = apiService.searchChurches(
            latitude = latitude,
            longitude = longitude,
            minLat = minLat,
            minLng = minLng,
            maxLat = maxLat,
            maxLng = maxLng,
            dateFilter = dateFilter,
            hourMin = hourMin,
            hourMax = hourMax
        )

        return ChurchSearchResult(
            churches = result.churches.map { churchOut ->
                churchOut.toDomain(hasMatchingConfession = churchOut.events.isNotEmpty())
            },
            aggregations = result.aggregations.map { it.toDomain() },
            source = ChurchSearchResultSource.NETWORK
        )
    }
}
