package com.hdgdev.confession.data.cache

object CachePolicy {
    object MapSearch {
        const val MEMORY_TTL_MS: Long = 60 * 60 * 1000L           // 1 heure
        const val PERSISTENT_FRESH_TTL_MS: Long = 24 * 60 * 60 * 1000L // 1 jour
        const val PERSISTENT_STALE_MAX_TTL_MS: Long = 7 * 24 * 60 * 60 * 1000L // 7 jours
    }

    object Details {
        const val MEMORY_TTL_MS: Long = 30 * 60 * 1000L           // 30 minutes
        const val PERSISTENT_FRESH_TTL_MS: Long = 2 * 60 * 60 * 1000L  // 2 heures
        const val PERSISTENT_STALE_MAX_TTL_MS: Long = 7 * 24 * 60 * 60 * 1000L // 7 jours
    }
}
