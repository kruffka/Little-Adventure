package com.example.little_adventure.data

import com.example.little_adventure.data.cities.NovosibirskCity
import com.example.little_adventure.data.cities.SolnechnyCity
import com.example.little_adventure.data.cities.SurgutCity
import com.example.little_adventure.model.City

/**
 * Список городов приложения.
 *
 * Чтобы добавить город: создай файл в data/cities (по образцу Novosibirsk.kt),
 * добавь его сюда в cities — и он появится в выборе города в настройках.
 * Прогресс у каждого города свой, потому что хранилище привязано к city.id.
 */
object CityCatalog {
    const val DEFAULT_CITY_ID = "novosibirsk"

    val cities: List<City> = listOf(NovosibirskCity, SurgutCity, SolnechnyCity)

    fun byId(id: String): City? = cities.firstOrNull { it.id == id }

    fun resolve(id: String?): City = byId(id ?: DEFAULT_CITY_ID) ?: cities.first()
}
