package com.hdgdev.confession.data.cache

data class CacheEntry<T>(
    val data: T,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun isFresh(now: Long, freshTtlMs: Long): Boolean {
        return (now - timestamp) <= freshTtlMs
    }

    fun isStaleValid(now: Long, maxStaleTtlMs: Long): Boolean {
        return (now - timestamp) <= maxStaleTtlMs
    }
}
