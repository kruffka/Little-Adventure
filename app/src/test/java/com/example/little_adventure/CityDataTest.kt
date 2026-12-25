package com.example.little_adventure

import com.example.little_adventure.data.CityCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Инварианты каталога городов: id точек идут подряд с нуля и совпадают с
 * индексом в списке, а города и названия точек не повторяются.
 */
class CityDataTest {

    @Test
    fun `в каждом городе id точек идут подряд и совпадают с индексом`() {
        CityCatalog.cities.forEach { city ->
            city.places.forEachIndexed { index, place ->
                assertEquals(index, place.id)
            }
        }
    }

    @Test
    fun `id городов уникальны`() {
        val ids = CityCatalog.cities.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `названия точек не пустые и уникальные внутри города`() {
        CityCatalog.cities.forEach { city ->
            val titles = city.places.map { it.title }
            assertTrue(titles.all { it.isNotBlank() })
            assertEquals(titles.size, titles.toSet().size)
        }
    }
}
