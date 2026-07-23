package com.hdgdev.confession.data.model

import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchConfessionAvailability
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.time.Instant
import java.time.OffsetDateTime
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

@JsonClass(generateAdapter = true)
data class ChurchOut(
    val uuid: UUID,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val address: String? = null,
    val zipcode: String? = null,
    val city: String? = null,
    val events: List<EventOut> = emptyList(),
    @Json(name = "website_uuid") val websiteUuid: UUID? = null
)

fun ChurchOut.toDomain(
    hasMatchingConfession: Boolean = events.isNotEmpty()
): Church = Church(
    id = uuid,
    name = name,
    latitude = latitude,
    longitude = longitude,
    address = address.orEmpty(),
    city = city.orEmpty(),
    zipcode = zipcode.orEmpty(),
    confessionAvailability = if (hasMatchingConfession) {
        ChurchConfessionAvailability.AVAILABLE
    } else {
        ChurchConfessionAvailability.UNAVAILABLE
    },
    nextConfessionStart = events.mapNotNull { it.start.toInstantOrNull() }.minOrNull()
)

fun String.toInstantOrNull(): Instant? {
    val normalized = this.trim().replace(" ", "T")
    if (normalized.length <= 10) return null

    val hasOffset = normalized.contains("Z") ||
            normalized.substring(10).contains("+") ||
            normalized.substring(10).contains("-")

    return if (hasOffset) {
        runCatching { OffsetDateTime.parse(normalized).toInstant() }
            .recoverCatching { Instant.parse(normalized) }
            .getOrNull()
    } else {
        runCatching { LocalDateTime.parse(normalized).atZone(ZoneId.of("Europe/Paris")).toInstant() }
            .getOrNull()
    }
}
