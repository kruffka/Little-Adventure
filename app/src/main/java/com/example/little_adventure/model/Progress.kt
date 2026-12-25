package com.example.little_adventure.model

/** Прогресс по точке, который сохраняется в SharedPreferences. */
data class AchievementProgress(
    var isUnlocked: Boolean = false,
    var unlockDate: String? = null
)

/** Пройденное расстояние и время в пути. */
data class Distance(
    var distanceMeters: Int,
    var distanceTimeSec: Long
)
