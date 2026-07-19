package com.hdgdev.confession.data.model

import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchConfessionAvailability
import com.hdgdev.confession.domain.model.ChurchDetails
import com.hdgdev.confession.domain.model.Schedule
import com.hdgdev.confession.domain.model.ScheduleQuality
import com.hdgdev.confession.domain.model.ScheduleSource
import com.hdgdev.confession.domain.model.ScheduleValidation
import com.squareup.moshi.JsonClass
import java.time.Instant
import java.util.UUID

@JsonClass(generateAdapter = true)
data class ChurchDetailsOut(
    val uuid: UUID,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val address: String? = null,
    val zipcode: String? = null,
    val city: String? = null,
    val website: WebsiteOut,
    val schedules: List<ScheduleOut> = emptyList(),
    val events: List<EventOut> = emptyList(),
    val parsings: List<ParsingOut> = emptyList()
)

fun ChurchDetailsOut.toDomain(): ChurchDetails {
    // The API exposes moderation on events and links each event back to schedules via indices.
    // We collapse that relation into a per-schedule validation flag for the UI.
    val validatedScheduleIndices = events
        .filter { it.sourceHasBeenModerated }
        .flatMap { it.schedulesIndices }
        .toSet()

    return ChurchDetails(
        church = Church(
            id = uuid,
            name = name,
            latitude = latitude,
            longitude = longitude,
            address = address.orEmpty(),
            city = city.orEmpty(),
            zipcode = zipcode.orEmpty(),
            confessionAvailability = if (schedules.isNotEmpty()) {
                ChurchConfessionAvailability.AVAILABLE
            } else {
                ChurchConfessionAvailability.UNAVAILABLE
            },
            nextConfessionStart = events.mapNotNull { it.start.toInstantOrNull() }.minOrNull()
        ),
        schedules = schedules.mapIndexed { index, scheduleOut ->
            scheduleOut.toDomain(isValidated = index in validatedScheduleIndices)
        },
        websiteHomeUrl = website.homeUrl
    )
}

fun ScheduleOut.toDomain(isValidated: Boolean): Schedule {
    val mappedSources = sources.map {
        when (it.sourceType) {
            SourceTypeEnum.PARSING -> ScheduleSource.PARSING
            SourceTypeEnum.OCLOCHER -> ScheduleSource.OCLOCHER
        }
    }

    return Schedule(
        explanation = explanation,
        sources = mappedSources,
        quality = deriveScheduleQuality(
            sources = mappedSources,
            isValidated = isValidated
        ),
        validation = if (isValidated) {
            ScheduleValidation.VALIDATED
        } else {
            ScheduleValidation.UNVERIFIED
        }
    )
}

private fun deriveScheduleQuality(
    sources: List<ScheduleSource>,
    isValidated: Boolean
): ScheduleQuality {
    if (isValidated) return ScheduleQuality.HIGH

    val distinctSources = sources.distinct()
    return when {
        distinctSources.size >= 2 -> ScheduleQuality.HIGH
        distinctSources.contains(ScheduleSource.OCLOCHER) -> ScheduleQuality.MEDIUM
        distinctSources.contains(ScheduleSource.PARSING) -> ScheduleQuality.LOW
        else -> ScheduleQuality.LOW
    }
}
