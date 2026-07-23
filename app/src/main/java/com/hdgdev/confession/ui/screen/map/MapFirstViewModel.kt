package com.hdgdev.confession.ui.screen.map

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hdgdev.confession.domain.model.AutocompleteSearchResult
import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchSearchResultSource
import com.hdgdev.confession.domain.usecase.AutocompleteUseCase
import com.hdgdev.confession.ui.screen.map.util.MapBoundsCalculator.expandedBy
import com.hdgdev.confession.ui.screen.map.util.MapBoundsCalculator.cappedToArea
import com.hdgdev.confession.ui.screen.map.util.MapBoundsCalculator.contains
import com.hdgdev.confession.ui.screen.map.util.AutocompleteScorer.findBestAutocompleteSuggestion
import com.hdgdev.confession.ui.screen.map.util.AutocompleteScorer.normalizeSearchText
import com.hdgdev.confession.ui.screen.map.util.AutocompleteScorer.isChurchSuggestion
import com.hdgdev.confession.ui.screen.map.util.AutocompleteScorer.isDioceseSuggestion
import com.hdgdev.confession.domain.usecase.GetChurchDetailsUseCase
import com.hdgdev.confession.domain.usecase.GetDioceseChurchesUseCase
import com.hdgdev.confession.domain.usecase.GetNearbyChurchesUseCase
import com.hdgdev.confession.util.UrlUtils
import com.hdgdev.confession.util.GeographyConstants
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.sqrt
import javax.inject.Inject

private const val TAG = "MapFirstViewModel"

enum class StatusTone {
    INFO,
    WARNING,
    ERROR
}

data class StatusBanner(
    val message: String = "",
    val tone: StatusTone,
    val messageResId: Int? = null,
    val messageArgs: List<Any> = emptyList()
)

enum class ConfessionFilterMode {
    TODAY,
    TOMORROW,
    ALL;

    fun next(): ConfessionFilterMode {
        return when (this) {
            TODAY -> TOMORROW
            TOMORROW -> ALL
            ALL -> TODAY
        }
    }
}

fun ConfessionFilterMode.toDateFilterString(zoneId: java.time.ZoneId = java.time.ZoneId.of("Europe/Paris")): String? {
    val today = LocalDate.now(zoneId)
    return when (this) {
        ConfessionFilterMode.TODAY ->
            today.format(DateTimeFormatter.ISO_LOCAL_DATE)

        ConfessionFilterMode.TOMORROW ->
            today.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)

        ConfessionFilterMode.ALL -> null
    }
}

data class MapUiState(
    val churches: List<Church> = emptyList(),
    val visibleChurches: List<Church> = emptyList(),
    val selectedChurch: Church? = null,
    val filterMode: ConfessionFilterMode = ConfessionFilterMode.TODAY,
    val isLoading: Boolean = false,
    val isManualRefreshInProgress: Boolean = false,
    val statusBanner: StatusBanner? = null,
    val dataSource: ChurchSearchResultSource? = null,
    val dataFreshness: com.hdgdev.confession.domain.model.DataFreshness = com.hdgdev.confession.domain.model.DataFreshness.FRESH,
    val resultCount: Int = 0,
    val hasViewportBounds: Boolean = false
)

data class SearchUiState(
    val query: String = "",
    val autocompleteSuggestions: List<AutocompleteSearchResult> = emptyList(),
    val isAutocompleteLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val statusBanner: StatusBanner? = null,
    val isSearchBarVisible: Boolean = false
)

data class MapViewportUiState(
    val centerLatitude: Double? = null,
    val centerLongitude: Double? = null,
    val shouldRecenterMap: Boolean = false,
    val savedCameraState: CameraState? = null
)

data class MapFirstUiState(
    val map: MapUiState = MapUiState(),
    val search: SearchUiState = SearchUiState(),
    val viewport: MapViewportUiState = MapViewportUiState()
) {
    val isBusy: Boolean
        get() = map.isLoading || search.isSubmitting
}

