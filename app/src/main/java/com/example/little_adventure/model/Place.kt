package com.example.little_adventure.model

import com.yandex.mapkit.geometry.Point

/** Категория точки — используется для иконки на карте и подписи в карточке. */
enum class PlaceCategory { ART, MONUMENT, FUN, CULTURE, CITY }

/**
 * Одна точка маршрута: и ачивка, и метка на карте.
 *
 * Раньше это были два параллельных списка (Achievement + MarkerData), которые
 * связывались индексом. Теперь всё лежит в одном объекте, поэтому id = индекс
 * в списке города и прогресс не может «съехать» на чужую ачивку.
 */
data class Place(
    val id: Int,
    val title: String,
    val description: String,
    val isSecret: Boolean,
    val category: PlaceCategory,
    val position: Point,
    val markerLabel: String,
    val markerHint: String,
    var inside: Boolean = false
)
