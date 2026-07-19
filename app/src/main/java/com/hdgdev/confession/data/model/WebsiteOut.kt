package com.hdgdev.confession.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
data class WebsiteOut(
    val uuid: UUID,
    val name: String,
    @Json(name = "home_url") val homeUrl: String,
    val events: List<EventOut> = emptyList(),
    @Json(name = "has_more_events") val hasMoreEvents: Boolean = false,
    @Json(name = "reports_count") val reportsCount: List<Map<String, String>> = emptyList(),
    val reports: List<ReportOut> = emptyList()
)