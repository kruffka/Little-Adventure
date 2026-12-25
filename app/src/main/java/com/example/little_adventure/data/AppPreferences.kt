package com.example.little_adventure.data

import android.content.Context
import com.example.little_adventure.model.City

/** Небольшие настройки приложения: выбранный город и показ онбординга. */
class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    var cityId: String
        get() = prefs.getString(KEY_CITY, CityCatalog.DEFAULT_CITY_ID) ?: CityCatalog.DEFAULT_CITY_ID
        set(value) = prefs.edit().putString(KEY_CITY, value).apply()

    var onboardingShown: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    fun currentCity(): City {
        // Солнечный больше не отдельный город — переводим сохранённый выбор в Сургут.
        if (cityId == CityCatalog.LEGACY_SOLNECHNY_CITY_ID) {
            cityId = CityCatalog.SURGUT_CITY_ID
        }
        return CityCatalog.resolve(cityId)
    }

    private companion object {
        const val KEY_CITY = "city_id"
        const val KEY_ONBOARDING = "onboarding_shown"
    }
}
