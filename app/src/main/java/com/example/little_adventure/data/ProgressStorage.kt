package com.example.little_adventure.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.little_adventure.model.AchievementProgress
import com.example.little_adventure.model.Distance
import com.yandex.mapkit.geometry.Point

/**
 * Локальное хранилище прогресса прогулки (SharedPreferences + JSON).
 *
 * id ачивок позиционные: индекс в списке = id. Если каталог ачивок обновили
 * и количество изменилось, сохранённый прогресс уже нельзя корректно
 * сопоставить, поэтому он сбрасывается.
 */
class ProgressStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val achievementsCount = AchievementsData.list.size

    fun saveAchievements(achievements: List<AchievementProgress>) {
        prefs.edit().putString(KEY_ACHIEVEMENTS, gson.toJson(achievements)).apply()
    }

    fun loadAchievements(): List<AchievementProgress> {
        val json = prefs.getString(KEY_ACHIEVEMENTS, null) ?: return emptyAchievements()
        val type = object : TypeToken<List<AchievementProgress>>() {}.type
        val saved = runCatching { gson.fromJson<List<AchievementProgress>>(json, type) }.getOrNull()
        return if (saved != null && saved.size == achievementsCount) saved else emptyAchievements()
    }

    fun saveTracePoints(points: MutableList<Point>) {
        prefs.edit().putString(KEY_TRACE, gson.toJson(points)).apply()
    }

    fun loadTracePoints(): MutableList<Point> {
        val json = prefs.getString(KEY_TRACE, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<Point>>() {}.type
        return runCatching { gson.fromJson<MutableList<Point>>(json, type) }.getOrNull() ?: mutableListOf()
    }

    fun saveDistance(distance: Distance) {
        prefs.edit().putString(KEY_DISTANCE, gson.toJson(distance)).apply()
    }

    fun loadDistance(): Distance {
        val json = prefs.getString(KEY_DISTANCE, null) ?: return Distance(0, 0)
        val type = object : TypeToken<Distance>() {}.type
        return runCatching { gson.fromJson<Distance>(json, type) }.getOrNull() ?: Distance(0, 0)
    }

    private fun emptyAchievements(): List<AchievementProgress> =
        List(achievementsCount) { AchievementProgress() }

    private companion object {
        const val PREFS_NAME = "user_achievements"
        const val KEY_ACHIEVEMENTS = "userAchievements"
        const val KEY_TRACE = "userTraceRoute"
        const val KEY_DISTANCE = "userDistance"
    }
}
