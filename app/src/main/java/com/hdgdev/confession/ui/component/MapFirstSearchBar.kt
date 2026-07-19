package com.hdgdev.confession.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hdgdev.confession.R
import com.hdgdev.confession.domain.model.AutocompleteSearchResult

@Composable
fun MapFirstSearchBar(
    query: String,
    suggestions: List<AutocompleteSearchResult>,
    isAutocompleteLoading: Boolean,
    isSubmitting: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSuggestionClick: (AutocompleteSearchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val showSuggestions = query.trim().length >= 2 &&
            (isAutocompleteLoading || suggestions.isNotEmpty())

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                trailingIcon = {
                    if (isAutocompleteLoading || isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(12.dp),
                            strokeWidth = 2.dp
                        )
                    } else if (query.isNotBlank()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.clear_search)
                            )
                        }
                    } else {
                        IconButton(onClick = onSearch) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = stringResource(R.string.search_hint)
                            )
                        }
                    }
                }
            )
        }

        AnimatedVisibility(visible = showSuggestions || (query.trim().length >= 2 && !isAutocompleteLoading)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 8.dp,
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                when {
                    isAutocompleteLoading && suggestions.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.searching_places),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }

                    suggestions.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.search_no_suggestions),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 320.dp)
                        ) {
                            items(
                                items = suggestions.take(8),
                                key = { "${it.type}:${it.url}:${it.name}" }
                            ) { suggestion ->
                                SearchSuggestionItem(
                                    item = suggestion,
                                    onClick = { onSuggestionClick(suggestion) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSuggestionItem(
    item: AutocompleteSearchResult,
    onClick: () -> Unit
) {
    val metadata = listOfNotNull(item.autocompleteTypeLabel(), item.context)
        .joinToString(" • ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Icon(
                imageVector = item.autocompleteIcon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(8.dp)
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (metadata.isNotEmpty()) {
                Text(
                    text = metadata,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AutocompleteSearchResult.autocompleteTypeLabel(): String {
    val normalizedType = type.lowercase()
    return when {
        normalizedType.contains("diocese") -> stringResource(R.string.search_type_diocese)
        normalizedType.contains("church") ||
                normalizedType.contains("paroisse") ||
                normalizedType.contains("parish") -> stringResource(R.string.search_type_church)

        else -> stringResource(R.string.search_type_location)
    }
}

private fun AutocompleteSearchResult.autocompleteIcon(): ImageVector {
    val normalizedType = type.lowercase()
    return when {
        normalizedType.contains("diocese") -> Icons.Default.Info
        normalizedType.contains("church") ||
                normalizedType.contains("paroisse") ||
                normalizedType.contains("parish") -> Icons.Default.Home

        else -> Icons.Default.LocationOn
    }
}
