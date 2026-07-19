package com.hdgdev.confession.ui.screen.map.util

import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.ui.screen.map.MapBounds
import kotlin.math.sqrt

object MapBoundsCalculator {

    fun MapBounds.expandedBy(ratio: Double): MapBounds {
        val latitudePadding = (maxLat - minLat) * ratio
        val longitudePadding = (maxLng - minLng) * ratio
        return MapBounds(
            minLat = (minLat - latitudePadding).coerceAtLeast(-90.0),
            minLng = (minLng - longitudePadding).coerceAtLeast(-180.0),
            maxLat = (maxLat + latitudePadding).coerceAtMost(90.0),
            maxLng = (maxLng + longitudePadding).coerceAtMost(180.0)
        )
    }

    fun MapBounds.cappedToArea(maxArea: Double): MapBounds {
        val currentArea = area()
        if (currentArea <= 0.0 || currentArea <= maxArea) return this

        val centerLat = (minLat + maxLat) / 2
        val centerLng = (minLng + maxLng) / 2
        val scale = sqrt(maxArea / currentArea)
        val latitudeHalfSpan = ((maxLat - minLat) * scale) / 2
        val longitudeHalfSpan = ((maxLng - minLng) * scale) / 2

        return MapBounds(
            minLat = (centerLat - latitudeHalfSpan).coerceAtLeast(-90.0),
            minLng = (centerLng - longitudeHalfSpan).coerceAtLeast(-180.0),
            maxLat = (centerLat + latitudeHalfSpan).coerceAtMost(90.0),
            maxLng = (centerLng + longitudeHalfSpan).coerceAtMost(180.0)
        )
    }

    fun MapBounds.contains(other: MapBounds): Boolean {
        return minLat <= other.minLat &&
                minLng <= other.minLng &&
                maxLat >= other.maxLat &&
                maxLng >= other.maxLng
    }

    fun MapBounds.contains(church: Church): Boolean {
        return church.latitude in minLat..maxLat &&
                church.longitude in minLng..maxLng
    }
}
