package com.hdgdev.confession.ui.screen.map

import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchSearchResultSource

interface MapSearchActions {
    fun requestRecenterMap(latitude: Double, longitude: Double)
    fun replaceLoadedChurches(churches: List<Church>)
    fun setSelectedChurch(church: Church?)
    fun setMapDataSource(source: ChurchSearchResultSource)
    fun setMapStatusBanner(banner: StatusBanner?)
    fun getFilterMode(): ConfessionFilterMode
    fun getSavedCameraState(): CameraState?
    fun getUserLocation(): Pair<Double?, Double?>
    fun clearVisibleChurches()
    fun cancelActiveMapLoad()
    fun incrementMapLoadGeneration()
}