data class MapBounds(
    val minLat: Double,
    val minLng: Double,
    val maxLat: Double,
    val maxLng: Double
) {
    fun isValid(): Boolean {
        return minLat < maxLat && minLng < maxLng &&
                minLat >= -90 && maxLat <= 90 &&
                minLng >= -180 && maxLng <= 180
    }

    fun area(): Double {
        return (maxLat - minLat) * (maxLng - minLng)
    }

    override fun toString(): String {
        return "Bounds(S=$minLat, W=$minLng, N=$maxLat, E=$maxLng, area=${area()})"
    }
}

private data class LoadedMapState(
    val churches: LinkedHashMap<UUID, Church> = linkedMapOf(),
    val loadedBounds: MutableList<MapBounds> = mutableListOf()
)

private enum class MapLoadTrigger {
    VIEWPORT,
    MANUAL_REFRESH,
    FILTER_TOGGLE
}

private data class PendingMapLoadRequest(
    val bounds: MapBounds,
    val forceReload: Boolean = false,
    val trigger: MapLoadTrigger = MapLoadTrigger.VIEWPORT
)

private data class MapPrimaryState(
    val churches: List<Church>,
    val visibleChurches: List<Church>,
    val selectedChurch: Church?,
    val filterMode: ConfessionFilterMode,
    val isLoading: Boolean,
    val isManualRefreshInProgress: Boolean
)

private data class MapSecondaryState(
    val statusBanner: StatusBanner?,
    val dataSource: ChurchSearchResultSource?,
    val hasViewportBounds: Boolean
)

private data class SearchPrimaryState(
    val query: String,
    val autocompleteSuggestions: List<AutocompleteSearchResult>,
    val isAutocompleteLoading: Boolean,
    val isSubmitting: Boolean
)

