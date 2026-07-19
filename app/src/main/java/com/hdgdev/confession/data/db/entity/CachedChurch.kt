package com.hdgdev.confession.data.db.entity

import androidx.room.Entity
import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchConfessionAvailability
import java.time.Instant
import java.util.UUID

@Entity(tableName = "cached_churches", primaryKeys = ["cacheKey", "id"])
data class CachedChurch(
    val id: String,             // UUID.toString()
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val city: String,
    val zipcode: String,
    val confessionAvailability: String,
    val nextConfessionStart: String?,
    val cacheKey: String,       // ex: "geo:48.8566,2.3522"
    val timestamp: Long         // pour expiration future
)

fun CachedChurch.toDomain(): Church = Church(
    id = UUID.fromString(this.id),
    name = this.name,
    latitude = this.latitude,
    longitude = this.longitude,
    address = this.address,
    city = this.city,
    zipcode = this.zipcode,
    confessionAvailability = ChurchConfessionAvailability.valueOf(confessionAvailability),
    nextConfessionStart = nextConfessionStart?.let { encoded ->
        runCatching { Instant.parse(encoded) }.getOrNull()
    }
)
