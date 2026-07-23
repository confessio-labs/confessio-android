package com.hdgdev.confession.ui.screen.map.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hdgdev.confession.R

@Composable
fun MapFloatingLocationButton(
    userLocation: Pair<Double, Double>?,
    isSearchBarVisible: Boolean,
    onToggleSearchBar: () -> Unit,
    onRecenterMap: (Double, Double) -> Unit,
    onLocationButtonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(end = 16.dp, bottom = 144.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.End
    ) {
        ExtendedFloatingActionButton(
            onClick = onToggleSearchBar,
            expanded = false,
            text = { },
            icon = {
                Icon(
                    imageVector = if (isSearchBarVisible) {
                        Icons.Default.Close
                    } else {
                        Icons.Default.Search
                    },
                    contentDescription = stringResource(
                        if (isSearchBarVisible) {
                            R.string.close_search_bar
                        } else {
                            R.string.open_search_bar
                        }
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
        )

        ExtendedFloatingActionButton(
            onClick = {
                userLocation?.let { (lat, lng) ->
                    onRecenterMap(lat, lng)
                } ?: onLocationButtonClick()
            },
            expanded = false,
            text = { },
            icon = {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = stringResource(R.string.my_location)
                )
            },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
        )
    }
}
