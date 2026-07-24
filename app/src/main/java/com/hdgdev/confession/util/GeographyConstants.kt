// fichier : util/GeographyConstants.kt
package com.hdgdev.confession.util

import org.maplibre.android.geometry.LatLng

object GeographyConstants {
    val FRANCE_CENTER = LatLng(46.603354, 1.888334)
    val PARIS_CENTER = LatLng(48.8566, 2.3522)
    const val PARIS_LAT = 48.8566
    const val PARIS_LNG = 2.3522

    const val HOUR_MIN = 0
    const val HOUR_MAX = 1439
    const val MIN_AUTOCOMPLETE_QUERY_LENGTH = 2
    const val SEARCH_LAT_SPAN = 0.1
    const val SEARCH_LNG_SPAN = 0.1
}