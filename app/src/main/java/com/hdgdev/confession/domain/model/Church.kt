package com.hdgdev.confession.domain.model

import androidx.annotation.Keep
import java.time.Instant
import java.util.UUID

@Keep
enum class ChurchConfessionAvailability {
    AVAILABLE,
    UNAVAILABLE
}

@Keep
data class Church(
    val id: UUID,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val city: String,
    val zipcode: String,
    val confessionAvailability: ChurchConfessionAvailability = ChurchConfessionAvailability.AVAILABLE,
    val nextConfessionStart: Instant? = null
) {
    val hasMatchingConfession: Boolean
        get() = confessionAvailability == ChurchConfessionAvailability.AVAILABLE
}

fun Church.primaryLocationLine(): String {
    return when {
        address.isNotBlank() -> address
        city.isNotBlank() || zipcode.isNotBlank() -> secondaryLocationLine()
        else -> ""
    }
}

fun Church.secondaryLocationLine(): String {
    return listOf(zipcode.takeIf { it.isNotBlank() }, city.takeIf { it.isNotBlank() })
        .joinToString(" ")
}
