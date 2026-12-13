package com.example.little_adventure.util

import com.example.little_adventure.model.MarkerData

import com.yandex.mapkit.location.Location

/**
 * Определяет, какие метки находятся рядом с пользователем.
 *
 * Пока точек немного, используется простой перебор — O(n) на одно обновление
 * координат. Если маршрутов станет много, это место стоит заменить на
 * пространственный индекс.
 */
class LocationChecker(private val markers: List<MarkerData>) {

    companion object {
        /** Радиус, в котором метка считается посещённой, метры. */
        const val RADIUS_METERS = 30.0
    }

    fun getPointsInRadius(currentLocation: Location): List<MarkerData> {
        val lat = currentLocation.position.latitude
        val lon = currentLocation.position.longitude
        return markers.filter { marker ->
            GeoMath.distanceMeters(lat, lon, marker.position.latitude, marker.position.longitude) <= RADIUS_METERS
        }
    }
}
