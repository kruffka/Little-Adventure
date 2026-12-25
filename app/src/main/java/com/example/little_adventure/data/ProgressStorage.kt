package com.example.little_adventure.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.little_adventure.model.AchievementProgress
import com.example.little_adventure.model.City
import com.example.little_adventure.model.Distance
import com.yandex.mapkit.geometry.Point

/**
 * Локальное хранилище прогресса прогулки (SharedPreferences + JSON).
 *
 * Ключи привязаны к городу, поэтому у городов прогресс независимый. id точек
 * позиционные: индекс в списке = id. Если точки дописали в конец, старый прогресс
 * сохраняется, а новые просто остаются пустыми. Если точек стало меньше
 * (удаление/перестановка), прогресс сбрасывается.
 *
 * Для Новосибирска поддерживается миграция со старых ключей без префикса.
 */
class ProgressStorage(context: Context, private val city: City) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val placesCount = city.places.size
    private val isLegacyCity = city.id == CityCatalog.DEFAULT_CITY_ID

    fun saveAchievements(achievements: List<AchievementProgress>) {
        prefs.edit().putString(key(KEY_ACHIEVEMENTS), gson.toJson(achievements)).apply()
    }

    fun loadAchievements(): List<AchievementProgress> {
        val json = prefs.getString(key(KEY_ACHIEVEMENTS), null)
            ?: legacyString(KEY_ACHIEVEMENTS_LEGACY)
            ?: return emptyAchievements()
        val type = object : TypeToken<List<AchievementProgress>>() {}.type
        val saved = runCatching { gson.fromJson<List<AchievementProgress>>(json, type) }.getOrNull()
        return when {
            saved == null -> emptyAchievements()
            saved.size == placesCount -> saved
            saved.size < placesCount ->
                saved + List(placesCount - saved.size) { AchievementProgress() }
            else -> emptyAchievements()
        }
    }

    fun saveTracePoints(points: MutableList<Point>) {
        prefs.edit().putString(key(KEY_TRACE), gson.toJson(points)).apply()
    }

    fun loadTracePoints(): MutableList<Point> {
        val json = prefs.getString(key(KEY_TRACE), null)
            ?: legacyString(KEY_TRACE_LEGACY)
            ?: return mutableListOf()
        val type = object : TypeToken<MutableList<Point>>() {}.type
        return runCatching { gson.fromJson<MutableList<Point>>(json, type) }.getOrNull() ?: mutableListOf()
    }

    fun saveDistance(distance: Distance) {
        prefs.edit().putString(key(KEY_DISTANCE), gson.toJson(distance)).apply()
    }

    fun loadDistance(): Distance {
        val json = prefs.getString(key(KEY_DISTANCE), null)
            ?: legacyString(KEY_DISTANCE_LEGACY)
            ?: return Distance(0, 0)
        val type = object : TypeToken<Distance>() {}.type
        return runCatching { gson.fromJson<Distance>(json, type) }.getOrNull() ?: Distance(0, 0)
    }

    private fun emptyAchievements(): List<AchievementProgress> =
        List(placesCount) { AchievementProgress() }

    private fun key(name: String): String = "${city.id}_$name"

    private fun legacyString(name: String): String? =
        if (isLegacyCity) prefs.getString(name, null) else null

    private companion object {
        const val PREFS_NAME = "user_achievements"
        const val KEY_ACHIEVEMENTS = "achievements"
        const val KEY_TRACE = "trace"
        const val KEY_DISTANCE = "distance"
        const val KEY_ACHIEVEMENTS_LEGACY = "userAchievements"
        const val KEY_TRACE_LEGACY = "userTraceRoute"
        const val KEY_DISTANCE_LEGACY = "userDistance"
    }
}
