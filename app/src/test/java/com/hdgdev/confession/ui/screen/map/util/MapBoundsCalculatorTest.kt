package com.hdgdev.confession.ui.screen.map.util

import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.ui.screen.map.MapBounds
import com.hdgdev.confession.ui.screen.map.util.MapBoundsCalculator.cappedToArea
import com.hdgdev.confession.ui.screen.map.util.MapBoundsCalculator.contains
import com.hdgdev.confession.ui.screen.map.util.MapBoundsCalculator.expandedBy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class MapBoundsCalculatorTest {

    @Test
    fun `expandedBy increases bounds dimensions by ratio`() {
        val bounds = MapBounds(minLat = 10.0, minLng = 20.0, maxLat = 20.0, maxLng = 30.0)
        val expanded = bounds.expandedBy(0.2) // 20% expansion

        // latitude span = 10, padding = 2 => minLat 8.0, maxLat 22.0
        // longitude span = 10, padding = 2 => minLng 18.0, maxLng 32.0
        assertEquals(8.0, expanded.minLat, 1e-6)
        assertEquals(18.0, expanded.minLng, 1e-6)
        assertEquals(22.0, expanded.maxLat, 1e-6)
        assertEquals(32.0, expanded.maxLng, 1e-6)
    }

    @Test
    fun `expandedBy coerces values to valid coordinate range`() {
        val bounds = MapBounds(minLat = -85.0, minLng = -175.0, maxLat = 85.0, maxLng = 175.0)
        val expanded = bounds.expandedBy(0.5)

        assertEquals(-90.0, expanded.minLat, 1e-6)
        assertEquals(-180.0, expanded.minLng, 1e-6)
        assertEquals(90.0, expanded.maxLat, 1e-6)
        assertEquals(180.0, expanded.maxLng, 1e-6)
    }

    @Test
    fun `cappedToArea reduces area when exceeding maxArea`() {
        val bounds = MapBounds(minLat = 0.0, minLng = 0.0, maxLat = 10.0, maxLng = 10.0) // area = 100
        val capped = bounds.cappedToArea(25.0) // target area = 25, scale = 0.5

        assertEquals(25.0, capped.area(), 1e-6)
        // Center is (5.0, 5.0), half spans are 2.5
        assertEquals(2.5, capped.minLat, 1e-6)
        assertEquals(2.5, capped.minLng, 1e-6)
        assertEquals(7.5, capped.maxLat, 1e-6)
        assertEquals(7.5, capped.maxLng, 1e-6)
    }

    @Test
    fun `contains check for church coordinates`() {
        val bounds = MapBounds(minLat = 48.0, minLng = 2.0, maxLat = 49.0, maxLng = 3.0)
        val churchInside = createDummyChurch(latitude = 48.5, longitude = 2.3)
        val churchOutside = createDummyChurch(latitude = 50.0, longitude = 2.3)

        assertTrue(bounds.contains(churchInside))
        assertFalse(bounds.contains(churchOutside))
    }

    @Test
    fun `contains check for other MapBounds`() {
        val outer = MapBounds(minLat = 40.0, minLng = 10.0, maxLat = 50.0, maxLng = 20.0)
        val inner = MapBounds(minLat = 42.0, minLng = 12.0, maxLat = 48.0, maxLng = 18.0)
        val overlapping = MapBounds(minLat = 38.0, minLng = 12.0, maxLat = 48.0, maxLng = 18.0)

        assertTrue(outer.contains(inner))
        assertFalse(outer.contains(overlapping))
    }

    private fun createDummyChurch(latitude: Double, longitude: Double): Church {
        return Church(
            id = UUID.randomUUID(),
            name = "Test Church",
            address = "Test Address",
            zipCode = "75001",
            city = "Paris",
            latitude = latitude,
            longitude = longitude,
            todaySchedules = emptyList(),
            tomorrowSchedules = emptyList()
        )
    }
}
