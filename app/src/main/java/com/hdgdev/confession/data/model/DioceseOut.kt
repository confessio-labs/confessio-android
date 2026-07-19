package com.hdgdev.confession.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
data class DioceseOut(
    val uuid: UUID,
    val name: String,
    val slug: String,
    @Json(name = "min_latitude") val minLatitude: Double,
    @Json(name = "max_latitude") val maxLatitude: Double,
    @Json(name = "min_longitude") val minLongitude: Double,
    @Json(name = "max_longitude") val maxLongitude: Double
)