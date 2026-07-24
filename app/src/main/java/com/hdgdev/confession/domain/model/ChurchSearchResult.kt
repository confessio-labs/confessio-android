package com.hdgdev.confession.domain.model

enum class ChurchSearchResultSource {
    MEMORY_CACHE,
    PERSISTENT_CACHE,
    NETWORK
}

enum class DataFreshness {
    FRESH,
    STALE
}

data class SearchAggregation(
    val type: String,
    val name: String,
    val churchCount: Int,
    val centroidLatitude: Double,
    val centroidLongitude: Double,
    val minLatitude: Double,
    val maxLatitude: Double,
    val minLongitude: Double,
    val maxLongitude: Double
)

data class ChurchSearchResult(
    val churches: List<Church> = emptyList(),
    val aggregations: List<SearchAggregation> = emptyList(),
    val source: ChurchSearchResultSource = ChurchSearchResultSource.NETWORK,
    val freshness: DataFreshness = DataFreshness.FRESH
) {
    val isCompleteForBounds: Boolean
        get() = aggregations.isEmpty()
}

data class ChurchDetailsResult(
    val details: ChurchDetails,
    val source: ChurchSearchResultSource = ChurchSearchResultSource.NETWORK,
    val freshness: DataFreshness = DataFreshness.FRESH
)
