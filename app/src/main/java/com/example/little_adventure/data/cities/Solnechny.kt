package com.example.little_adventure.data.cities

import com.example.little_adventure.model.City
import com.example.little_adventure.model.Place
import com.example.little_adventure.model.PlaceCategory
import com.yandex.mapkit.geometry.Point

/**
 * Солнечный: 6 точек. id идут подряд с 0 и совпадают с индексом в списке —
 * по ним хранится прогресс. Новые точки добавляем в конец.
 */
internal val SolnechnyCity = City(
    id = "solnechny",
    name = "Солнечный",
    subtitle = "Посёлок рядом с Сургутом",
    center = Point(61.280700, 73.185200),
    initialZoom = 14f,
    places = listOf(
        Place(
            id = 0,
            title = "Кедры здесь главные",
            description = "Пройтись по Кедросаду между Сибирской и Строителей",
            isSecret = false,
            category = PlaceCategory.CITY,
            position = Point(61.282309, 73.188832),
            markerLabel = "Кедросад",
            markerHint = "Кедры",
        ),
        Place(
            id = 1,
            title = "Тишина по расписанию",
            description = "Найти модельную библиотеку на Сибирской, 8А",
            isSecret = false,
            category = PlaceCategory.CULTURE,
            position = Point(61.282513, 73.181191),
            markerLabel = "Библиотека",
            markerHint = "Тише!",
        ),
        Place(
            id = 2,
            title = "Юные Пикассо",
            description = "Дойти до детской школы искусств на Строителей, 22",
            isSecret = false,
            category = PlaceCategory.CULTURE,
            position = Point(61.281733, 73.182901),
            markerLabel = "Школа искусств",
            markerHint = "Пикассо",
        ),
        Place(
            id = 3,
            title = "Князь Невский рядом с Обью",
            description = "Найти храм Александра Невского на Строителей, 1/1",
            isSecret = false,
            category = PlaceCategory.CITY,
            position = Point(61.277782, 73.193495),
            markerLabel = "Храм",
            markerHint = "Невский",
        ),
        Place(
            id = 4,
            title = "Атлант, который держит небо",
            description = "Дойти до спорткомплекса «Атлант» на Спортивной, 1",
            isSecret = false,
            category = PlaceCategory.FUN,
            position = Point(61.277883, 73.187182),
            markerLabel = "Атлант",
            markerHint = "Спорт",
        ),
        Place(
            id = 5,
            title = "КСК: культура, спорт и дискотека",
            description = "Найти КСК «Солнечный» на Космонавтов, 17",
            isSecret = false,
            category = PlaceCategory.CULTURE,
            position = Point(61.281802, 73.177442),
            markerLabel = "КСК",
            markerHint = "Космонавтов 17",
        ),
    )
)
