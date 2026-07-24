package com.hdgdev.confession.ui.screen.map

import android.graphics.Color
import android.graphics.PointF
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hdgdev.confession.BuildConfig
import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.util.GeographyConstants
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.expressions.Expression.*
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconTextFit
import org.maplibre.android.style.layers.PropertyFactory.iconTextFitPadding
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textHaloBlur
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloWidth
import org.maplibre.android.style.layers.PropertyFactory.textIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.PropertyFactory.textAnchor
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private const val TAG = "MapFirstMapView"
private const val CHURCH_SOURCE_ID = "church-source"
private const val SELECTED_CHURCH_SOURCE_ID = "selected-church-source"
private const val CLUSTER_LAYER_ID = "church-cluster-layer"
private const val CLUSTER_COUNT_LAYER_ID = "church-cluster-count-layer"
private const val UNCLUSTERED_LAYER_ID = "church-unclustered-layer"
private const val UNCLUSTERED_CROSS_LAYER_ID = "church-unclustered-cross-layer"
private const val UNCLUSTERED_SCHEDULE_LAYER_ID = "church-unclustered-schedule-layer"
private const val SELECTED_CHURCH_HALO_LAYER_ID = "selected-church-halo-layer"
private const val SELECTED_CHURCH_LAYER_ID = "selected-church-layer"
private const val SELECTED_CHURCH_CROSS_LAYER_ID = "selected-church-cross-layer"
private const val CLUSTER_RADIUS_PX = 56
private const val MAX_CLUSTER_ZOOM = 14
private const val FEATURE_CHURCH_ID = "church_id"
private const val FEATURE_CHURCH_STATE = "church_state"
private const val CHURCH_STATE_AVAILABLE = "available"
private const val CHURCH_STATE_UNAVAILABLE = "unavailable"

/**
 * État de la caméra pour la sauvegarde/restauration
 */
data class CameraState(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double
)

