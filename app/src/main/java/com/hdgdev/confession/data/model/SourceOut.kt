package com.hdgdev.confession.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
data class SourceOut(
    @Json(name = "source_type") val sourceType: SourceTypeEnum,
    @Json(name = "parsing_uuid") val parsingUuid: UUID? = null
)