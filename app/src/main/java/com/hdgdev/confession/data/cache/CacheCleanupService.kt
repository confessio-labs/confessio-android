package com.hdgdev.confession.data.cache

import com.hdgdev.confession.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CacheCleanupService @Inject constructor(
    private val churchCache: ChurchCache,
    private val churchDetailsCache: ChurchDetailsCache,
    @ApplicationScope private val applicationScope: CoroutineScope
) {
    fun cleanup() {
        applicationScope.launch(Dispatchers.IO) {
            churchCache.clearExpired(maxAgeMs = CachePolicy.MapSearch.PERSISTENT_STALE_MAX_TTL_MS)
            churchDetailsCache.clearExpired(maxAgeMs = CachePolicy.Details.PERSISTENT_STALE_MAX_TTL_MS)
        }
    }
}