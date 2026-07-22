package com.hdgdev.confession.data.cache

import com.hdgdev.confession.domain.model.ChurchDetails
import java.util.UUID

interface ChurchDetailsCache {
    suspend fun getEntry(churchId: UUID): CacheEntry<ChurchDetails>?
    suspend fun get(churchId: UUID): ChurchDetails?
    suspend fun put(churchId: UUID, details: ChurchDetails)
    suspend fun clear()
    suspend fun clearExpired(maxAgeMs: Long)
}