package com.example.little_adventure.util

import kotlin.math.*

/** Геометрия на сфере — без зависимостей от Android и карт. */
object GeoMath {

    private const val EARTH_RADIUS_METERS = 6_371_000.0

    /** Расстояние между двумя точками по формуле Haversine, метры. */
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * atan2(sqrt(a), sqrt(1 - a))
    }
}
