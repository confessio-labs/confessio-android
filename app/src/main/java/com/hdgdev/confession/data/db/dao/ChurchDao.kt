package com.hdgdev.confession.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hdgdev.confession.data.db.entity.CachedChurch

@Dao
interface ChurchDao {
    @Query("SELECT * FROM cached_churches WHERE cacheKey = :key")
    suspend fun getChurchesByCacheKey(key: String): List<CachedChurch>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(churches: List<CachedChurch>)

    @Query("DELETE FROM cached_churches")
    suspend fun clearAll()

    @Query("SELECT * FROM cached_churches")
    suspend fun getAll(): List<CachedChurch>

    @Query("DELETE FROM cached_churches WHERE cacheKey IN (:keys)")
    suspend fun deleteByKeys(keys: List<String>)

    @Query("DELETE FROM cached_churches WHERE (:now - timestamp) > :maxAgeMs")
    suspend fun deleteExpired(now: Long, maxAgeMs: Long)
}