@Composable
fun MapFirstMapView(
    churches: List<Church>,
    selectedChurch: Church?,
    userLocation: Pair<Double, Double>?,
    centerLocation: Pair<Double, Double>?,
    initialCameraState: CameraState?,
    shouldRecenter: Boolean,
    onRecentered: () -> Unit,
    onChurchClick: (Church) -> Unit,
    onMapBoundsChanged: (minLat: Double, minLng: Double, maxLat: Double, maxLng: Double) -> Unit,
    onCameraStateChanged: (CameraState) -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnChurchClick by rememberUpdatedState(onChurchClick)
    val currentOnMapClick by rememberUpdatedState(onMapClick)
    val currentOnMapBoundsChanged by rememberUpdatedState(onMapBoundsChanged)
    val currentOnCameraStateChanged by rememberUpdatedState(onCameraStateChanged)
    val currentOnRecentered by rememberUpdatedState(onRecentered)

    val mapView = rememberMapViewWithLifecycle()
    val mapState = remember { MapState() }
    val density = LocalDensity.current
    val topViewportPaddingPx = with(density) { 148.dp.roundToPx() }
    val bottomViewportPaddingPx = with(density) { 208.dp.roundToPx() }

    val styleUrl = "https://basemaps.cartocdn.com/gl/positron-gl-style/style.json"

    AndroidView(
        factory = { _ ->
            Log.d(TAG, "Creating MapView")
            mapView.apply {
                getMapAsync { map ->
                    Log.d(TAG, "MapLibreMap ready")
                    mapState.map = map
                    map.uiSettings.isCompassEnabled = false
                    map.setPadding(0, topViewportPaddingPx, 0, bottomViewportPaddingPx)

                    map.setStyle(styleUrl) { style ->
                        Log.d(TAG, "Style loaded")
                        mapState.style = style

                        localizeMapLabelsToFrench(style)
                        ensureSourcesAndLayers(style)
                        mapState.isReady = true

                        when {
                            initialCameraState != null -> {
                                Log.d(
                                    TAG,
                                    "Restoring camera state: ${initialCameraState.latitude}, ${initialCameraState.longitude}, zoom=${initialCameraState.zoom}"
                                )
                                map.cameraPosition = CameraPosition.Builder()
                                    .target(LatLng(initialCameraState.latitude, initialCameraState.longitude))
                                    .zoom(initialCameraState.zoom)
                                    .build()
                            }

                            userLocation != null -> {
                                map.cameraPosition = CameraPosition.Builder()
                                    .target(LatLng(userLocation.first, userLocation.second))
                                    .zoom(12.0)
                                    .build()
                            }

                            else -> {
                                map.cameraPosition = CameraPosition.Builder()
                                    .target(GeographyConstants.FRANCE_CENTER)
                                    .zoom(5.0)
                                    .build()
                            }
                        }

                        map.addOnCameraIdleListener {
                            val bounds = map.projection.visibleRegion.latLngBounds
                            val cameraPos = map.cameraPosition

                            currentOnCameraStateChanged(
                                CameraState(
                                    latitude = cameraPos.target?.latitude ?: Double.NaN,
                                    longitude = cameraPos.target?.longitude ?: Double.NaN,
                                    zoom = cameraPos.zoom
                                )
                            )

                            currentOnMapBoundsChanged(
                                bounds.latitudeSouth,
                                bounds.longitudeWest,
                                bounds.latitudeNorth,
                                bounds.longitudeEast
                            )
                        }

                        map.addOnMapClickListener { latLng ->
                            handleMapClick(
                                map = map,
                                clickLatLng = latLng,
                                mapState = mapState,
                                onChurchClick = currentOnChurchClick,
                                onMapClick = currentOnMapClick
                            )
                        }

                        updateChurchSource(style, churches)
                        updateSelectedChurchSource(style, selectedChurch)
                        mapState.churchById = churches.associateBy { it.id }
                        mapState.currentChurchSignature = churches.churchDataSignature()
                        mapState.currentSelectedChurchSignature = selectedChurch.selectedChurchSignature()

                        val initialBounds = map.projection.visibleRegion.latLngBounds
                        currentOnMapBoundsChanged(
                            initialBounds.latitudeSouth,
                            initialBounds.longitudeWest,
                            initialBounds.latitudeNorth,
                            initialBounds.longitudeEast
                        )
                    }
                }
            }
        },
        update = {
            val style = mapState.style ?: return@AndroidView
            if (!mapState.isReady) return@AndroidView

            mapState.map?.setPadding(0, topViewportPaddingPx, 0, bottomViewportPaddingPx)

            val currentChurchSignature = churches.churchDataSignature()
            if (currentChurchSignature != mapState.currentChurchSignature) {
                Log.d(TAG, "Churches changed, refreshing clustered source")
                updateChurchSource(style, churches)
                mapState.churchById = churches.associateBy { it.id }
                mapState.currentChurchSignature = currentChurchSignature
            }

            val selectedChurchSignature = selectedChurch.selectedChurchSignature()
            if (mapState.currentSelectedChurchSignature != selectedChurchSignature) {
                updateSelectedChurchSource(style, selectedChurch)
                mapState.currentSelectedChurchSignature = selectedChurchSignature
            }
        },
        modifier = modifier
    )

    LaunchedEffect(selectedChurch) {
        if (!mapState.isReady) return@LaunchedEffect
        val map = mapState.map ?: return@LaunchedEffect

        selectedChurch?.let { church ->
            Log.d(TAG, "Selecting church: ${church.name}")
            val currentZoom = map.cameraPosition.zoom
            map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(church.latitude, church.longitude),
                    maxOf(currentZoom, 14.0)
                ),
                300
            )
        }
    }

    LaunchedEffect(shouldRecenter, centerLocation) {
        if (!mapState.isReady || !shouldRecenter) return@LaunchedEffect
        val map = mapState.map ?: return@LaunchedEffect

        centerLocation?.let { (lat, lng) ->
            Log.d(TAG, "Recentering map to: $lat, $lng")
            map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 15.0),
                500
            )
            onRecentered()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mapState.map = null
            mapState.style = null
        }
    }
}

