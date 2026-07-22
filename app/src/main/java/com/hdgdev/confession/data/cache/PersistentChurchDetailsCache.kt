package com.hdgdev.confession.data.cache

import com.hdgdev.confession.data.db.dao.ChurchDetailsDao
import com.hdgdev.confession.data.db.entity.toCached
import com.hdgdev.confession.data.db.entity.toDomain
import com.hdgdev.confession.domain.model.ChurchDetails
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PersistentChurchDetailsCache @Inject constructor(
    private val dao: ChurchDetailsDao
) : ChurchDetailsCache {

    override suspend fun getEntry(churchId: UUID): CacheEntry<ChurchDetails>? {
        val cached = dao.getChurchDetails(churchId.toString()) ?: return null
        return CacheEntry(data = cached.toDomain(), timestamp = cached.timestamp)
    }

    override suspend fun get(churchId: UUID): ChurchDetails? {
        return getEntry(churchId)?.data
    }

    override suspend fun put(churchId: UUID, details: ChurchDetails) {
        dao.insert(details.toCached())
    }

    override suspend fun clear() {
        dao.clearAll()
    }

    override suspend fun clearExpired(maxAgeMs: Long) {
        dao.deleteExpired(System.currentTimeMillis(), maxAgeMs)
    }
}