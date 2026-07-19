package com.hdgdev.confession.domain.model

import java.util.UUID

data class AutocompleteSearchResult(
    val type: String,
    val name: String,
    val context: String? = null,
    val url: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val uuid: UUID? = null
)
