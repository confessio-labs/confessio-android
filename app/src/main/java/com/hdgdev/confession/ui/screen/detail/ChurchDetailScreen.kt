package com.hdgdev.confession.ui.screen.detail

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.hdgdev.confession.R
import com.hdgdev.confession.ui.common.ErrorPlaceholder
import com.hdgdev.confession.ui.screen.detail.component.ChurchDetailContent
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChurchDetailScreen(
    churchId: String,
    onBackClick: () -> Unit,
    viewModel: ChurchDetailViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(churchId) {
        viewModel.loadChurchDetails(churchId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val titleText = when (val state = uiState) {
                        is ChurchDetailUiState.Success -> state.details.church.name
                        else -> stringResource(R.string.church_detail_title)
                    }
                    Text(titleText)
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { paddingValues ->
        when (val state = uiState) {
            ChurchDetailUiState.Loading -> LoadingScreen(paddingValues)
            is ChurchDetailUiState.Error -> ErrorScreen(state.message, paddingValues)
            is ChurchDetailUiState.Success -> ChurchDetailContent(
                details = state.details,
                freshness = state.freshness,
                onOpenMap = {
                    val church = state.details.church
                    val success = com.hdgdev.confession.ui.navigation.ExternalNavigator.openDirections(
                        context, church.latitude, church.longitude, church.name
                    )
                    if (!success) {
                        Toast.makeText(context, context.getString(R.string.error_no_map_app), Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenExternalWebsite = {
                    val targetUrl = state.details.websiteHomeUrl ?: "https://confessio.fr"
                    val success = com.hdgdev.confession.ui.navigation.ExternalNavigator.openWebsite(context, targetUrl)
                    if (!success) {
                        Toast.makeText(context, context.getString(R.string.error_no_browser_app), Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}

@Composable
private fun LoadingScreen(padding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = stringResource(R.string.loading_text))
        }
    }
}

@Composable
private fun ErrorScreen(message: String, padding: PaddingValues) {
    ErrorPlaceholder(
        message = message,
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
    )
}
