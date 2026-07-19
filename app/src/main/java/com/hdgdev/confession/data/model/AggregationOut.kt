package com.hdgdev.confession.data.model

import com.hdgdev.confession.domain.model.SearchAggregation
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AggregationOut(
    val type: String,
    val name: String,
    @Json(name = "church_count") val churchCount: Int,
    @Json(name = "centroid_latitude") val centroidLatitude: Double,
    @Json(name = "centroid_longitude") val centroidLongitude: Double,
    @Json(name = "min_latitude") val minLatitude: Double,
    @Json(name = "max_latitude") val maxLatitude: Double,
    @Json(name = "min_longitude") val minLongitude: Double,
    @Json(name = "max_longitude") val maxLongitude: Double
)

fun AggregationOut.toDomain(): SearchAggregation = SearchAggregation(
    type = type,
    name = name,
    churchCount = churchCount,
    centroidLatitude = centroidLatitude,
    centroidLongitude = centroidLongitude,
    minLatitude = minLatitude,
    maxLatitude = maxLatitude,
    minLongitude = minLongitude,
    maxLongitude = maxLongitude
)
