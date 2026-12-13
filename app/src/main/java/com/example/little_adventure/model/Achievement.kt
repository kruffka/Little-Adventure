package com.example.little_adventure.model

/** Ачивка: описание и признак «секретная» (до получения текст скрыт). */
data class Achievement(
    val id: Int,
    val title: String,
    val description: String,
    val isSecret: Boolean
)

/** Прогресс по ачивке, который сохраняется в SharedPreferences. */
data class AchievementProgress(
    var isUnlocked: Boolean = false,
    var unlockDate: String? = null
)

/** Пройденное расстояние и время в пути. */
data class Distance(
    var distanceMeters: Int,
    var distanceTimeSec: Long
)
