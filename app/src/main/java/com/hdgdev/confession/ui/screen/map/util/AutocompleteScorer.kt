package com.hdgdev.confession.ui.screen.map.util

import com.hdgdev.confession.domain.model.AutocompleteSearchResult
import java.text.Normalizer

object AutocompleteScorer {

    private val DIACRITICS_REGEX = "\\p{M}+".toRegex()
    private val WHITESPACE_REGEX = "\\s+".toRegex()

    fun findBestAutocompleteSuggestion(
        query: String,
        suggestions: List<AutocompleteSearchResult>
    ): AutocompleteSearchResult? {
        if (suggestions.isEmpty()) return null
        val normalizedQuery = normalizeSearchText(query)
        return suggestions.maxByOrNull { suggestion ->
            scoreAutocompleteSuggestion(suggestion, normalizedQuery)
        }
    }

    private fun scoreAutocompleteSuggestion(
        suggestion: AutocompleteSearchResult,
        normalizedQuery: String
    ): Int {
        val normalizedName = normalizeSearchText(suggestion.name)
        val normalizedContext = normalizeSearchText(suggestion.context.orEmpty())
        var score = when {
            suggestion.isChurchSuggestion() -> 500
            suggestion.isDioceseSuggestion() -> 300
            else -> 100
        }

        if (normalizedName == normalizedQuery) score += 400
        if (normalizedName.startsWith(normalizedQuery)) score += 220
        if (normalizedName.contains(normalizedQuery)) score += 140
        if (normalizedContext.contains(normalizedQuery)) score += 60
        score -= suggestionTypePenalty(suggestion)

        return score
    }

    private fun suggestionTypePenalty(suggestion: AutocompleteSearchResult): Int {
        val normalizedType = suggestion.type.lowercase()
        return when {
            normalizedType.contains("municipality") -> 30
            normalizedType.contains("parish") || normalizedType.contains("paroisse") -> 20
            else -> 0
        }
    }

    fun normalizeSearchText(value: String): String {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "")
            .lowercase()
            .trim()
            .replace(WHITESPACE_REGEX, " ")
    }

    internal fun AutocompleteSearchResult.isChurchSuggestion(): Boolean {
        return type.lowercase().contains("church")
    }

    internal fun AutocompleteSearchResult.isDioceseSuggestion(): Boolean {
        return type.lowercase().contains("diocese")
    }
}
