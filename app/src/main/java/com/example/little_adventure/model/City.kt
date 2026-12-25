package com.example.little_adventure.model

import com.yandex.mapkit.geometry.Point

/** Город со своим набором точек. Прогресс хранится отдельно для каждого города. */
data class City(
    val id: String,
    val name: String,
    val subtitle: String,
    val center: Point,
    val initialZoom: Float = 13f,
    val places: List<Place>
)
