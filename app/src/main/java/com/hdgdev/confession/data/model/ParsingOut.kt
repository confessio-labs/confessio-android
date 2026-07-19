package com.hdgdev.confession.data.model

import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
data class ParsingOut(
    val uuid: UUID,
    val scraping_url: String? = null,
    val image_url: String? = null
)