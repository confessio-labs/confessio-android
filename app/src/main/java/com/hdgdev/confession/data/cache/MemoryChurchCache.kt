package com.hdgdev.confession.data.cache

import android.util.Log
import android.util.LruCache
import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchDetails
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "MemoryCache"

/**
 * Cache mémoire LRU pour les églises.
 * Permet un accès ultra-rapide aux données récemment consultées.
 */
@Singleton
class MemoryChurchCache @Inject constructor() {

    companion object {
        // Taille maximale du cache (nombre d'entrées)
        private const val CHURCH_LIST_CACHE_SIZE = 20
        private const val CHURCH_DETAILS_CACHE_SIZE = 50

        // TTL en millisecondes issus de CachePolicy (1h pour les listes, 30 min pour les détails)
        private val CHURCH_LIST_TTL_MS = CachePolicy.MapSearch.MEMORY_TTL_MS
        private val CHURCH_DETAILS_TTL_MS = CachePolicy.Details.MEMORY_TTL_MS
    }

    // Cache pour les listes d'églises (par clé de bounds/recherche)
    private val churchListCache = object : LruCache<String, CachedEntry<List<Church>>>(CHURCH_LIST_CACHE_SIZE) {
        override fun sizeOf(key: String, value: CachedEntry<List<Church>>): Int = 1
    }

    // Cache pour les détails d'église (par UUID)
    private val churchDetailsCache = object : LruCache<UUID, CachedEntry<ChurchDetails>>(CHURCH_DETAILS_CACHE_SIZE) {
        override fun sizeOf(key: UUID, value: CachedEntry<ChurchDetails>): Int = 1
    }

    /**
     * Entrée de cache avec timestamp
     */
    private data class CachedEntry<T>(
        val data: T,
        val timestamp: Long = System.currentTimeMillis()
    ) {
        fun isExpired(ttlMs: Long): Boolean {
            return System.currentTimeMillis() - timestamp > ttlMs
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // Cache des listes d'églises
    // ══════════════════════════════════════════════════════════════════

    /**
     * Récupère une liste d'églises depuis le cache mémoire
     */
    fun getChurches(key: String): List<Church>? {
        val entry = churchListCache.get(key) ?: return null

        if (entry.isExpired(CHURCH_LIST_TTL_MS)) {
            Log.d(TAG, "Church list cache expired for key: $key")
            churchListCache.remove(key)
            return null
        }

        Log.d(TAG, "Church list cache HIT for key: $key (${entry.data.size} churches)")
        return entry.data
    }

    /**
     * Met en cache une liste d'églises
     */
    fun putChurches(key: String, churches: List<Church>) {
        if (churches.isEmpty()) {
            Log.d(TAG, "Skipping empty church list cache for key: $key")
            return
        }
        Log.d(TAG, "Caching ${churches.size} churches for key: $key")
        churchListCache.put(key, CachedEntry(churches))
    }

    /**
     * Génère une clé de cache pour les bounds de la carte
     */
    fun generateBoundsKey(
        minLat: Double,
        minLng: Double,
        maxLat: Double,
        maxLng: Double,
        dateFilter: String?,
        hourMin: Int,
        hourMax: Int
    ): String {
        val precision = 3
        val roundedMinLat = "%.${precision}f".format(Locale.US, minLat)
        val roundedMinLng = "%.${precision}f".format(Locale.US, minLng)
        val roundedMaxLat = "%.${precision}f".format(Locale.US, maxLat)
        val roundedMaxLng = "%.${precision}f".format(Locale.US, maxLng)

        return "bounds:$roundedMinLat,$roundedMinLng,$roundedMaxLat,$roundedMaxLng:${dateFilter ?: "all"}:$hourMin:$hourMax"
    }

    // ══════════════════════════════════════════════════════════════════
    // Cache des détails d'église
    // ══════════════════════════════════════════════════════════════════

    /**
     * Récupère les détails d'une église depuis le cache mémoire
     */
    fun getChurchDetails(churchId: UUID): ChurchDetails? {
        val entry = churchDetailsCache.get(churchId) ?: return null

        if (entry.isExpired(CHURCH_DETAILS_TTL_MS)) {
            Log.d(TAG, "Church details cache expired for: $churchId")
            churchDetailsCache.remove(churchId)
            return null
        }

        Log.d(TAG, "Church details cache HIT for: $churchId")
        return entry.data
    }

    /**
     * Met en cache les détails d'une église
     */
    fun putChurchDetails(churchId: UUID, details: ChurchDetails) {
        Log.d(TAG, "Caching details for church: $churchId")
        churchDetailsCache.put(churchId, CachedEntry(details))
    }

    /**
     * Vide complètement le cache mémoire
     */
    fun clear() {
        churchListCache.evictAll()
        churchDetailsCache.evictAll()
        Log.d(TAG, "Memory cache cleared completely")
    }

}
