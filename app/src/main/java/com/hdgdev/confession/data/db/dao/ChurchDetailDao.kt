package com.hdgdev.confession.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hdgdev.confession.data.db.entity.CachedChurchDetails

@Dao
interface ChurchDetailsDao {
    @Query("SELECT * FROM cached_church_details WHERE churchId = :churchId")
    suspend fun getChurchDetails(churchId: String): CachedChurchDetails?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(churchDetails: CachedChurchDetails)

    @Query("DELETE FROM cached_church_details")
    suspend fun clearAll()

    @Query("SELECT * FROM cached_church_details")
    suspend fun getAll(): List<CachedChurchDetails>

    @Query("DELETE FROM cached_church_details WHERE churchId IN (:churchIds)")
    suspend fun deleteByChurchIds(churchIds: List<String>)

    @Query("DELETE FROM cached_church_details WHERE (:now - timestamp) > :maxAgeMs")
    suspend fun deleteExpired(now: Long, maxAgeMs: Long)
}