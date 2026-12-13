package com.example.little_adventure.model

import androidx.annotation.DrawableRes
import com.yandex.mapkit.geometry.Point

/** Точка маршрута на карте. idx совпадает с id ачивки в [AchievementsData]. */
data class MarkerData(
    val idx: Int,
    val message: String,
    val position: Point,
    @DrawableRes val iconRes: Int,
    val text: String,
    var inside: Boolean
)
