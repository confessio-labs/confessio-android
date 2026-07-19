package com.hdgdev.confession.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchConfessionAvailability
import com.hdgdev.confession.domain.model.ChurchDetails
import java.util.UUID

@Entity(tableName = "cached_church_details")
data class CachedChurchDetails(
    @PrimaryKey val churchId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val city: String,
    val zipcode: String,
    val websiteHomeUrl: String?,
    val schedulesJson: String,
    val timestamp: Long
)

fun CachedChurchDetails.toDomain(): ChurchDetails {
    val schedules = ScheduleJsonAdapter.deserialize(schedulesJson)
    return ChurchDetails(
        church = Church(
            id = UUID.fromString(churchId),
            name = name,
            latitude = latitude,
            longitude = longitude,
            address = address,
            city = city,
            zipcode = zipcode,
            confessionAvailability = if (schedules.isNotEmpty()) {
                ChurchConfessionAvailability.AVAILABLE
            } else {
                ChurchConfessionAvailability.UNAVAILABLE
            }
        ),
        schedules = schedules,
        websiteHomeUrl = websiteHomeUrl
    )
}

fun ChurchDetails.toCached(): CachedChurchDetails = CachedChurchDetails(
    churchId = church.id.toString(),
    name = church.name,
    latitude = church.latitude,
    longitude = church.longitude,
    address = church.address,
    city = church.city,
    zipcode = church.zipcode,
    websiteHomeUrl = websiteHomeUrl,
    schedulesJson = ScheduleJsonAdapter.serialize(schedules),
    timestamp = System.currentTimeMillis()
)
