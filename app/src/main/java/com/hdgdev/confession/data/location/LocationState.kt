package com.hdgdev.confession.data.location

data class Coordinate(val latitude: Double, val longitude: Double)

sealed interface LocationState {
    object NotRequested : LocationState
    object Requesting : LocationState
    object PermissionDenied : LocationState
    object Unavailable : LocationState
    data class Available(
        val coordinate: Coordinate,
        val accuracyMeters: Float? = null,
        val capturedAt: Long = System.currentTimeMillis()
    ) : LocationState
}
