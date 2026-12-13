package com.example.little_adventure

import com.example.little_adventure.data.AchievementsData
import com.example.little_adventure.data.MarkersData
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Инвариант каталога: id ачивки = её индекс = idx метки. Если он сломается,
 * прогресс начнёт сохраняться под чужими ачивками.
 */
class AchievementsDataTest {

    @Test
    fun `ачивки и метки идут параллельно`() {
        assertEquals(AchievementsData.list.size, MarkersData.list.size)

        AchievementsData.list.forEachIndexed { index, achievement ->
            assertEquals(index, achievement.id)
            assertEquals(index, MarkersData.list[index].idx)
        }
    }

    @Test
    fun `названия ачивок не повторяются`() {
        val titles = AchievementsData.list.map { it.title }
        assertEquals(titles.size, titles.toSet().size)
    }
}
