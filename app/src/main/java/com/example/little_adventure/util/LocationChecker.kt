package com.example.little_adventure.util

import com.example.little_adventure.model.Place
import com.yandex.mapkit.location.Location

/**
 * Определяет, какие точки находятся рядом с пользователем.
 *
 * Пока точек немного, используется простой перебор — O(n) на одно обновление
 * координат. Если городов и точек станет много, это место стоит заменить на
 * пространственный индекс.
 */
class LocationChecker(private val places: List<Place>) {

    companion object {
        /** Радиус, в котором точка считается посещённой, метры. */
        const val RADIUS_METERS = 30.0
    }

    fun getPointsInRadius(currentLocation: Location): List<Place> {
        val lat = currentLocation.position.latitude
        val lon = currentLocation.position.longitude
        return places.filter { place ->
            GeoMath.distanceMeters(lat, lon, place.position.latitude, place.position.longitude) <= RADIUS_METERS
        }
    }
}