private class MapState {
    var map: MapLibreMap? = null
    var style: Style? = null
    var isReady: Boolean by androidx.compose.runtime.mutableStateOf(false)
    var churchById: Map<UUID, Church> = emptyMap()
    var currentChurchSignature: Int = 0
    var currentSelectedChurchSignature: Int? = null
}

private fun localizeMapLabelsToFrench(style: Style) {
    val customLayerIds = setOf(
        CLUSTER_LAYER_ID,
        CLUSTER_COUNT_LAYER_ID,
        UNCLUSTERED_LAYER_ID,
        UNCLUSTERED_CROSS_LAYER_ID,
        UNCLUSTERED_SCHEDULE_LAYER_ID,
        SELECTED_CHURCH_HALO_LAYER_ID,
        SELECTED_CHURCH_LAYER_ID,
        SELECTED_CHURCH_CROSS_LAYER_ID
    )

    for (layer in style.layers) {
        if (layer is SymbolLayer && layer.id !in customLayerIds) {
            runCatching {
                layer.setProperties(
                    textField(
                        coalesce(
                            get("name_fr"),
                            get("name:fr"),
                            get("name")
                        )
                    )
                )
            }
        }
    }
}

private fun ensureSourcesAndLayers(style: Style) {
    if (style.getSource(CHURCH_SOURCE_ID) == null) {
        style.addSource(
            GeoJsonSource(
                CHURCH_SOURCE_ID,
                emptyFeatureCollection(),
                GeoJsonOptions()
                    .withCluster(true)
                    .withClusterRadius(CLUSTER_RADIUS_PX)
                    .withClusterMaxZoom(MAX_CLUSTER_ZOOM)
            )
        )
    }

    if (style.getSource(SELECTED_CHURCH_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(SELECTED_CHURCH_SOURCE_ID, emptyFeatureCollection()))
    }

    if (style.getLayer(CLUSTER_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(CLUSTER_LAYER_ID, CHURCH_SOURCE_ID).withProperties(
                circleColor(
                    step(
                        toNumber(get("point_count")),
                        color(Color.parseColor("#D9A441")),
                        stop(8, color(Color.parseColor("#C97B32"))),
                        stop(20, color(Color.parseColor("#B85C38"))),
                        stop(50, color(Color.parseColor("#8F2D24")))
                    )
                ),
                circleRadius(
                    step(
                        toNumber(get("point_count")),
                        literal(20f),
                        stop(8, literal(24f)),
                        stop(20, literal(30f)),
                        stop(50, literal(36f))
                    )
                ),
                circleOpacity(0.92f),
                circleStrokeColor(Color.WHITE),
                circleStrokeWidth(2.5f)
            ).withFilter(has("point_count"))
        )
    }

    if (style.getLayer(CLUSTER_COUNT_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(CLUSTER_COUNT_LAYER_ID, CHURCH_SOURCE_ID).withProperties(
                textField(get("point_count_abbreviated")),
                textSize(
                    interpolate(
                        linear(),
                        zoom(),
                        stop(5, 11f),
                        stop(10, 12f),
                        stop(14, 14f)
                    )
                ),
                textColor(Color.WHITE),
                textAllowOverlap(true),
                textIgnorePlacement(true)
            ).withFilter(has("point_count"))
        )
    }

    if (style.getLayer(UNCLUSTERED_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(UNCLUSTERED_LAYER_ID, CHURCH_SOURCE_ID).withProperties(
                circleColor(
                    match(
                        get(FEATURE_CHURCH_STATE),
                        literal(CHURCH_STATE_UNAVAILABLE),
                        color(Color.parseColor("#B7C0C9")),
                        interpolate(
                            linear(),
                            zoom(),
                            stop(5, color(Color.parseColor("#E3B23C"))),
                            stop(10, color(Color.parseColor("#D29A17"))),
                            stop(14, color(Color.parseColor("#B67C0D")))
                        )
                    )
                ),
                circleRadius(
                    interpolate(
                        linear(),
                        zoom(),
                        stop(5, 7f),
                        stop(10, 9.5f),
                        stop(14, 12f),
                        stop(17, 14f)
                    )
                ),
                circleOpacity(0.95f),
                circleStrokeColor(
                    match(
                        get(FEATURE_CHURCH_STATE),
                        literal(CHURCH_STATE_UNAVAILABLE),
                        color(Color.parseColor("#6F7B86")),
                        color(Color.WHITE)
                    )
                ),
                circleStrokeWidth(2f)
            ).withFilter(not(has("point_count")))
        )
    }

    if (style.getLayer(UNCLUSTERED_CROSS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(UNCLUSTERED_CROSS_LAYER_ID, CHURCH_SOURCE_ID).withProperties(
                textField("+"),
                textSize(
                    interpolate(
                        linear(),
                        zoom(),
                        stop(5, 11f),
                        stop(10, 13f),
                        stop(14, 16f),
                        stop(17, 18f)
                    )
                ),
                textColor(
                    match(
                        get(FEATURE_CHURCH_STATE),
                        literal(CHURCH_STATE_UNAVAILABLE),
                        color(Color.parseColor("#F5F7F9")),
                        color(Color.WHITE)
                    )
                ),
                textHaloColor(
                    match(
                        get(FEATURE_CHURCH_STATE),
                        literal(CHURCH_STATE_UNAVAILABLE),
                        color(Color.parseColor("#6F7B86")),
                        color(Color.parseColor("#8C5A06"))
                    )
                ),
                textHaloWidth(0.8f),
                textHaloBlur(0.2f),
                textAllowOverlap(true),
                textIgnorePlacement(true)
            ).withFilter(not(has("point_count")))
        )
    }

    if (style.getImage("text-bg") == null) {
        style.addImage("text-bg", MapMarkerBitmapGenerator.generateTextBackground())
    }

    if (style.getLayer(UNCLUSTERED_SCHEDULE_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(UNCLUSTERED_SCHEDULE_LAYER_ID, CHURCH_SOURCE_ID).withProperties(
                textField(get("next_confession_label")),
                textSize(
                    interpolate(
                        linear(),
                        zoom(),
                        stop(5, 9f),
                        stop(10, 10f),
                        stop(14, 11f),
                        stop(17, 12f)
                    )
                ),
                textColor(Color.parseColor("#3D5A99")),
                iconImage("text-bg"),
                iconTextFit("both"),
                iconTextFitPadding(arrayOf(3f, 6f, 3f, 6f)),
                textOffset(arrayOf(0f, 1.8f)),
                textAnchor("top"),
                textAllowOverlap(true),
                textIgnorePlacement(true)
            ).withFilter(
                Expression.all(
                    not(has("point_count")),
                    has("next_confession_label")
                )
            )
        )
    }

    if (style.getLayer(SELECTED_CHURCH_HALO_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(SELECTED_CHURCH_HALO_LAYER_ID, SELECTED_CHURCH_SOURCE_ID).withProperties(
                circleColor(
                    match(
                        get(FEATURE_CHURCH_STATE),
                        literal(CHURCH_STATE_UNAVAILABLE),
                        color(Color.parseColor("#DCE4EB")),
                        color(Color.parseColor("#F9E3A4"))
                    )
                ),
                circleRadius(
                    interpolate(
                        linear(),
                        zoom(),
                        stop(5, 12f),
                        stop(10, 16f),
                        stop(14, 20f)
                    )
                ),
                circleOpacity(0.38f)
            )
        )
    }

    if (style.getLayer(SELECTED_CHURCH_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(SELECTED_CHURCH_LAYER_ID, SELECTED_CHURCH_SOURCE_ID).withProperties(
                circleColor(
                    match(
                        get(FEATURE_CHURCH_STATE),
                        literal(CHURCH_STATE_UNAVAILABLE),
                        color(Color.parseColor("#B7C0C9")),
                        color(Color.parseColor("#F1B92B"))
                    )
                ),
                circleRadius(
                    interpolate(
                        linear(),
                        zoom(),
                        stop(5, 9f),
                        stop(10, 12f),
                        stop(14, 15f)
                    )
                ),
                circleOpacity(1f),
                circleStrokeColor(
                    match(
                        get(FEATURE_CHURCH_STATE),
                        literal(CHURCH_STATE_UNAVAILABLE),
                        color(Color.parseColor("#6F7B86")),
                        color(Color.WHITE)
                    )
                ),
                circleStrokeWidth(2f)
            )
        )
    }

    if (style.getLayer(SELECTED_CHURCH_CROSS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(SELECTED_CHURCH_CROSS_LAYER_ID, SELECTED_CHURCH_SOURCE_ID).withProperties(
                textField("+"),
                textSize(
                    interpolate(
                        linear(),
                        zoom(),
                        stop(5, 12f),
                        stop(10, 14f),
                        stop(14, 17f)
                    )
                ),
                textColor(
                    match(
                        get(FEATURE_CHURCH_STATE),
                        literal(CHURCH_STATE_UNAVAILABLE),
                        color(Color.parseColor("#F5F7F9")),
                        color(Color.WHITE)
                    )
                ),
                textHaloColor(
                    match(
                        get(FEATURE_CHURCH_STATE),
                        literal(CHURCH_STATE_UNAVAILABLE),
                        color(Color.parseColor("#6F7B86")),
                        color(Color.parseColor("#8C5A06"))
                    )
                ),
                textHaloWidth(0.8f),
                textHaloBlur(0.2f),
                textAllowOverlap(true),
                textIgnorePlacement(true)
            )
        )
    }

}

