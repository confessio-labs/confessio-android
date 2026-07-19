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
            // 30 jours = 30 * 24 * 3600 * 1000 ms
            churchCache.clearExpired(maxAgeMs = 30L * 24 * 3600 * 1000)

            // 7 jours = 7 * 24 * 3600 * 1000 ms
            churchDetailsCache.clearExpired(maxAgeMs = 7L * 24 * 3600 * 1000)
        }
    }
}