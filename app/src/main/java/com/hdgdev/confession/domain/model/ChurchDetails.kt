package com.hdgdev.confession.domain.model

import androidx.annotation.Keep

@Keep
data class ChurchDetails(
    val church: Church,
    val schedules: List<Schedule> = emptyList(),
    val websiteHomeUrl: String? = null
)

@Keep
data class Schedule(
    val explanation: String,
    val sources: List<ScheduleSource> = emptyList(),
    val quality: ScheduleQuality = ScheduleQuality.LOW,
    val validation: ScheduleValidation = ScheduleValidation.UNVERIFIED
)

@Keep
enum class ScheduleSource {
    PARSING, OCLOCHER
}

@Keep
enum class ScheduleQuality {
    HIGH,
    MEDIUM,
    LOW
}

@Keep
enum class ScheduleValidation {
    VALIDATED,
    UNVERIFIED
}