private fun updateChurchSource(style: Style, churches: List<Church>) {
    val source = style.getSource(CHURCH_SOURCE_ID) as? GeoJsonSource ?: return
    source.setGeoJson(
        FeatureCollection.fromFeatures(
            churches.map { church ->
                Feature.fromGeometry(
                    Point.fromLngLat(church.longitude, church.latitude)
                ).apply {
                    addStringProperty(FEATURE_CHURCH_ID, church.id.toString())
                    addStringProperty("name", church.name)
                    addStringProperty(
                        FEATURE_CHURCH_STATE,
                        if (church.hasMatchingConfession) {
                            CHURCH_STATE_AVAILABLE
                        } else {
                            CHURCH_STATE_UNAVAILABLE
                        }
                    )
                    church.nextConfessionStart?.toShortPreviewLabel()?.let { label ->
                        addStringProperty("next_confession_label", label)
                    }
                }
            }
        )
    )
}

private fun updateSelectedChurchSource(style: Style, selectedChurch: Church?) {
    val source = style.getSource(SELECTED_CHURCH_SOURCE_ID) as? GeoJsonSource ?: return
    source.setGeoJson(
        if (selectedChurch == null) {
            emptyFeatureCollection()
        } else {
            FeatureCollection.fromFeatures(
                listOf(
                    Feature.fromGeometry(
                        Point.fromLngLat(selectedChurch.longitude, selectedChurch.latitude)
                    ).apply {
                        addStringProperty(FEATURE_CHURCH_ID, selectedChurch.id.toString())
                        addStringProperty(
                            FEATURE_CHURCH_STATE,
                            if (selectedChurch.hasMatchingConfession) {
                                CHURCH_STATE_AVAILABLE
                            } else {
                                CHURCH_STATE_UNAVAILABLE
                            }
                        )
                        selectedChurch.nextConfessionStart?.toShortPreviewLabel()?.let { label ->
                            addStringProperty("next_confession_label", label)
                        }
                    }
                )
            )
        }
    )
}

