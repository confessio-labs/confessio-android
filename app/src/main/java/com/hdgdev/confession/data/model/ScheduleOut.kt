package com.hdgdev.confession.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ScheduleOut(
    val explanation: String,
    val sources: List<SourceOut> = emptyList()
)