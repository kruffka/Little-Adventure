package com.example.little_adventure.data

import com.example.little_adventure.model.Achievement

/**
 * Каталог ачивок прогулки.
 *
 * id ачивки должен совпадать с её индексом в списке и с idx метки в [MarkersData]:
 * прогресс хранится позиционно, поэтому существующие записи не переставляем,
 * а новые добавляем в конец.
 */
object AchievementsData {
    val list = listOf(
        Achievement(
            id = 0,
            title = "Хмм?",
            description = "Розовая пантера",
            isSecret = true,
        ),
        Achievement(
            id = 1,
            title = "Аллилуйя",
            description = "Найти ангела",
            isSecret = true,
        ),
        Achievement(
            id = 2,
            title = "Дракоша в галошах",
            description = "Проникнуть за забор",
            isSecret = false,
        ),
        Achievement(
            id = 3,
            title = "Сказочный ****",
            description = "Гриб",
            isSecret = true,
        ),
        Achievement(
            id = 4,
            title = "Это не конфета",
            description = "Гуливер",
            isSecret = true,
        ),
        Achievement(
            id = 5,
            title = "Скорее распутывай",
            description = "Найти ленту Мёбиуса",
            isSecret = false,
        ),
        Achievement(
            id = 6,
            title = "Может поцелуй?",
            description = "Найти место для поцелуя",
            isSecret = true,
        ),
        Achievement(
            id = 7,
            title = "Ну давай-давай ч.1",
            description = "Найти качели раз",
            isSecret = false,
        ),
        Achievement(
            id = 8,
            title = "Ну давай-давай ч.2",
            description = "Найти качели два",
            isSecret = false,
        ),
        Achievement(
            id = 9,
            title = "Качели за военной горкой",
            description = "Прокатиться",
            isSecret = false,
        ),
        Achievement(
            id = 10,
            title = "Прохладенько",
            description = "Найти летом Снежную сибирскую стужу",
            isSecret = false,
        ),
        Achievement(
            id = 11,
            title = "Ну что, аниме?",
            description = "Угадать аниме",
            isSecret = false,
        ),
        Achievement(
            id = 12,
            title = "Змейка",
            description = "Найти питона на улице",
            isSecret = false,
        ),
        Achievement(
            id = 13,
            title = "Обнимашки?",
            description = "Приобнять обнимашку",
            isSecret = false,
        ),
        Achievement(
            id = 14,
            title = "Как отсюда выбраться?",
            description = "Найти Оазис",
            isSecret = false,
        ),
        Achievement(
            id = 15,
            title = "Всем пришвартоваться!",
            description = "Проникнуть на борт",
            isSecret = false,
        ),
        Achievement(
            id = 16,
            title = "Пу-пу-пу",
            description = "Потрогать рыбку у Фонтана",
            isSecret = false,
        ),
        Achievement(
            id = 17,
            title = "Классика",
            description = "Найти Тургенева",
            isSecret = true,
        ),
        Achievement(
            id = 18,
            title = "Декоративный камень",
            description = "Не споткнуться о камень",
            isSecret = false,
        ),
        Achievement(
            id = 19,
            title = "Сургут рядом",
            description = "Найти скульптуру Оленеводы",
            isSecret = true,
        ),
        Achievement(
            id = 20,
            title = "Ради Науки",
            description = "Погрызть камень",
            isSecret = false,
        ),
        Achievement(
            id = 21,
            title = "Японский камень",
            description = "Представить сколько собак гуляло рядом с ним..",
            isSecret = true,
        ),
        Achievement(
            id = 22,
            title = "Стихи",
            description = "Прочитать стихи Ахматовой",
            isSecret = true,
        ),
        Achievement(
            id = 23,
            title = "Алиса в стране чайников",
            description = "Попросить Алису выключить свет в кабинете",
            isSecret = false,
        ),
        Achievement(
            id = 24,
            title = "Оно того не стоило",
            description = "Посмотреть граффити",
            isSecret = true,
        ),
        Achievement(
            id = 25,
            title = "Качели I",
            description = "Пробраться и прокатиться",
            isSecret = false,
        ),
        Achievement(
            id = 26,
            title = "Качели II",
            description = "Пробраться и прокатиться",
            isSecret = true,
        ),
        Achievement(
            id = 27,
            title = "Качели III",
            description = "Пробраться и прокатиться",
            isSecret = true,
        ),
        Achievement(
            id = 28,
            title = "Качели IV",
            description = "Пробраться и прокатиться",
            isSecret = true,
        ),
        Achievement(
            id = 29,
            title = "Качели V",
            description = "Пробраться и прокатиться",
            isSecret = true,
        ),
        Achievement(
            id = 30,
            title = "Качели VI",
            description = "Пробраться и прокатиться",
            isSecret = true,
        ),
        Achievement(
            id = 31,
            title = "Любопытный кот",
            description = "Выполнить невыполнимую миссию",
            isSecret = true,
        ),
        Achievement(
            id = 32,
            title = "Тссс...",
            description = "Тихонько покачаться на качельках",
            isSecret = false,
        ),
        Achievement(
            id = 33,
            title = "Турист поневоле",
            description = "Посетить место где был Кокос",
            isSecret = true,
        ),
        Achievement(
            id = 34,
            title = "Улица Лескова",
            description = "Ну и Дом тоже Лескова",
            isSecret = true,
        ),
        Achievement(
            id = 35,
            title = "Лампочка",
            description = "Проверить работает ли лампочка",
            isSecret = false,
        ),
        Achievement(
            id = 36,
            title = "Дальнобойщик",
            description = "Сходить за тридяветь земель, чтобы увидеть рыбку",
            isSecret = true,
        ),
        Achievement(
            id = 37,
            title = "Краевед",
            description = "Найти медведя в городе",
            isSecret = false,
        ),
        Achievement(
            id = 38,
            title = "Исследователь",
            description = "Найти Дон Кихота",
            isSecret = false,
        ),
        Achievement(
            id = 39,
            title = "Peak",
            description = "Дойти до финальной точки",
            isSecret = false,
        ),
        Achievement(
            id = 40,
            title = "Царь сказал — и город есть",
            description = "Найти памятник царю, который подписал указ о городе, и не спросить, где его лошадь",
            isSecret = false,
        ),
        Achievement(
            id = 41,
            title = "Шкатулка с историей",
            description = "Найти музей в доме, который старше большинства экспонатов",
            isSecret = false,
        ),
        Achievement(
            id = 42,
            title = "Кто здесь живёт?",
            description = "Поздороваться с нарисованным жителем набережной",
            isSecret = true,
        ),
        Achievement(
            id = 43,
            title = "Дом, который не старый",
            description = "Найти театр «Старый дом» и сделать вид, что идёшь на премьеру",
            isSecret = false,
        ),
        Achievement(
            id = 44,
            title = "Кобзарь на районе",
            description = "Отыскать Тараса на улице Шевченко и не перепутать с поэтом из учебника",
            isSecret = false,
        ),
        Achievement(
            id = 45,
            title = "Ближе к звёздам",
            description = "Найти планетарий на плато и загадать желание, пока не стемнело",
            isSecret = false,
        ),
        Achievement(
            id = 46,
            title = "Точка отсчёта",
            description = "Найти часовню и решить, что город начинается отсюда",
            isSecret = false,
        ),
        Achievement(
            id = 47,
            title = "Первый камень",
            description = "Найти самый старый каменный храм и потрогать стену",
            isSecret = false,
        ),
        Achievement(
            id = 48,
            title = "Дом, который не дом",
            description = "Найти Дом Ленина, а внутри — филармонию. Не перепутать",
            isSecret = false,
        ),
        Achievement(
            id = 49,
            title = "Билет в прошлое",
            description = "Зайти в краеведческий и найти вещь старше города",
            isSecret = false,
        ),
        Achievement(
            id = 50,
            title = "Больше Большого",
            description = "Найти театр, который по площади больше Большого, и не поверить",
            isSecret = false,
        ),
        Achievement(
            id = 51,
            title = "На красный",
            description = "Найти светофор, который никуда не ведёт, и дождаться зелёного",
            isSecret = true,
        ),
        Achievement(
            id = 52,
            title = "Рубль, который не потратишь",
            description = "Найти памятник рублю и не потратить его на кофе",
            isSecret = true,
        ),
        Achievement(
            id = 53,
            title = "Спой, если сможешь",
            description = "Найти Высоцкого на Чаплыгина и спеть хотя бы одну строчку",
            isSecret = false,
        ),
        Achievement(
            id = 54,
            title = "Полосатый рейс",
            description = "Найти вход в зоопарк, где живёт лигр, и не купить слона",
            isSecret = false,
        ),
        Achievement(
            id = 55,
            title = "Нить ДНК",
            description = "Найти мышь, которая вяжет ДНК, и не мешать",
            isSecret = true,
        ),
        Achievement(
            id = 56,
            title = "Поезд ушёл",
            description = "Дойти до главного вокзала и не опоздать на свой поезд",
            isSecret = false,
        ),
        Achievement(
            id = 57,
            title = "Мост-великан",
            description = "Дойти до Бугринского моста и посчитать, сколько раз захочется обернуться",
            isSecret = false,
        ),
    )
}
