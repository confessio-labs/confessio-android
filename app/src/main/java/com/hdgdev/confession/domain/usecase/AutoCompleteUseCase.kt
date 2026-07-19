package com.hdgdev.confession.domain.usecase

import com.hdgdev.confession.domain.model.AutocompleteSearchResult
import com.hdgdev.confession.domain.repository.ChurchRepository
import javax.inject.Inject

class AutocompleteUseCase @Inject constructor(
    private val repository: ChurchRepository
) {
    suspend operator fun invoke(
        query: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): List<AutocompleteSearchResult> {
        return repository.autocomplete(
            query = query,
            latitude = latitude,
            longitude = longitude
        )
    }
}
