package com.hdgdev.confession.data.cache

import com.hdgdev.confession.data.db.dao.ChurchDao
import com.hdgdev.confession.data.db.entity.CachedChurch
import com.hdgdev.confession.data.db.entity.toDomain
import com.hdgdev.confession.domain.model.Church
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PersistentChurchCache @Inject constructor(
    private val churchDao: ChurchDao
) : ChurchCache {

    override suspend fun getEntry(key: String): CacheEntry<List<Church>>? {
        val cached = churchDao.getChurchesByCacheKey(key)
        if (cached.isEmpty()) return null
        val churches = cached.map { it.toDomain() }
        val oldestTimestamp = cached.minOf { it.timestamp }
        return CacheEntry(data = churches, timestamp = oldestTimestamp)
    }

    override suspend fun get(key: String): List<Church>? {
        return getEntry(key)?.data
    }

    override suspend fun put(key: String, churches: List<Church>) {
        val now = System.currentTimeMillis()
        val entities = churches.map { church ->
            CachedChurch(
                id = church.id.toString(),
                name = church.name,
                latitude = church.latitude,
                longitude = church.longitude,
                address = church.address,
                city = church.city,
                zipcode = church.zipcode,
                confessionAvailability = church.confessionAvailability.name,
                nextConfessionStart = church.nextConfessionStart?.toString(),
                cacheKey = key,
                timestamp = now
            )
        }
        churchDao.replaceForKey(key, entities)
    }

    override suspend fun clear() {
        churchDao.clearAll()
    }

    override suspend fun getAll(dateFilter: String?): List<Church> {
        val allEntities = churchDao.getAll()
        val dateKeyPart = dateFilter ?: "all"
        
        var filtered = allEntities.filter { it.cacheKey.contains(":$dateKeyPart:") }
        if (filtered.isEmpty() && dateFilter != null) {
            filtered = allEntities
        }
        
        return filtered.map { it.toDomain() }.distinctBy { it.id }
    }

    override fun generateKey(
        latitude: Double?,
        longitude: Double?,
        minLat: Double?,
        minLng: Double?,
        maxLat: Double?,
        maxLng: Double?,
        query: String?,
        dateFilter: String?,
        hourMin: Int,
        hourMax: Int
    ): String {
        val normalizedQuery = query?.trim()?.lowercase()
        val date = dateFilter ?: "all"

        fun r(v: Double) = "%.3f".format(java.util.Locale.US, v)

        return when {
            !normalizedQuery.isNullOrBlank() ->
                "query:$normalizedQuery:$date:$hourMin:$hourMax"

            minLat != null && minLng != null && maxLat != null && maxLng != null ->
                "bounds:${r(minLat)},${r(minLng)},${r(maxLat)},${r(maxLng)}:$date:$hourMin:$hourMax"

            latitude != null && longitude != null ->
                "geo:${r(latitude)},${r(longitude)}:$date:$hourMin:$hourMax"

            else ->
                "default:$date:$hourMin:$hourMax"
        }
    }

    override suspend fun clearExpired(maxAgeMs: Long) {
        churchDao.deleteExpired(System.currentTimeMillis(), maxAgeMs)
    }
}
