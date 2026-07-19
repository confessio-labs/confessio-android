package com.hdgdev.confession.ui.screen.map.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hdgdev.confession.R
import com.hdgdev.confession.ui.screen.map.MapFirstUiState
import com.hdgdev.confession.ui.screen.map.StatusBanner
import com.hdgdev.confession.ui.screen.map.StatusTone

@Composable
fun MapStatusOverlay(
    uiState: MapFirstUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(top = 156.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = uiState.map.statusBanner != null && !uiState.map.isLoading,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.map.statusBanner?.let { banner ->
                val text = if (banner.messageResId != null) {
                    androidx.compose.ui.res.stringResource(banner.messageResId, *banner.messageArgs.toTypedArray())
                } else {
                    banner.message
                }
                StatusChip(
                    text = text,
                    containerColor = banner.containerColor(),
                    contentColor = banner.contentColor()
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.search.statusBanner != null && !uiState.search.isSubmitting,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.search.statusBanner?.let { banner ->
                val text = if (banner.messageResId != null) {
                    androidx.compose.ui.res.stringResource(banner.messageResId, *banner.messageArgs.toTypedArray())
                } else {
                    banner.message
                }
                StatusChip(
                    text = text,
                    containerColor = banner.containerColor(),
                    contentColor = banner.contentColor()
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.map.isLoading || uiState.search.isSubmitting,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            StatusChip(
                text = androidx.compose.ui.res.stringResource(
                    when {
                        uiState.map.isManualRefreshInProgress -> R.string.updating_map_results
                        uiState.search.isSubmitting -> R.string.search_loading_results
                        else -> R.string.loading_churches
                    }
                ),
                leading = {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun StatusChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
    leading: (@Composable () -> Unit)? = null
) {
    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            leading?.invoke()
            Text(
                text = text,
                color = contentColor,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun StatusBanner.containerColor(): Color {
    return when (tone) {
        StatusTone.INFO -> MaterialTheme.colorScheme.secondaryContainer
        StatusTone.WARNING -> MaterialTheme.colorScheme.tertiaryContainer
        StatusTone.ERROR -> MaterialTheme.colorScheme.errorContainer
    }
}

@Composable
private fun StatusBanner.contentColor(): Color {
    return when (tone) {
        StatusTone.INFO -> MaterialTheme.colorScheme.onSecondaryContainer
        StatusTone.WARNING -> MaterialTheme.colorScheme.onTertiaryContainer
        StatusTone.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }
}