private fun handleMapClick(
    map: MapLibreMap,
    clickLatLng: LatLng,
    mapState: MapState,
    onChurchClick: (Church) -> Unit,
    onMapClick: () -> Unit
): Boolean {
    val clickPoint: PointF = map.projection.toScreenLocation(clickLatLng)

    val clusterFeatures = map.queryRenderedFeatures(clickPoint, CLUSTER_LAYER_ID)
    val clusterFeature = clusterFeatures.firstOrNull()
    if (clusterFeature != null) {
        zoomIntoCluster(map, clusterFeature)
        return true
    }

    val churchFeatures = map.queryRenderedFeatures(
        clickPoint,
        SELECTED_CHURCH_CROSS_LAYER_ID,
        SELECTED_CHURCH_LAYER_ID,
        UNCLUSTERED_CROSS_LAYER_ID,
        UNCLUSTERED_LAYER_ID
    )

    val churchId = churchFeatures.firstOrNull()
        ?.getStringProperty(FEATURE_CHURCH_ID)
        ?.let { value -> runCatching { UUID.fromString(value) }.getOrNull() }

    if (churchId != null) {
        mapState.churchById[churchId]?.let { church ->
            Log.d(TAG, "Marker clicked: ${church.name}")
            onChurchClick(church)
            return true
        }
    }

    onMapClick()
    return true
}

