package com.hdgdev.confession.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SearchResult(
    val churches: List<ChurchOut> = emptyList(),
    val websites: List<WebsiteOut> = emptyList(),
    val aggregations: List<AggregationOut> = emptyList()
)