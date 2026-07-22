package com.hdgdev.confession.ui.screen.map

import android.util.Log
import com.hdgdev.confession.domain.model.AutocompleteSearchResult
import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.model.ChurchSearchResultSource
import com.hdgdev.confession.domain.usecase.AutocompleteUseCase
import com.hdgdev.confession.domain.usecase.GetChurchDetailsUseCase
import com.hdgdev.confession.domain.usecase.GetDioceseChurchesUseCase
import com.hdgdev.confession.domain.usecase.GetNearbyChurchesUseCase
import com.hdgdev.confession.ui.screen.map.util.AutocompleteScorer.findBestAutocompleteSuggestion
import com.hdgdev.confession.ui.screen.map.util.AutocompleteScorer.isChurchSuggestion
import com.hdgdev.confession.ui.screen.map.util.AutocompleteScorer.isDioceseSuggestion
import com.hdgdev.confession.util.UrlUtils
import com.hdgdev.confession.util.GeographyConstants
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

class MapSearchDelegate(
    private val autocompleteUseCase: AutocompleteUseCase,
    private val getNearbyChurchesUseCase: GetNearbyChurchesUseCase,
    private val getDioceseChurchesUseCase: GetDioceseChurchesUseCase,
    private val getChurchDetailsUseCase: GetChurchDetailsUseCase,
    private val coroutineScope: CoroutineScope,
    private val actions: MapSearchActions
) {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _autocompleteSuggestions = MutableStateFlow<List<AutocompleteSearchResult>>(emptyList())
    val autocompleteSuggestions: StateFlow<List<AutocompleteSearchResult>> = _autocompleteSuggestions.asStateFlow()

    private val _isAutocompleteLoading = MutableStateFlow(false)
    val isAutocompleteLoading: StateFlow<Boolean> = _isAutocompleteLoading.asStateFlow()

    private val _isSearchSubmitting = MutableStateFlow(false)
    val isSearchSubmitting: StateFlow<Boolean> = _isSearchSubmitting.asStateFlow()

    private val _searchStatusBanner = MutableStateFlow<StatusBanner?>(null)
    val searchStatusBanner: StateFlow<StatusBanner?> = _searchStatusBanner.asStateFlow()

    private val _isSearchBarVisible = MutableStateFlow(false)
    val isSearchBarVisible: StateFlow<Boolean> = _isSearchBarVisible.asStateFlow()

    private var autocompleteJob: Job? = null
    private var searchJob: Job? = null
    private var submissionGeneration = 0L

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        _searchStatusBanner.value = null
        if (query.isEmpty()) {
            clearSearchSuggestions()
            return
        }

        scheduleAutocomplete(query)
    }

    fun openSearchBar() {
        _isSearchBarVisible.value = true
    }

    fun closeSearchBar() {
        _isSearchBarVisible.value = false
        _searchStatusBanner.value = null
        clearSearchSuggestions()
    }

    fun toggleSearchBarVisibility() {
        if (_isSearchBarVisible.value) {
            closeSearchBar()
        } else {
            openSearchBar()
        }
    }

    fun clearSearchSuggestions() {
        autocompleteJob?.cancel()
        _autocompleteSuggestions.value = emptyList()
        _isAutocompleteLoading.value = false
    }

    private fun scheduleAutocomplete(query: String) {
        autocompleteJob?.cancel()

        val trimmedQuery = query.trim()
        if (trimmedQuery.length < GeographyConstants.MIN_AUTOCOMPLETE_QUERY_LENGTH) {
            _autocompleteSuggestions.value = emptyList()
            _isAutocompleteLoading.value = false
            return
        }

        autocompleteJob = coroutineScope.launch {
            delay(AUTOCOMPLETE_DEBOUNCE_MS)
            fetchAutocompleteSuggestions(trimmedQuery)
        }
    }

    private suspend fun fetchAutocompleteSuggestions(query: String): List<AutocompleteSearchResult> {
        val trimmedQuery = query.trim()
        if (trimmedQuery.length < GeographyConstants.MIN_AUTOCOMPLETE_QUERY_LENGTH) {
            _autocompleteSuggestions.value = emptyList()
            _isAutocompleteLoading.value = false
            return emptyList()
        }

        val (latitude, longitude) = currentAutocompleteLocation()
        _isAutocompleteLoading.value = true

        return try {
            val suggestions = autocompleteUseCase(
                query = trimmedQuery,
                latitude = latitude,
                longitude = longitude
            )

            if (_searchQuery.value.trim() == trimmedQuery) {
                _autocompleteSuggestions.value = suggestions
            }

            suggestions
        } catch (cancellation: CancellationException) {
            if (_searchQuery.value.trim() == trimmedQuery) {
                _isAutocompleteLoading.value = false
            }
            throw cancellation
        } catch (e: Exception) {
            Log.e(TAG, "Autocomplete error for query=$trimmedQuery", e)
            if (_searchQuery.value.trim() == trimmedQuery) {
                _autocompleteSuggestions.value = emptyList()
            }
            emptyList()
        } finally {
            if (_searchQuery.value.trim() == trimmedQuery) {
                _isAutocompleteLoading.value = false
            }
        }
    }

    private fun currentAutocompleteLocation(): Pair<Double?, Double?> {
        val cameraState = actions.getSavedCameraState()
        return when {
            cameraState != null -> cameraState.latitude to cameraState.longitude
            else -> actions.getUserLocation()
        }
    }

    fun onSearchSubmitted() {
        val query = _searchQuery.value.trim()
        if (query.isEmpty()) return

        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            val selectedSuggestion = findBestAutocompleteSuggestion(query, _autocompleteSuggestions.value)
                ?: findBestAutocompleteSuggestion(query, fetchAutocompleteSuggestions(query))

            if (selectedSuggestion == null) {
                _searchStatusBanner.value = StatusBanner(
                    tone = StatusTone.ERROR,
                    messageResId = com.hdgdev.confession.R.string.location_not_found,
                    messageArgs = listOf(query)
                )
                return@launch
            }

            resolveSelectedSuggestion(selectedSuggestion, query)
        }
    }

    fun onAutocompleteSuggestionSelected(item: AutocompleteSearchResult) {
        _searchQuery.value = item.name
        _searchStatusBanner.value = null
        clearSearchSuggestions()

        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            resolveSelectedSuggestion(item, item.name)
        }
    }

    private suspend fun resolveSelectedSuggestion(item: AutocompleteSearchResult, fallbackQuery: String) {
        val generation = ++submissionGeneration
        _isSearchSubmitting.value = true
        _searchStatusBanner.value = null
        actions.setMapStatusBanner(null)
        clearSearchSuggestions()
        actions.incrementMapLoadGeneration()
        actions.cancelActiveMapLoad()
        actions.clearVisibleChurches()

        try {
            when {
                item.isDioceseSuggestion() -> resolveDioceseSuggestion(item, fallbackQuery)
                else -> resolveLocationSuggestion(item, fallbackQuery)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Log.e(TAG, "Search error for ${item.name}", e)
            if (generation == submissionGeneration) {
                _searchStatusBanner.value = StatusBanner(
                    tone = StatusTone.ERROR,
                    messageResId = com.hdgdev.confession.R.string.search_error_generic
                )
            }
        } finally {
            if (generation == submissionGeneration) {
                _isSearchSubmitting.value = false
            }
        }
    }

    private suspend fun resolveDioceseSuggestion(item: AutocompleteSearchResult, fallbackQuery: String) {
        val dioceseId = item.uuid ?: UrlUtils.extractDioceseUuidFromUrl(item.url)
        if (dioceseId == null) {
            resolveLocationSuggestion(item, fallbackQuery)
            return
        }

        val churches = getDioceseChurchesUseCase(
            dioceseId = dioceseId,
            dateFilter = actions.getFilterMode().toDateFilterString(),
            hourMin = GeographyConstants.HOUR_MIN,
            hourMax = GeographyConstants.HOUR_MAX
        )

        item.latitude?.let { latitude ->
            item.longitude?.let { longitude ->
                actions.requestRecenterMap(latitude, longitude)
            }
        }

        actions.setSelectedChurch(null)
        actions.replaceLoadedChurches(churches)
        actions.setMapDataSource(ChurchSearchResultSource.NETWORK)
        actions.setMapStatusBanner(null)

        if (churches.isEmpty()) {
            val (resId, args) = emptySearchMessage(currentMode = actions.getFilterMode(), locationLabel = fallbackQuery)
            _searchStatusBanner.value = StatusBanner(
                tone = StatusTone.INFO,
                messageResId = resId,
                messageArgs = args
            )
        }
    }

    private suspend fun resolveLocationSuggestion(item: AutocompleteSearchResult, fallbackQuery: String) {
        val targetLat = item.latitude
        val targetLng = item.longitude

        if (targetLat == null || targetLng == null) {
            _searchStatusBanner.value = StatusBanner(
                tone = StatusTone.ERROR,
                messageResId = com.hdgdev.confession.R.string.location_not_found,
                messageArgs = listOf(fallbackQuery)
            )
            return
        }

        actions.requestRecenterMap(targetLat, targetLng)

        val halfSpanLat = GeographyConstants.SEARCH_LAT_SPAN / 2.0
        val halfSpanLng = GeographyConstants.SEARCH_LNG_SPAN / 2.0
        val minLat = targetLat - halfSpanLat
        val maxLat = targetLat + halfSpanLat
        val minLng = targetLng - halfSpanLng
        val maxLng = targetLng + halfSpanLng

        val searchResult = getNearbyChurchesUseCase(
            latitude = targetLat,
            longitude = targetLng,
            minLat = minLat,
            minLng = minLng,
            maxLat = maxLat,
            maxLng = maxLng,
            dateFilter = actions.getFilterMode().toDateFilterString(),
            forceRefresh = true,
            hourMin = GeographyConstants.HOUR_MIN,
            hourMax = GeographyConstants.HOUR_MAX
        )

        val itemUuid = item.uuid
        val targetChurch = if (itemUuid != null) {
            searchResult.churches.find { it.id == itemUuid }
                ?: fetchSingleChurchDetails(itemUuid)
        } else {
            null
        }

        if (targetChurch != null) {
            actions.setSelectedChurch(targetChurch)
        } else {
            actions.setSelectedChurch(null)
        }

        actions.replaceLoadedChurches(searchResult.churches)
        actions.setMapDataSource(searchResult.source)
        actions.setMapStatusBanner(null)

        if (searchResult.churches.isEmpty()) {
            val (resId, args) = emptySearchMessage(currentMode = actions.getFilterMode(), locationLabel = item.name)
            _searchStatusBanner.value = StatusBanner(
                tone = StatusTone.INFO,
                messageResId = resId,
                messageArgs = args
            )
        }
    }

    private suspend fun fetchSingleChurchDetails(churchId: UUID): Church? {
        return try {
            getChurchDetailsUseCase(churchId).church
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch church details for $churchId", e)
            null
        }
    }

    private fun emptySearchMessage(currentMode: ConfessionFilterMode, locationLabel: String): Pair<Int, List<Any>> {
        return when (currentMode) {
            ConfessionFilterMode.TODAY -> Pair(com.hdgdev.confession.R.string.no_confession_today_at, listOf(locationLabel))
            ConfessionFilterMode.TOMORROW -> Pair(com.hdgdev.confession.R.string.no_confession_tomorrow_at, listOf(locationLabel))
            ConfessionFilterMode.ALL -> Pair(com.hdgdev.confession.R.string.no_confession_anytime_at, listOf(locationLabel))
        }
    }

    companion object {
        private const val TAG = "MapSearchDelegate"
        private const val AUTOCOMPLETE_DEBOUNCE_MS = 300L
    }
}
