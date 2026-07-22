package com.hdgdev.confession.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.hdgdev.confession.data.db.entity.CachedChurch

@Dao
abstract class ChurchDao {
    @Query("SELECT * FROM cached_churches WHERE cacheKey = :key")
    abstract suspend fun getChurchesByCacheKey(key: String): List<CachedChurch>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(churches: List<CachedChurch>)

    @Query("DELETE FROM cached_churches WHERE cacheKey = :key")
    abstract suspend fun deleteByCacheKey(key: String)

    @Transaction
    open suspend fun replaceForKey(cacheKey: String, entities: List<CachedChurch>) {
        deleteByCacheKey(cacheKey)
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }

    @Query("DELETE FROM cached_churches")
    abstract suspend fun clearAll()

    @Query("SELECT * FROM cached_churches")
    abstract suspend fun getAll(): List<CachedChurch>

    @Query("DELETE FROM cached_churches WHERE cacheKey IN (:keys)")
    abstract suspend fun deleteByKeys(keys: List<String>)

    @Query("DELETE FROM cached_churches WHERE (:now - timestamp) > :maxAgeMs")
    abstract suspend fun deleteExpired(now: Long, maxAgeMs: Long)
}