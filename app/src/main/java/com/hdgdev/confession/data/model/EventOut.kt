package com.hdgdev.confession.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class EventOut(
    val start: String,
    val end: String? = null,
    @Json(name = "schedules_indices") val schedulesIndices: List<Int> = emptyList(),
    @Json(name = "source_has_been_moderated") val sourceHasBeenModerated: Boolean = false
)