private fun zoomIntoCluster(map: MapLibreMap, clusterFeature: Feature) {
    val point = clusterFeature.geometry() as? Point ?: return
    val nextZoom = minOf(map.cameraPosition.zoom + 2.0, 16.0)

    map.animateCamera(
        CameraUpdateFactory.newLatLngZoom(
            LatLng(point.latitude(), point.longitude()),
            nextZoom
        ),
        300
    )
}

private fun emptyFeatureCollection(): FeatureCollection {
    return FeatureCollection.fromFeatures(emptyList<Feature>())
}

private fun List<Church>.churchDataSignature(): Int {
    return fold(17) { acc, church ->
        (((((31 * acc + church.id.hashCode()) * 31 + church.latitude.hashCode()) * 31) +
                church.longitude.hashCode()) * 31 + church.hasMatchingConfession.hashCode()) * 31 +
                (church.nextConfessionStart?.hashCode() ?: 0)
    }
}

private fun Church?.selectedChurchSignature(): Int? {
    return this?.let { church ->
        (((((17 * 31 + church.id.hashCode()) * 31 + church.latitude.hashCode()) * 31) +
                church.longitude.hashCode()) * 31 + church.hasMatchingConfession.hashCode()) * 31 +
                (church.nextConfessionStart?.hashCode() ?: 0)
    }
}

private fun Instant.toShortPreviewLabel(): String {
    val zoneId = ZoneId.of("Europe/Paris")
    val localDateTime = atZone(zoneId)
    val localDate = localDateTime.toLocalDate()
    val today = LocalDate.now(zoneId)
    val timeLabel = localDateTime.format(DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE))

    return when (localDate) {
        today -> "Auj. $timeLabel"
        today.plusDays(1) -> "Dem. $timeLabel"
        else -> {
            val dateLabel = localDateTime.format(DateTimeFormatter.ofPattern("d MMM", Locale.FRANCE))
            "$dateLabel $timeLabel"
        }
    }
}

@Composable
private fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val mapView = remember { MapView(context) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle) {
        var isDestroyed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> {
                    if (!isDestroyed) {
                        mapView.onDestroy()
                        isDestroyed = true
                    }
                }
                else -> {}
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (!isDestroyed) {
                mapView.onDestroy()
                isDestroyed = true
            }
        }
    }
    return mapView
}
