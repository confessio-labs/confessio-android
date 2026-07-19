package com.hdgdev.confession.ui.screen.map

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.hdgdev.confession.ui.component.ChurchListBottomSheet
import com.hdgdev.confession.ui.component.MapFirstSearchBar
import com.hdgdev.confession.ui.screen.map.component.MapFloatingLocationButton
import com.hdgdev.confession.ui.screen.map.component.SelectedChurchQuickPreview
import com.hdgdev.confession.ui.screen.map.component.MapStatusOverlay
import com.hdgdev.confession.ui.screen.map.component.MapTopControls
import com.hdgdev.confession.util.LocationHelper
import com.hdgdev.confession.util.NetworkUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapFirstScreen(
    onChurchDetailClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onConfessionClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MapFirstViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val isOnline by remember(context) {
        NetworkUtils.observeOnlineState(context)
    }.collectAsStateWithLifecycle(initialValue = remember(context) { NetworkUtils.hasNetworkConnection(context) })

    var locationClient by remember { mutableStateOf<FusedLocationProviderClient?>(null) }
    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    val bottomSheetState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded
        )
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                loadUserLocation(context, locationClient) { lat, lng ->
                    userLocation = lat to lng
                }
            } else {
                userLocation = com.hdgdev.confession.util.GeographyConstants.PARIS_LAT to com.hdgdev.confession.util.GeographyConstants.PARIS_LNG
            }
        }
    )

    LaunchedEffect(Unit) {
        locationClient = LocationServices.getFusedLocationProviderClient(context)
        if (LocationHelper.hasLocationPermission(context)) {
            loadUserLocation(context, locationClient) { lat, lng ->
                userLocation = lat to lng
            }
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    LaunchedEffect(userLocation) {
        userLocation?.let { (lat, lng) ->
            viewModel.onUserLocationAvailable(lat, lng)
        }
    }

    LaunchedEffect(isOnline) {
        viewModel.onOnlineStateChanged(isOnline)
    }
        ChurchListBottomSheet(
            churches = uiState.map.visibleChurches,
            isLoading = uiState.isBusy,
            selectedChurch = uiState.map.selectedChurch,
            onChurchClick = { church ->
                if (uiState.map.selectedChurch?.id == church.id) {
                    viewModel.clearSelection()
                } else {
                    viewModel.onChurchSelected(church)
                }
            },
            onClearSelection = viewModel::clearSelection,
            onChurchDetailClick = onChurchDetailClick,
            scaffoldState = bottomSheetState,
            modifier = modifier
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                MapFirstMapView(
                    churches = uiState.map.churches,
                    selectedChurch = uiState.map.selectedChurch,
                    userLocation = userLocation,
                    centerLocation = if (uiState.viewport.shouldRecenterMap) {
                        uiState.viewport.centerLatitude?.let { lat ->
                            uiState.viewport.centerLongitude?.let { lng -> lat to lng }
                        }
                    } else {
                        null
                    },
                    initialCameraState = uiState.viewport.savedCameraState,
                    shouldRecenter = uiState.viewport.shouldRecenterMap,
                    onRecentered = viewModel::onMapRecentered,
                    onChurchClick = { church ->
                        if (uiState.map.selectedChurch?.id == church.id) {
                            viewModel.clearSelection()
                        } else {
                            viewModel.onChurchSelected(church)
                            coroutineScope.launch {
                                bottomSheetState.bottomSheetState.partialExpand()
                            }
                        }
                    },
                    onMapBoundsChanged = viewModel::onMapBoundsChanged,
                    onCameraStateChanged = viewModel::onCameraStateChanged,
                    onMapClick = {
                        viewModel.clearSelection()
                        viewModel.clearSearchSuggestions()
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.fillMaxSize()
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 8.dp)
                ) {
                    if (uiState.search.isSearchBarVisible) {
                        MapFirstSearchBar(
                            query = uiState.search.query,
                            suggestions = uiState.search.autocompleteSuggestions,
                            isAutocompleteLoading = uiState.search.isAutocompleteLoading,
                            isSubmitting = uiState.search.isSubmitting,
                            onQueryChange = viewModel::onSearchQueryChanged,
                            onSearch = {
                                viewModel.onSearchSubmitted()
                                focusManager.clearFocus()
                            },
                            onSuggestionClick = { suggestion ->
                                viewModel.onAutocompleteSuggestionSelected(suggestion)
                                focusManager.clearFocus()
                            }
                        )
                    }

                    MapTopControls(
                        uiState = uiState,
                        onToggleFilter = viewModel::cycleConfessionFilter,
                        onRefresh = {
                            if (uiState.map.hasViewportBounds && !uiState.search.isSubmitting) {
                                viewModel.forceReloadCurrentMapArea()
                            }
                        },
                        onConfessionClick = onConfessionClick,
                        onSettingsClick = onSettingsClick
                    )
                }

                MapFloatingLocationButton(
                    userLocation = userLocation,
                    isSearchBarVisible = uiState.search.isSearchBarVisible,
                    onToggleSearchBar = {
                        if (uiState.search.isSearchBarVisible) {
                            focusManager.clearFocus()
                        }
                        viewModel.toggleSearchBarVisibility()
                    },
                    onRecenterMap = viewModel::requestRecenterMap,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )

                uiState.map.selectedChurch?.let { church ->
                    SelectedChurchQuickPreview(
                        church = church,
                        onDismiss = viewModel::clearSelection,
                        onOpenDetails = { onChurchDetailClick(church.id.toString()) },
                        onOpenDirections = {
                            val uri = "geo:${church.latitude},${church.longitude}?q=${church.latitude},${church.longitude}(${church.name})"
                                .toUri()
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }.onFailure {
                                Toast.makeText(context, "Aucune application de navigation disponible", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 96.dp, bottom = 124.dp)
                    )
                }

                MapStatusOverlay(
                    uiState = uiState,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
}

private fun loadUserLocation(
    context: Context,
    locationClient: FusedLocationProviderClient?,
    onSuccess: (lat: Double, lng: Double) -> Unit
) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        onSuccess(com.hdgdev.confession.util.GeographyConstants.PARIS_LAT, com.hdgdev.confession.util.GeographyConstants.PARIS_LNG)
        return
    }

    locationClient?.lastLocation
        ?.addOnSuccessListener { location ->
            if (location != null) {
                onSuccess(location.latitude, location.longitude)
            } else {
                onSuccess(com.hdgdev.confession.util.GeographyConstants.PARIS_LAT, com.hdgdev.confession.util.GeographyConstants.PARIS_LNG)
            }
        }
        ?.addOnFailureListener {
            onSuccess(com.hdgdev.confession.util.GeographyConstants.PARIS_LAT, com.hdgdev.confession.util.GeographyConstants.PARIS_LNG)
        }
}
