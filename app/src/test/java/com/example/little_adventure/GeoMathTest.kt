package com.example.little_adventure

import com.example.little_adventure.util.GeoMath

import org.junit.Assert.assertEquals
import org.junit.Test

class GeoMathTest {

    @Test
    fun `расстояние до самой себя равно нулю`() {
        assertEquals(0.0, GeoMath.distanceMeters(55.0300, 82.9200, 55.0300, 82.9200), 1e-6)
    }

    @Test
    fun `один градус широты — примерно 111 км`() {
        val distance = GeoMath.distanceMeters(55.0, 82.9, 56.0, 82.9)
        assertEquals(111_195.0, distance, 500.0)
    }

    @Test
    fun `расстояние симметрично`() {
        val forward = GeoMath.distanceMeters(55.0300, 82.9200, 55.0400, 82.9100)
        val backward = GeoMath.distanceMeters(55.0400, 82.9100, 55.0300, 82.9200)
        assertEquals(forward, backward, 1e-6)
    }
}