@HiltViewModel
class MapFirstViewModel @Inject constructor(
    private val getNearbyChurchesUseCase: GetNearbyChurchesUseCase,
    private val autocompleteUseCase: AutocompleteUseCase,
    private val getChurchDetailsUseCase: GetChurchDetailsUseCase,
    private val getDioceseChurchesUseCase: GetDioceseChurchesUseCase
) : ViewModel() {

    private val _churches = MutableStateFlow<List<Church>>(emptyList())
    private val _visibleChurches = MutableStateFlow<List<Church>>(emptyList())
    private val _selectedChurch = MutableStateFlow<Church?>(null)
    private val _filterMode = MutableStateFlow(ConfessionFilterMode.TODAY)
    private val _isMapLoading = MutableStateFlow(false)
    private val _isManualRefreshInProgress = MutableStateFlow(false)
    private val _mapStatusBanner = MutableStateFlow<StatusBanner?>(null)
    private val _mapDataSource = MutableStateFlow<ChurchSearchResultSource?>(null)
    private val _hasViewportBounds = MutableStateFlow(false)

    private val _centerLatitude = MutableStateFlow<Double?>(null)
    private val _centerLongitude = MutableStateFlow<Double?>(null)
    private val _shouldRecenterMap = MutableStateFlow(false)
    private val _userLatitude = MutableStateFlow<Double?>(null)
    private val _userLongitude = MutableStateFlow<Double?>(null)
    private val _savedCameraState = MutableStateFlow<CameraState?>(null)

    private val searchActions = object : MapSearchActions {
        override fun requestRecenterMap(latitude: Double, longitude: Double) {
            this@MapFirstViewModel.requestRecenterMap(latitude, longitude)
        }

        override fun replaceLoadedChurches(churches: List<Church>) {
            this@MapFirstViewModel.replaceLoadedChurches(churches)
        }

        override fun setSelectedChurch(church: Church?) {
            _selectedChurch.value = church
        }

        override fun setMapDataSource(source: ChurchSearchResultSource) {
            _mapDataSource.value = source
        }

        override fun setMapStatusBanner(banner: StatusBanner?) {
            _mapStatusBanner.value = banner
        }

        override fun getFilterMode(): ConfessionFilterMode {
            return _filterMode.value
        }

        override fun getSavedCameraState(): CameraState? {
            return _savedCameraState.value
        }

        override fun getUserLocation(): Pair<Double?, Double?> {
            return _userLatitude.value to _userLongitude.value
        }

        override fun clearVisibleChurches() {
            clearLoadedMapData(clearVisibleChurches = true)
        }

        override fun cancelActiveMapLoad() {
            activeMapLoadJob?.cancel()
        }

        override fun incrementMapLoadGeneration() {
            mapLoadGeneration++
        }
    }

    val searchDelegate = MapSearchDelegate(
        autocompleteUseCase = autocompleteUseCase,
        getNearbyChurchesUseCase = getNearbyChurchesUseCase,
        getDioceseChurchesUseCase = getDioceseChurchesUseCase,
        getChurchDetailsUseCase = getChurchDetailsUseCase,
        coroutineScope = viewModelScope,
        actions = searchActions
    )

    val uiState: StateFlow<MapFirstUiState> = combine(
        combine(
            _churches,
            _visibleChurches,
            _selectedChurch,
            _filterMode,
            _isMapLoading,
            _isManualRefreshInProgress
        ) { array ->
            MapPrimaryState(
                churches = array[0] as List<Church>,
                visibleChurches = array[1] as List<Church>,
                selectedChurch = array[2] as Church?,
                filterMode = array[3] as ConfessionFilterMode,
                isLoading = array[4] as Boolean,
                isManualRefreshInProgress = array[5] as Boolean
            )
        },
        combine(
            _mapStatusBanner,
            _mapDataSource,
            _hasViewportBounds
        ) { mapStatusBanner, mapDataSource, hasViewportBounds ->
            MapSecondaryState(
                statusBanner = mapStatusBanner,
                dataSource = mapDataSource,
                hasViewportBounds = hasViewportBounds
            )
        },
        combine(
            combine(
                searchDelegate.searchQuery,
                searchDelegate.autocompleteSuggestions,
                searchDelegate.isAutocompleteLoading,
                searchDelegate.isSearchSubmitting
            ) { query, suggestions, isAutocompleteLoading, isSearchSubmitting ->
                SearchPrimaryState(
                    query = query,
                    autocompleteSuggestions = suggestions,
                    isAutocompleteLoading = isAutocompleteLoading,
                    isSubmitting = isSearchSubmitting
                )
            },
            searchDelegate.searchStatusBanner,
            searchDelegate.isSearchBarVisible
        ) { searchPrimaryState, searchStatusBanner, isSearchBarVisible ->
            SearchUiState(
                query = searchPrimaryState.query,
                autocompleteSuggestions = searchPrimaryState.autocompleteSuggestions,
                isAutocompleteLoading = searchPrimaryState.isAutocompleteLoading,
                isSubmitting = searchPrimaryState.isSubmitting,
                statusBanner = searchStatusBanner,
                isSearchBarVisible = isSearchBarVisible
            )
        },
        combine(
            _centerLatitude,
            _centerLongitude,
            _shouldRecenterMap,
            _savedCameraState
        ) { centerLatitude, centerLongitude, shouldRecenterMap, savedCameraState ->
            MapViewportUiState(
                centerLatitude = centerLatitude,
                centerLongitude = centerLongitude,
                shouldRecenterMap = shouldRecenterMap,
                savedCameraState = savedCameraState
            )
        }
    ) { mapPrimaryState, mapSecondaryState, searchState, viewportState ->
        val churches = mapPrimaryState.churches
        val visibleChurches = mapPrimaryState.visibleChurches
        val selectedChurch = mapPrimaryState.selectedChurch

        val sortedChurches = if (selectedChurch != null) {
            val selected = churches.find { it.id == selectedChurch.id }
            if (selected != null) {
                listOf(selected) + churches.filter { it.id != selected.id }
            } else {
                churches
            }
        } else {
            churches
        }

        val sortedVisibleChurches = if (selectedChurch != null) {
            val selected = visibleChurches.find { it.id == selectedChurch.id }
            if (selected != null) {
                listOf(selected) + visibleChurches.filter { it.id != selected.id }
            } else {
                visibleChurches
            }
        } else {
            visibleChurches
        }

        MapFirstUiState(
            map = MapUiState(
                churches = sortedChurches,
                visibleChurches = sortedVisibleChurches,
                selectedChurch = selectedChurch,
                filterMode = mapPrimaryState.filterMode,
                isLoading = mapPrimaryState.isLoading,
                isManualRefreshInProgress = mapPrimaryState.isManualRefreshInProgress,
                statusBanner = mapSecondaryState.statusBanner,
                dataSource = mapSecondaryState.dataSource,
                resultCount = sortedVisibleChurches.size,
                hasViewportBounds = mapSecondaryState.hasViewportBounds
            ),
            search = searchState,
            viewport = viewportState
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MapFirstUiState())

    private var viewportDebounceJob: Job? = null
    private var activeMapLoadJob: Job? = null
    private var transientMapBannerJob: Job? = null
    private val todayMapState = LoadedMapState()
    private val tomorrowMapState = LoadedMapState()
    private val allChurchesMapState = LoadedMapState()
    private var pendingBounds: MapBounds? = null
    private var queuedMapLoadRequest: PendingMapLoadRequest? = null
    private var mapLoadGeneration: Long = 0L
    private var isNetworkAvailable: Boolean = true

    companion object {
        private const val DEBOUNCE_MS = 250L
        private const val AUTOCOMPLETE_DEBOUNCE_MS = 250L
        private const val FETCH_PADDING_RATIO = 0.10
        private const val CACHE_GUARD_PADDING_RATIO = 0.0
        private const val MAX_AREA = 1000.0
    }

    fun onSearchQueryChanged(query: String) = searchDelegate.onSearchQueryChanged(query)

    fun openSearchBar() = searchDelegate.openSearchBar()

    fun closeSearchBar() = searchDelegate.closeSearchBar()

    fun toggleSearchBarVisibility() = searchDelegate.toggleSearchBarVisibility()

    fun onSearchSubmitted() = searchDelegate.onSearchSubmitted()

    fun onAutocompleteSuggestionSelected(item: AutocompleteSearchResult) = searchDelegate.onAutocompleteSuggestionSelected(item)

    fun clearSearchSuggestions() = searchDelegate.clearSearchSuggestions()

    fun onUserLocationAvailable(latitude: Double, longitude: Double) {
        _userLatitude.value = latitude
        _userLongitude.value = longitude
    }

    fun onOnlineStateChanged(isOnline: Boolean) {
        isNetworkAvailable = isOnline
        if (!isOnline) {
            _mapStatusBanner.value = StatusBanner(
                tone = StatusTone.WARNING,
                messageResId = com.hdgdev.confession.R.string.offline_fallback_message
            )
        } else {
            if (_mapStatusBanner.value?.messageResId == com.hdgdev.confession.R.string.offline_fallback_message) {
                _mapStatusBanner.value = null
            }
            pendingBounds?.let { bounds ->
                enqueueMapLoad(bounds = bounds, trigger = MapLoadTrigger.VIEWPORT)
            }
        }
    }

    fun onMapBoundsChanged(minLat: Double, minLng: Double, maxLat: Double, maxLng: Double) {
        val newBounds = MapBounds(minLat, minLng, maxLat, maxLng)

        Log.d(TAG, "onMapBoundsChanged: $newBounds")

        if (!newBounds.isValid()) {
            Log.w(TAG, "Invalid bounds, ignoring")
            return
        }

        pendingBounds = newBounds
        _hasViewportBounds.value = true
        syncVisibleChurches()

        viewportDebounceJob?.cancel()
        viewportDebounceJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            pendingBounds?.let { bounds ->
                enqueueMapLoad(bounds = bounds, trigger = MapLoadTrigger.VIEWPORT)
            }
        }
    }

    fun onCameraStateChanged(cameraState: CameraState) {
        Log.d(TAG, "Camera state saved: ${cameraState.latitude}, ${cameraState.longitude}, zoom=${cameraState.zoom}")
        _savedCameraState.value = cameraState
    }

    fun onChurchSelected(church: Church?) {
        Log.d(TAG, "Church selected: ${church?.name}")
        _selectedChurch.value = church
    }

    fun clearSelection() {
        _selectedChurch.value = null
    }

    fun cycleConfessionFilter() {
        mapLoadGeneration++
        viewportDebounceJob?.cancel()
        activeMapLoadJob?.cancel()
        queuedMapLoadRequest = null

        _filterMode.value = _filterMode.value.next()
        _selectedChurch.value = null
        _mapStatusBanner.value = null
        syncVisibleChurches()

        pendingBounds?.let { bounds ->
            enqueueMapLoad(
                bounds = bounds,
                forceReload = false,
                trigger = MapLoadTrigger.FILTER_TOGGLE
            )
        }
    }

    fun forceReloadCurrentMapArea() {
        val bounds = pendingBounds ?: return
        mapStateFor(_filterMode.value).loadedBounds.clear()
        _mapStatusBanner.value = null
        enqueueMapLoad(
            bounds = bounds,
            forceReload = true,
            trigger = MapLoadTrigger.MANUAL_REFRESH
        )
    }

    fun onMapRecentered() {
        _shouldRecenterMap.value = false
    }

    fun requestRecenterMap(latitude: Double, longitude: Double) {
        _centerLatitude.value = latitude
        _centerLongitude.value = longitude
        _shouldRecenterMap.value = true
    }

    private fun enqueueMapLoad(
        bounds: MapBounds,
        forceReload: Boolean = false,
        trigger: MapLoadTrigger
    ) {
        val request = PendingMapLoadRequest(
            bounds = bounds,
            forceReload = forceReload,
            trigger = trigger
        )

        if (activeMapLoadJob?.isActive == true) {
            queuedMapLoadRequest = PendingMapLoadRequest(
                bounds = request.bounds,
                forceReload = request.forceReload || (queuedMapLoadRequest?.forceReload == true),
                trigger = mergeMapLoadTrigger(
                    queuedMapLoadRequest?.trigger,
                    request.trigger
                )
            )
            return
        }

        activeMapLoadJob = viewModelScope.launch {
            try {
                loadChurchesInBounds(
                    bounds = request.bounds,
                    forceReload = request.forceReload,
                    trigger = request.trigger
                )
            } catch (_: CancellationException) {
                Log.d(TAG, "Map load cancelled")
            } finally {
                activeMapLoadJob = null
                val nextRequest = queuedMapLoadRequest
                queuedMapLoadRequest = null
                if (nextRequest != null) {
                    enqueueMapLoad(
                        bounds = nextRequest.bounds,
                        forceReload = nextRequest.forceReload,
                        trigger = nextRequest.trigger
                    )
                }
            }
        }
    }

    private suspend fun loadChurchesInBounds(
        bounds: MapBounds,
        forceReload: Boolean = false,
        trigger: MapLoadTrigger
    ) {
        Log.d(TAG, "loadChurchesInBounds: $bounds")
        val loadGeneration = mapLoadGeneration
        val filterMode = _filterMode.value
        val mapState = mapStateFor(filterMode)

        val guardedBounds = bounds.expandedBy(CACHE_GUARD_PADDING_RATIO)
        if (!forceReload && mapState.loadedBounds.any { it.contains(guardedBounds) }) {
            Log.d(TAG, "Viewport still comfortably inside already loaded bounds, skipping reload")
            return
        }

        if (bounds.area() > MAX_AREA) {
            _mapStatusBanner.value = StatusBanner(
                tone = StatusTone.WARNING,
                messageResId = if (mapState.churches.isEmpty()) {
                    com.hdgdev.confession.R.string.zoom_to_see_churches
                } else {
                    com.hdgdev.confession.R.string.zoom_to_see_more_churches
                }
            )
            return
        }

        _isMapLoading.value = true
        _isManualRefreshInProgress.value = trigger == MapLoadTrigger.MANUAL_REFRESH
        _mapStatusBanner.value = null

        try {
            val dateFilter = filterMode.toDateFilterString()
            val fetchBounds = bounds
                .expandedBy(FETCH_PADDING_RATIO)
                .cappedToArea(MAX_AREA)

            Log.d(
                TAG,
                "Calling API with buffered bounds: $fetchBounds for viewport=$bounds, dateFilter: $dateFilter, hourMin=${GeographyConstants.HOUR_MIN}, hourMax=${GeographyConstants.HOUR_MAX}"
            )

            val searchResult = getNearbyChurchesUseCase(
                minLat = fetchBounds.minLat,
                minLng = fetchBounds.minLng,
                maxLat = fetchBounds.maxLat,
                maxLng = fetchBounds.maxLng,
                dateFilter = dateFilter,
                forceRefresh = forceReload,
                hourMin = GeographyConstants.HOUR_MIN,
                hourMax = GeographyConstants.HOUR_MAX
            )
            val churches = searchResult.churches

            Log.d(
                TAG,
                "API returned ${churches.size} churches and ${searchResult.aggregations.size} aggregations"
            )

            if (loadGeneration != mapLoadGeneration || filterMode != _filterMode.value) {
                Log.d(TAG, "Ignoring stale map response for outdated generation=$loadGeneration")
                return
            }

            mergeLoadedChurches(churches, filterMode)
            _mapDataSource.value = searchResult.source

            if (searchResult.isCompleteForBounds) {
                addLoadedBounds(fetchBounds, filterMode)
                _mapStatusBanner.value = if (churches.isEmpty() && mapStateFor(filterMode).churches.isEmpty()) {
                    StatusBanner(
                        tone = StatusTone.INFO,
                        messageResId = emptyZoneMessage(filterMode)
                    )
                } else if (searchResult.freshness == com.hdgdev.confession.domain.model.DataFreshness.STALE) {
                    StatusBanner(
                        tone = StatusTone.WARNING,
                        messageResId = com.hdgdev.confession.R.string.offline_fallback_message
                    )
                } else {
                    null
                }
            } else {
                _mapStatusBanner.value = if (searchResult.freshness == com.hdgdev.confession.domain.model.DataFreshness.STALE) {
                    StatusBanner(
                        tone = StatusTone.WARNING,
                        messageResId = com.hdgdev.confession.R.string.offline_fallback_message
                    )
                } else {
                    StatusBanner(
                        tone = StatusTone.INFO,
                        messageResId = com.hdgdev.confession.R.string.zoom_more_results
                    )
                }
            }

            if (trigger == MapLoadTrigger.FILTER_TOGGLE &&
                _mapStatusBanner.value == null &&
                mapStateFor(filterMode).churches.isNotEmpty()
            ) {
                showTransientMapBanner(filterAppliedMessage(filterMode))
            }

        } catch (e: CancellationException) {
            Log.d(TAG, "Map load cancelled before completion")
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error loading churches", e)
            _mapStatusBanner.value = StatusBanner(
                message = "Erreur de chargement: ${e.message}",
                tone = StatusTone.ERROR
            )
        } finally {
            _isMapLoading.value = false
            _isManualRefreshInProgress.value = false
        }
    }





    private fun emptyZoneMessage(mode: ConfessionFilterMode): Int {
        return when (mode) {
            ConfessionFilterMode.TODAY -> com.hdgdev.confession.R.string.empty_zone_today
            ConfessionFilterMode.TOMORROW -> com.hdgdev.confession.R.string.empty_zone_tomorrow
            ConfessionFilterMode.ALL -> com.hdgdev.confession.R.string.empty_zone_all
        }
    }

    private fun filterAppliedMessage(mode: ConfessionFilterMode): Int {
        return when (mode) {
            ConfessionFilterMode.TODAY -> com.hdgdev.confession.R.string.filter_applied_today
            ConfessionFilterMode.TOMORROW -> com.hdgdev.confession.R.string.filter_applied_tomorrow
            ConfessionFilterMode.ALL -> com.hdgdev.confession.R.string.filter_applied_all
        }
    }

    private fun showTransientMapBanner(messageResId: Int, tone: StatusTone = StatusTone.INFO) {
        transientMapBannerJob?.cancel()
        transientMapBannerJob = viewModelScope.launch {
            _mapStatusBanner.value = StatusBanner(tone = tone, messageResId = messageResId)
            delay(1800)
            if (_mapStatusBanner.value?.messageResId == messageResId) {
                _mapStatusBanner.value = null
            }
        }
    }

    private fun mapStateFor(mode: ConfessionFilterMode): LoadedMapState {
        return when (mode) {
            ConfessionFilterMode.TODAY -> todayMapState
            ConfessionFilterMode.TOMORROW -> tomorrowMapState
            ConfessionFilterMode.ALL -> allChurchesMapState
        }
    }

    private fun syncVisibleChurches() {
        val visibleBounds = pendingBounds
        val allChurches = mapStateFor(_filterMode.value)
            .churches
            .values
            .toList()

        if (_churches.value != allChurches) {
            _churches.value = allChurches
        }

        val visibleChurches = allChurches.filter { church -> visibleBounds?.contains(church) ?: true }
        _visibleChurches.value = visibleChurches
    }

    private fun replaceLoadedChurches(
        churches: List<Church>,
        filterMode: ConfessionFilterMode = _filterMode.value
    ) {
        val mapState = mapStateFor(filterMode)
        mapState.churches.clear()
        churches.forEach { church ->
            mapState.churches[church.id] = church
        }
        mapState.loadedBounds.clear()
        if (filterMode == _filterMode.value) {
            syncVisibleChurches()
        }
    }

    private fun mergeLoadedChurches(
        churches: List<Church>,
        filterMode: ConfessionFilterMode = _filterMode.value
    ) {
        val mapState = mapStateFor(filterMode)
        churches.forEach { church ->
            mapState.churches[church.id] = church
        }
        if (filterMode == _filterMode.value) {
            syncVisibleChurches()
        }
    }

    private fun addLoadedBounds(
        bounds: MapBounds,
        filterMode: ConfessionFilterMode = _filterMode.value
    ) {
        val loadedBounds = mapStateFor(filterMode).loadedBounds
        loadedBounds += bounds
        if (loadedBounds.size > 24) {
            loadedBounds.removeAt(0)
        }
    }

    private fun clearLoadedMapData(clearVisibleChurches: Boolean = false) {
        todayMapState.churches.clear()
        todayMapState.loadedBounds.clear()
        tomorrowMapState.churches.clear()
        tomorrowMapState.loadedBounds.clear()
        allChurchesMapState.churches.clear()
        allChurchesMapState.loadedBounds.clear()
        _mapDataSource.value = null
        if (clearVisibleChurches) {
            _churches.value = emptyList()
            _visibleChurches.value = emptyList()
        }
    }



    private fun mergeMapLoadTrigger(
        current: MapLoadTrigger?,
        incoming: MapLoadTrigger
    ): MapLoadTrigger {
        return when {
            incoming == MapLoadTrigger.MANUAL_REFRESH || current == MapLoadTrigger.MANUAL_REFRESH ->
                MapLoadTrigger.MANUAL_REFRESH

            incoming == MapLoadTrigger.FILTER_TOGGLE || current == MapLoadTrigger.FILTER_TOGGLE ->
                MapLoadTrigger.FILTER_TOGGLE

            else -> MapLoadTrigger.VIEWPORT
        }
    }


}
