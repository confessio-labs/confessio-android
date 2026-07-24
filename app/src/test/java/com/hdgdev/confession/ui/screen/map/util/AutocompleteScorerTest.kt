package com.hdgdev.confession.ui.screen.map.util

import com.hdgdev.confession.domain.model.AutocompleteSearchResult
import com.hdgdev.confession.ui.screen.map.util.AutocompleteScorer.findBestAutocompleteSuggestion
import com.hdgdev.confession.ui.screen.map.util.AutocompleteScorer.normalizeSearchText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class AutocompleteScorerTest {

    @Test
    fun `normalizeSearchText strips diacritics and converts to lowercase`() {
        assertEquals("eeglise saint-etienne", normalizeSearchText("Ééglise Saint-Étienne"))
        assertEquals("notre dame de paris", normalizeSearchText("  Notre  Dame DE   Paris  "))
    }

    @Test
    fun `findBestAutocompleteSuggestion returns null on empty list`() {
        val result = findBestAutocompleteSuggestion("Saint", emptyList())
        assertNull(result)
    }

    @Test
    fun `findBestAutocompleteSuggestion prefers church over municipality when names match`() {
        val churchSuggestion = AutocompleteSearchResult(
            type = "church",
            name = "Saint-Augustin",
            context = "Paris",
            url = "http://example.com/church/1",
            uuid = UUID.randomUUID()
        )
        val municipalitySuggestion = AutocompleteSearchResult(
            type = "municipality",
            name = "Saint-Augustin",
            context = "Seine-et-Marne",
            url = "http://example.com/geo/1"
        )

        val best = findBestAutocompleteSuggestion("Saint-Augustin", listOf(municipalitySuggestion, churchSuggestion))
        assertEquals(churchSuggestion, best)
    }

    @Test
    fun `findBestAutocompleteSuggestion handles accents and case mismatch in scoring`() {
        val churchAccented = AutocompleteSearchResult(
            type = "church",
            name = "Saint-Étienne",
            context = "Toulouse",
            url = "http://example.com/church/2",
            uuid = UUID.randomUUID()
        )
        val other = AutocompleteSearchResult(
            type = "other",
            name = "Saint",
            context = null,
            url = "http://example.com/other/1"
        )

        val best = findBestAutocompleteSuggestion("saint-etienne", listOf(other, churchAccented))
        assertEquals(churchAccented, best)
    }
}
