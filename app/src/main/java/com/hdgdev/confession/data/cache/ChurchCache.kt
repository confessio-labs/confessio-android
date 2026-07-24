package com.hdgdev.confession.data.cache

import com.hdgdev.confession.domain.model.Church

interface ChurchCache {
    suspend fun getEntry(key: String): CacheEntry<List<Church>>?
    suspend fun get(key: String): List<Church>?
    suspend fun put(key: String, churches: List<Church>)
    suspend fun clear()
    suspend fun clearExpired(maxAgeMs: Long)
    suspend fun getAll(dateFilter: String?, maxAgeMs: Long = CachePolicy.MapSearch.PERSISTENT_STALE_MAX_TTL_MS): List<Church>

    fun generateKey(
        latitude: Double? = null,
        longitude: Double? = null,
        minLat: Double? = null,
        minLng: Double? = null,
        maxLat: Double? = null,
        maxLng: Double? = null,
        query: String? = null,
        dateFilter: String? = null,
        hourMin: Int = 0,
        hourMax: Int = 1439
    ): String
}
