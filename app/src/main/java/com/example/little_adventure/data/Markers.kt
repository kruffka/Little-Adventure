package com.example.little_adventure.data

import com.example.little_adventure.R
import com.example.little_adventure.model.MarkerData

import com.yandex.mapkit.geometry.Point

/**
 * Метки на карте. idx метки совпадает с id ачивки в [AchievementsData],
 * message — подпись метки, text — всплывающая подсказка.
 */
object MarkersData {
    val list = listOf(
        MarkerData(0, "Хмм", Point(55.01793751825109, 82.9464668186425), R.drawable.ic_pin_new_zoom, "Pinkish", false),
        MarkerData(1, "Ангел", Point(55.01960066170252, 82.94743785707664), R.drawable.ic_pin_new_zoom, "Аллилуйя", false),
        MarkerData(2, "За забором", Point(55.020397551380064, 82.94745301502867), R.drawable.ic_pin_new_zoom, "Качели", false),
        MarkerData(3, "Не конфета", Point(55.01953477384675, 82.9489246390918), R.drawable.ic_pin_new_zoom, "Гуливер", false),
        MarkerData(4, "?", Point(55.020177142896124, 82.94674077653046), R.drawable.ic_pin_new_zoom, "Сказочный ****", false),
        MarkerData(5, "Лента Мёбиуса", Point(55.015779413470604, 82.94827968581437), R.drawable.ic_pin_new_zoom, "Математика", false),
        MarkerData(6, "Первое свидание", Point(55.0156746524653, 82.9485460961367), R.drawable.ic_pin_new_zoom, "Любоф", false),
        MarkerData(7, "Ну давай-давай", Point(55.01861169154775, 82.94603373471637), R.drawable.ic_pin_new_zoom, "Раз", false),
        MarkerData(8, "Ну давай-давай", Point(55.01814521120186, 82.9448741737214), R.drawable.ic_pin_new_zoom, "Два", false),
        MarkerData(9, "Качелиии", Point(55.027578295307464, 82.94030190609497), R.drawable.ic_pin_new_zoom, "Где-то тут", false),
        MarkerData(10, "Не замерзай", Point(55.02671681092838, 82.93955507610016), R.drawable.ic_pin_new_zoom, "Прохладненько", false),
        MarkerData(11, "Аниме", Point(55.02233763227572, 82.94004227848285), R.drawable.ic_pin_new_zoom, "Ну что", false),
        MarkerData(12, "Сверху похоже", Point(55.02491990522831, 82.94506859384057), R.drawable.ic_pin_new_zoom, "Змейка", false),
        MarkerData(13, "Обнимаются", Point(55.02380571460805, 82.95303375943803), R.drawable.ic_pin_new_zoom, "Обнимающие человечки", false),
        MarkerData(14, "Вода? Пальмы? Песок?", Point(55.02456200374164, 82.95349456371135), R.drawable.ic_pin_new_zoom, "Оазис", false),
        MarkerData(15, "Матросы", Point(55.021119605123154, 82.93239550208501), R.drawable.ic_pin_new_zoom, "Адмиралы", false),
        MarkerData(16, "Драконыч", Point(55.018360079960146, 82.93629155604074), R.drawable.ic_pin_new_zoom, "Гав", false),
        MarkerData(17, "И.С. Тургенев", Point(55.0209612317398, 82.94794065066239), R.drawable.ic_pin_new_zoom, "Тургенев", false),
        MarkerData(18, "Декоративный камень", Point(55.01856999337797, 82.93587193907044), R.drawable.ic_pin_new_zoom, "Скульптура", false),
        MarkerData(19, "Скульптура", Point(55.01543471443979, 82.94073031878655), R.drawable.ic_pin_new_zoom, "Оленеводы", false),
        MarkerData(20, "Грызем", Point(55.01589045766843, 82.93544050597457), R.drawable.ic_pin_new_zoom, "Гранит Науки", false),
        MarkerData(21, "Новосибирск и Саппоро", Point(55.0245620247328, 82.93725242766324), R.drawable.ic_pin_new_zoom, "Камень", false),
        MarkerData(22, "Ахматовой", Point(55.01613695271485, 82.94221441402856), R.drawable.ic_pin_new_zoom, "Стихи", false),
        MarkerData(23, "Включи чайник", Point(55.01278681422009, 82.9437550411783), R.drawable.ic_pin_new_zoom, "Алиса", false),
        MarkerData(24, "Стоило ли того?", Point(55.015746581536945, 82.96138082366976), R.drawable.ic_pin_new_zoom, "Пару граффити", false),
        MarkerData(25, "Качели", Point(55.01210380797132, 82.9417992469811), R.drawable.ic_pin_new_zoom, "Качели", false),
        MarkerData(26, "Качели", Point(55.01199710135917, 82.94731809678414), R.drawable.ic_pin_new_zoom, "Качели", false),
        MarkerData(27, "Качели", Point(55.00923350788084, 82.94407796652395), R.drawable.ic_pin_new_zoom, "Качели", false),
        MarkerData(28, "Качели", Point(55.00897618814925, 82.94492495361432), R.drawable.ic_pin_new_zoom, "Качели", false),
        MarkerData(29, "Качели", Point(55.01199214511097, 82.9374233857483), R.drawable.ic_pin_new_zoom, "Покатушки", false),
        MarkerData(30, "Качели", Point(55.010590673362586, 82.93593195770175), R.drawable.ic_pin_new_zoom, "Качели", false),
        MarkerData(31, "Невозможно", Point(55.01438342689191, 82.93738876855684), R.drawable.ic_pin_new_zoom, "А как", false),
        MarkerData(32, "Неплохо", Point(55.024696076051406, 82.94812888327581), R.drawable.ic_pin_new_zoom, "Тихо", false),
        MarkerData(33, "Тут был Кокос", Point(55.02437768022848, 82.9483479354035), R.drawable.ic_pin_new_zoom, "Арт", false),
        MarkerData(34, "Тут был Лесков", Point(55.02211071059323, 82.95002290149638), R.drawable.ic_pin_new_zoom, "Дом", false),
        MarkerData(35, "Светит?", Point(55.014542097700755, 82.93150981637844), R.drawable.ic_pin_new_zoom, "Лампочка", false),
        MarkerData(36, "Буль-буль", Point(55.00835504639937, 82.9594363150723), R.drawable.ic_pin_new_zoom, "Рыба", false),
        MarkerData(37, "Косолапый", Point(55.00849948103826, 82.95951732327345), R.drawable.ic_pin_new_zoom, "Мишка", false),
        MarkerData(38, "Дон Кихот", Point(55.00987296832516, 82.93489898335174), R.drawable.ic_pin_new_zoom, "Дон Кихот", false),
        MarkerData(39, "Финал", Point(55.019982728626665, 82.93169908397775), R.drawable.ic_finish, "Peak", false),
        MarkerData(40, "Александр III", Point(55.012315, 82.924388), R.drawable.ic_pin_new_zoom, "Городское начало", false),
        MarkerData(41, "Музей на Набережной", Point(55.011709, 82.925491), R.drawable.ic_pin_new_zoom, "Обская, 4", false),
        MarkerData(42, "Прибрежный житель", Point(55.007692, 82.933563), R.drawable.ic_pin_new_zoom, "Стрит-арт", false),
        MarkerData(43, "Старый дом", Point(55.007540, 82.939003), R.drawable.ic_pin_new_zoom, "Театр", false),
        MarkerData(44, "Тарас Шевченко", Point(55.020372, 82.937050), R.drawable.ic_pin_new_zoom, "Кобзарь", false),
        MarkerData(45, "Планетарий", Point(54.980359, 83.034462), R.drawable.ic_pin_new_zoom, "Звёзды", false),
        MarkerData(46, "Часовня", Point(55.026520, 82.921457), R.drawable.ic_pin_new_zoom, "Открытка", false),
        MarkerData(47, "Александр Невский", Point(55.019547, 82.922477), R.drawable.ic_pin_new_zoom, "Первый храм", false),
        MarkerData(48, "Дом Ленина", Point(55.027917, 82.922220), R.drawable.ic_pin_new_zoom, "Филармония", false),
        MarkerData(49, "Краеведческий", Point(55.028770, 82.920264), R.drawable.ic_pin_new_zoom, "Музей", false),
        MarkerData(50, "Оперный театр", Point(55.030408, 82.924890), R.drawable.ic_pin_new_zoom, "Опера", false),
        MarkerData(51, "Памятник светофору", Point(55.020340, 82.926825), R.drawable.ic_pin_new_zoom, "Зелёный", false),
        MarkerData(52, "Стела рублю", Point(55.024468, 82.927194), R.drawable.ic_pin_new_zoom, "Удача", false),
        MarkerData(53, "Высоцкий", Point(55.025954, 82.927112), R.drawable.ic_pin_new_zoom, "Песня", false),
        MarkerData(54, "Зоопарк", Point(55.056818, 82.888899), R.drawable.ic_pin_new_zoom, "Лигр", false),
        MarkerData(55, "Мышь с ДНК", Point(54.849036, 83.106022), R.drawable.ic_pin_new_zoom, "ДНК", false),
        MarkerData(56, "Вокзал", Point(55.035321, 82.895483), R.drawable.ic_pin_new_zoom, "Поезд", false),
        MarkerData(57, "Бугринский мост", Point(54.976258, 82.961103), R.drawable.ic_pin_new_zoom, "Высота", false),
    )
}
