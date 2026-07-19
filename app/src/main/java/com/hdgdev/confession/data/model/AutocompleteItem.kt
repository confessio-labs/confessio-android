package com.hdgdev.confession.data.model

import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
data class AutocompleteItem(
    val type: String,
    val name: String,
    val context: String? = null,
    val url: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val uuid: UUID? = null
)

fun AutocompleteItem.toDomain(): com.hdgdev.confession.domain.model.AutocompleteSearchResult =
    com.hdgdev.confession.domain.model.AutocompleteSearchResult(
        type = type,
        name = name,
        context = context,
        url = url,
        latitude = latitude,
        longitude = longitude,
        uuid = uuid
    )