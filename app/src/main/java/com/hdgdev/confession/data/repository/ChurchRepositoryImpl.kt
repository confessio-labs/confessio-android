package com.hdgdev.confession.data.repository

import android.util.Log
import com.hdgdev.confession.data.api.NinjaApiService
import com.hdgdev.confession.data.cache.CachePolicy
import com.hdgdev.confession.data.cache.ChurchCache
import com.hdgdev.confession.data.cache.ChurchDetailsCache
import com.hdgdev.confession.data.cache.MemoryChurchCache
import com.hdgdev.confession.data.model.toDomain
import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchDetails
import com.hdgdev.confession.domain.model.ChurchSearchResult
import com.hdgdev.confession.domain.model.AutocompleteSearchResult
import com.hdgdev.confession.domain.model.ChurchSearchResultSource
import com.hdgdev.confession.domain.model.DataFreshness
import com.hdgdev.confession.domain.repository.ChurchRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import java.util.UUID
import kotlin.math.round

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
        val roundedLat = latitude.roundGps(3)
        val roundedLng = longitude.roundGps(3)
        val roundedMinLat = minLat.roundGps(3)
        val roundedMinLng = minLng.roundGps(3)
        val roundedMaxLat = maxLat.roundGps(3)
        val roundedMaxLng = maxLng.roundGps(3)
        val now = System.currentTimeMillis()

        val memoryKey = if (roundedMinLat != null && roundedMinLng != null && roundedMaxLat != null && roundedMaxLng != null) {
            memoryCache.generateBoundsKey(
                minLat = roundedMinLat,
                minLng = roundedMinLng,
                maxLat = roundedMaxLat,
                maxLng = roundedMaxLng,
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
                        source = ChurchSearchResultSource.MEMORY_CACHE,
                        freshness = DataFreshness.FRESH
                    )
                }
            }
        }

        val persistentKey = churchCache.generateKey(
            latitude = roundedLat,
            longitude = roundedLng,
            minLat = roundedMinLat,
            minLng = roundedMinLng,
            maxLat = roundedMaxLat,
            maxLng = roundedMaxLng,
            dateFilter = dateFilter,
            hourMin = hourMin,
            hourMax = hourMax
        )

        val persistentEntry = churchCache.getEntry(persistentKey)

        if (!forceRefresh && persistentEntry != null && persistentEntry.isFresh(now, CachePolicy.MapSearch.PERSISTENT_FRESH_TTL_MS)) {
            Log.d(TAG, "Persistent cache FRESH HIT: ${persistentEntry.data.size} churches")
            memoryKey?.let { memoryCache.putChurches(it, persistentEntry.data) }
            return ChurchSearchResult(
                churches = persistentEntry.data,
                source = ChurchSearchResultSource.PERSISTENT_CACHE,
                freshness = DataFreshness.FRESH
            )
        }

        Log.d(TAG, "Cache MISS or STALE - Fetching from API")

        try {
            val primaryResult = fetchSearchChurches(
                latitude = roundedLat,
                longitude = roundedLng,
                minLat = roundedMinLat,
                minLng = roundedMinLng,
                maxLat = roundedMaxLat,
                maxLng = roundedMaxLng,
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

            return primaryResult.copy(freshness = DataFreshness.FRESH)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: java.io.IOException) {
            Log.w(TAG, "API fetch failed due to network error, attempting local fallback", e)

            if (persistentEntry != null && persistentEntry.isStaleValid(now, CachePolicy.MapSearch.PERSISTENT_STALE_MAX_TTL_MS)) {
                Log.d(TAG, "Persistent cache STALE FALLBACK: ${persistentEntry.data.size} churches")
                return ChurchSearchResult(
                    churches = persistentEntry.data,
                    source = ChurchSearchResultSource.PERSISTENT_CACHE,
                    freshness = DataFreshness.STALE
                )
            }

            if (roundedMinLat != null && roundedMinLng != null && roundedMaxLat != null && roundedMaxLng != null) {
                val allCached = churchCache.getAll(dateFilter, CachePolicy.MapSearch.PERSISTENT_STALE_MAX_TTL_MS)
                val filtered = allCached.filter { church ->
                    church.latitude >= roundedMinLat && church.latitude <= roundedMaxLat &&
                    church.longitude >= roundedMinLng && church.longitude <= roundedMaxLng
                }
                if (filtered.isNotEmpty()) {
                    Log.d(TAG, "Offline fallback: found ${filtered.size} churches in bounds from local cache")
                    return ChurchSearchResult(
                        churches = filtered,
                        aggregations = emptyList(),
                        source = ChurchSearchResultSource.PERSISTENT_CACHE,
                        freshness = DataFreshness.STALE
                    )
                }
            }

            throw e
        }
    }

    override suspend fun getChurchDetails(churchId: UUID): ChurchDetails {
        return getChurchDetailsResult(churchId).details
    }

    override suspend fun getChurchDetailsResult(churchId: UUID): com.hdgdev.confession.domain.model.ChurchDetailsResult {
        memoryCache.getChurchDetails(churchId)?.let {
            Log.d(TAG, "Memory cache HIT for details: $churchId")
            return com.hdgdev.confession.domain.model.ChurchDetailsResult(
                details = it,
                source = ChurchSearchResultSource.MEMORY_CACHE,
                freshness = DataFreshness.FRESH
            )
        }

        val now = System.currentTimeMillis()
        val persistentEntry = churchDetailsCache.getEntry(churchId)

        if (persistentEntry != null && persistentEntry.isFresh(now, CachePolicy.Details.PERSISTENT_FRESH_TTL_MS)) {
            Log.d(TAG, "Persistent cache FRESH HIT for details: $churchId")
            memoryCache.putChurchDetails(churchId, persistentEntry.data)
            return com.hdgdev.confession.domain.model.ChurchDetailsResult(
                details = persistentEntry.data,
                source = ChurchSearchResultSource.PERSISTENT_CACHE,
                freshness = DataFreshness.FRESH
            )
        }

        Log.d(TAG, "Cache MISS for details - Fetching from API: $churchId")

        try {
            val details = apiService.getChurchDetails(churchId).toDomain()
            churchDetailsCache.put(churchId, details)
            memoryCache.putChurchDetails(churchId, details)
            return com.hdgdev.confession.domain.model.ChurchDetailsResult(
                details = details,
                source = ChurchSearchResultSource.NETWORK,
                freshness = DataFreshness.FRESH
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: java.io.IOException) {
            if (persistentEntry != null && persistentEntry.isStaleValid(now, CachePolicy.Details.PERSISTENT_STALE_MAX_TTL_MS)) {
                Log.d(TAG, "Persistent cache STALE FALLBACK for details: $churchId")
                return com.hdgdev.confession.domain.model.ChurchDetailsResult(
                    details = persistentEntry.data,
                    source = ChurchSearchResultSource.PERSISTENT_CACHE,
                    freshness = DataFreshness.STALE
                )
            }
            throw e
        }
    }

    override suspend fun autocomplete(
        query: String,
        latitude: Double?,
        longitude: Double?
    ): List<AutocompleteSearchResult> {
        return apiService.autocomplete(
            query = query.trim(),
            latitude = latitude.roundGps(3),
            longitude = longitude.roundGps(3)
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

    override suspend fun clearLocalCache() {
        memoryCache.clear()
        churchCache.clear()
        churchDetailsCache.clear()
        Log.d(TAG, "All local caches cleared")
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
        val searchResponse = apiService.searchChurches(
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

        val churches = searchResponse.churches.map { churchOut ->
            churchOut.toDomain(
                hasMatchingConfession = if (dateFilter != null) {
                    true
                } else {
                    churchOut.events.isNotEmpty()
                }
            )
        }

        val aggregations = searchResponse.aggregations.map { aggregationOut ->
            aggregationOut.toDomain()
        }

        return ChurchSearchResult(
            churches = churches,
            aggregations = aggregations,
            source = ChurchSearchResultSource.NETWORK,
            freshness = DataFreshness.FRESH
        )
    }

    private fun Double?.roundGps(decimals: Int = 3): Double? {
        if (this == null) return null
        val factor = when (decimals) {
            2 -> 100.0
            else -> 1000.0
        }
        return round(this * factor) / factor
    }
}
