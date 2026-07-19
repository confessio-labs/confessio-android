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
        } catch (e: CancellationException) {
            if (_searchQuery.value.trim() == trimmedQuery) {
                _isAutocompleteLoading.value = false
            }
            throw e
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
        } catch (e: Exception) {
            Log.e(TAG, "Search error for ${item.name}", e)
            _searchStatusBanner.value = StatusBanner(
                tone = StatusTone.ERROR,
                messageResId = com.hdgdev.confession.R.string.search_error_generic
            )
        } finally {
            _isSearchSubmitting.value = false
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
        val exactChurch = resolveExactChurch(item)
        val focusChurch = exactChurch?.church

        val resolvedLocation = when {
            focusChurch != null -> focusChurch.latitude to focusChurch.longitude
            item.latitude != null && item.longitude != null -> item.latitude to item.longitude
            else -> null
        }

        if (resolvedLocation == null) {
            _searchStatusBanner.value = StatusBanner(
                tone = StatusTone.ERROR,
                messageResId = com.hdgdev.confession.R.string.location_not_found,
                messageArgs = listOf(fallbackQuery)
            )
            return
        }

        val (latitude, longitude) = resolvedLocation
        actions.requestRecenterMap(latitude, longitude)

        val searchResult = getNearbyChurchesUseCase(
            latitude = latitude,
            longitude = longitude,
            dateFilter = actions.getFilterMode().toDateFilterString(),
            forceRefresh = true,
            hourMin = GeographyConstants.HOUR_MIN,
            hourMax = GeographyConstants.HOUR_MAX
        )
        val churches = searchResult.churches

        val mergedChurches = if (focusChurch != null && actions.getFilterMode() == ConfessionFilterMode.ALL) {
            val resolvedFocusChurch = churches.firstOrNull { it.id == focusChurch.id } ?: focusChurch
            listOf(resolvedFocusChurch) + churches
        } else {
            churches
        }.distinctBy { it.id }

        actions.replaceLoadedChurches(mergedChurches)
        actions.setSelectedChurch(focusChurch?.let { church ->
            mergedChurches.firstOrNull { it.id == church.id }
                ?: if (actions.getFilterMode() == ConfessionFilterMode.ALL) church else null
        })
        actions.setMapDataSource(searchResult.source)
        actions.setMapStatusBanner(if (searchResult.isCompleteForBounds) {
            null
        } else {
            StatusBanner(
                tone = StatusTone.INFO,
                messageResId = com.hdgdev.confession.R.string.zoom_more_results
            )
        })

        if (mergedChurches.isEmpty()) {
            val (resId, args) = emptyNearbySearchMessage(currentMode = actions.getFilterMode(), locationLabel = fallbackQuery)
            _searchStatusBanner.value = StatusBanner(
                tone = StatusTone.INFO,
                messageResId = resId,
                messageArgs = args
            )
        }
    }

    private suspend fun resolveExactChurch(item: AutocompleteSearchResult) =
        extractChurchUuid(item)?.let { churchUuid ->
            runCatching { getChurchDetailsUseCase(churchUuid) }
                .onFailure { error ->
                    Log.w(TAG, "Unable to resolve church details for suggestion=${item.name}", error)
                }
                .getOrNull()
        }

    private fun extractChurchUuid(item: AutocompleteSearchResult): UUID? {
        if (item.isChurchSuggestion() && item.uuid != null) {
            return item.uuid
        }

        return UrlUtils.extractChurchUuidFromUrl(item.url)
    }

    private fun emptySearchMessage(currentMode: ConfessionFilterMode, locationLabel: String): Pair<Int, List<Any>> {
        val resId = when (currentMode) {
            ConfessionFilterMode.TODAY -> com.hdgdev.confession.R.string.empty_search_today
            ConfessionFilterMode.TOMORROW -> com.hdgdev.confession.R.string.empty_search_tomorrow
            ConfessionFilterMode.ALL -> com.hdgdev.confession.R.string.empty_search_all
        }
        return resId to listOf(locationLabel)
    }

    private fun emptyNearbySearchMessage(currentMode: ConfessionFilterMode, locationLabel: String): Pair<Int, List<Any>> {
        val resId = when (currentMode) {
            ConfessionFilterMode.TODAY -> com.hdgdev.confession.R.string.empty_nearby_search_today
            ConfessionFilterMode.TOMORROW -> com.hdgdev.confession.R.string.empty_nearby_search_tomorrow
            ConfessionFilterMode.ALL -> com.hdgdev.confession.R.string.empty_nearby_search_all
        }
        return resId to listOf(locationLabel)
    }

    companion object {
        private const val TAG = "MapSearchDelegate"
        private const val AUTOCOMPLETE_DEBOUNCE_MS = 300L
    }
}
