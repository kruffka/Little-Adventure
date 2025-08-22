package com.example.little_adventure
import android.Manifest
import android.app.Activity
import android.app.Dialog
import android.os.Bundle
import android.widget.Toast
import com.yandex.mapkit.Animation
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraPosition
import androidx.appcompat.app.AppCompatActivity
import com.yandex.mapkit.MapKitFactory
import com.yandex.runtime.image.ImageProvider
import com.yandex.mapkit.map.CameraListener
import com.yandex.mapkit.map.CameraUpdateReason
import com.yandex.mapkit.map.Map
import com.yandex.mapkit.map.MapObjectTapListener
import com.yandex.mapkit.map.MapObject
import com.yandex.mapkit.map.PlacemarkMapObject
import com.yandex.mapkit.map.MapObjectCollection
import com.yandex.mapkit.map.InputListener
import com.yandex.mapkit.search.Session
import com.example.little_adventure.databinding.ActivityMainBinding
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import com.yandex.mapkit.map.GeoObjectSelectionMetadata
import com.yandex.mapkit.GeoObject
import com.yandex.mapkit.search.SearchOptions
import com.yandex.mapkit.search.Address
import com.yandex.mapkit.search.Response
import com.yandex.mapkit.search.SearchFactory
import com.yandex.mapkit.search.ToponymObjectMetadata
import com.yandex.runtime.Error
import com.yandex.mapkit.search.SearchManager
import com.yandex.mapkit.search.SearchManagerType
import android.util.Log
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.text.method.ScrollingMovementMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AlertDialog
import com.yandex.mapkit.layers.GeoObjectTapListener
import androidx.core.app.ActivityCompat
import androidx.core.view.isVisible
import com.yandex.mapkit.location.Location
import com.yandex.mapkit.location.LocationManager
import com.yandex.mapkit.user_location.UserLocationLayer
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationAvailability
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.yandex.mapkit.location.FilteringMode
import com.yandex.mapkit.location.LocationListener
import com.yandex.mapkit.location.LocationStatus
import com.yandex.mapkit.map.PolylineMapObject
import kotlin.collections.mutableListOf
import kotlin.math.*
import android.widget.LinearLayout
import android.widget.Button
import android.widget.EditText

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import nl.dionsegijn.konfetti.KonfettiView
import nl.dionsegijn.konfetti.models.Shape
import nl.dionsegijn.konfetti.models.Size
import kotlin.random.Random

import android.content.Intent
import android.graphics.drawable.Icon
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.fragment.app.Fragment

// Данные для меток (координата + иконка + текст)
data class MarkerData(
    val idx: Int,
    val message: String,
    val position: Point,
    @DrawableRes val iconRes: Int,
    val text: String,
    var inside: Boolean
)

data class AchievementProgress(
    var isUnlocked: Boolean = false,
    var unlockDate: String? = null
)

fun showCustomConfirmationDialog(
    context: Context,
    title: String,
    message: String,
    layoutResId: Int? = null,
    onConfirmed: () -> Unit,
    onCancelled: () -> Unit = {}
) {
    val builder = AlertDialog.Builder(context)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton("Да") { dialog, _ ->
            onConfirmed()
            dialog.dismiss()
        }
        .setNegativeButton("Нет") { dialog, _ ->
            onCancelled()
            dialog.dismiss()
        }
        .setOnCancelListener { onCancelled() }

    // Если нужно кастомное view
    layoutResId?.let { resId ->
        val customView = LayoutInflater.from(context).inflate(resId, null)
        builder.setView(customView)
    }

    builder.create().show()
}
class LocationChecker(private val markers: List<MarkerData>) {

    companion object {
        const val RADIUS_METERS = 30.0

    // Функция вычисления расстояния по формуле Haversine
        fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val earthRadius = 6371000.0 // meters

            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)

            val a = sin(dLat / 2) * sin(dLat / 2) +
                    cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                    sin(dLon / 2) * sin(dLon / 2)

            val c = 2 * atan2(sqrt(a), sqrt(1 - a))

            return earthRadius * c
        }
    }

    // Простой наивный перебор всех точек
    fun getPointsInRadiusSimple(currentLocation: Location): List<MarkerData> {
        return markers.filter { marker ->
            val distance = calculateDistance(
                currentLocation.position.latitude, currentLocation.position.longitude,
                marker.position.latitude, marker.position.longitude
            )
            distance <= RADIUS_METERS
        }
    }
}


class MainActivity : AppCompatActivity(), CameraListener {


    lateinit var locationManager: LocationManager

    // Координаты для метки (Новосибирскя)
    private val startLocation = Point(55.020569340187535,82.94318904765554)

    //  cd C:\Users\andre\AppData\Local\Android\Sdk\platform-tools
    // .\adb.exe emu geo fix 82.93645149038588 55.00658380246109
    //


    // Создаем список ачивок
    object AchievementsObject {
        var achievementsList = listOf(
            Achievement(
                id = 0,
                title = "Не заблудился (пока что)",
                description = "Откройте свою первую метку на карте",
                isSecret = false
            ),
            Achievement(
                id = 1,
                title = "Фасолька",
                description = "Купить попить и поесть в путь дорогу",
                isSecret = false
            ),
            Achievement(
                id = 2,
                title = "Хмм?",
                description = "Розовая пантера",
                isSecret = true
            ),
            Achievement(
                id = 3,
                title = "Аллилуйя",
                description = "Найти ангела",
                isSecret = true
            ),
            Achievement(
                id = 4,
                title = "Дракоша в галошх",
                description = "Проникнуть за забор",
                isSecret = false
            ),
            Achievement(
                id = 5,
                title = "Сказочный ****",
                description = "Гриб",
                isSecret = true
            ),
            Achievement(
                id = 6,
                title = "Это не конфета",
                description = "Гуливер",
                isSecret = true
            ),
            Achievement(
                id = 7,
                title = "Скорее распутывай",
                description = "Найти ленту Мёбиуса",
                isSecret = false
            ),
            Achievement(
                id = 8,
                title = "Может поцелуй?",
                description = "Найти место для поцелуя",
                isSecret = true
            ),
            Achievement(
                id = 9,
                title = "Ну давай-давай ч.1",
                description = "Найти качели раз",
                isSecret = false
            ),
            Achievement(
                id = 10,
                title = "Ну давай-давай ч.2",
                description = "Найти качели два",
                isSecret = false
            ),
            Achievement(
                id = 11,
                title = "Качели за военной горкой",
                description = "Прокатиться",
                isSecret = false
            ),
            Achievement(
                id = 12,
                title = "Прохладенько",
                description = "Найти летом Снежную сибирскую стужу",
                isSecret = false
            ),
            Achievement(
                id = 13,
                title = "Ну что, аниме?",
                description = "Угадать аниме",
                isSecret = false
            ),
            Achievement(
                id = 14,
                title = "Змейка",
                description = "Найти питона на улице",
                isSecret = false
            ),
            Achievement(
                id = 15,
                title = "Обнимашки?",
                description = "Приобнять обнимашку",
                isSecret = false
            ),
            Achievement(
                id = 16,
                title = "Как отсюда выбраться?",
                description = "Найти Оазис",
                isSecret = false
            ),
            Achievement(
                id = 17,
                title = "Всем пришвартоваться!",
                description = "Проникнуть на борт",
                isSecret = false
            ),
            Achievement(
                id = 18,
                title = "Пу-пу-пу",
                description = "Потрогать рыбку у Фонтана",
                isSecret = false
            ),
            Achievement(
                id = 19,
                title = "Классика",
                description = "Найти Тургенева",
                isSecret = true
            ),
            Achievement(
                id = 20,
                title = "Декоративный камень",
                description = "Не споткнуться о камень",
                isSecret = false
            ),
            Achievement(
                id = 21,
                title = "Сургут рядом",
                description = "Найти скульптуру Оленеводы",
                isSecret = true
            ),
            Achievement(
                id = 22,
                title = "Ради Науки",
                description = "Погрызть камень",
                isSecret = false
            ),
            Achievement(
                id = 23,
                title = "Японский камень",
                description = "Представить сколько собак гуляло рядом с ним..",
                isSecret = true
            ),
            Achievement(
                id = 24,
                title = "Стихи",
                description = "Прочитать стихи Ахматовой",
                isSecret = true
            ),
            Achievement(
                id = 25,
                title = "Алиса в стране чайников",
                description = "Попросить Алису выключить свет в кабинете",
                isSecret = false
            ),
            Achievement(
                id = 26,
                title = "Оно того не стоило",
                description = "Посмотреть граффити",
                isSecret = true
            ),
            Achievement(
                id = 27,
                title = "Качели I",
                description = "Пробраться и прокатиться",
                isSecret = false
            ),
            Achievement(
                id = 28,
                title = "Качели II",
                description = "Пробраться и прокатиться",
                isSecret = true
            ),
            Achievement(
                id = 29,
                title = "Качели III",
                description = "Пробраться и прокатиться",
                isSecret = true
            ),
            Achievement(
                id = 30,
                title = "Качели IV",
                description = "Пробраться и прокатиться",
                isSecret = true
            ),
            Achievement(
                id = 31,
                title = "Качели V",
                description = "Пробраться и прокатиться",
                isSecret = true
            ),
            Achievement(
                id = 32,
                title = "Качели VI",
                description = "Пробраться и прокатиться",
                isSecret = true
            ),
            Achievement(
                id = 33,
                title = "Любопытный кот",
                description = "Тут что-то должно быть если координаты не подвели",
                isSecret = true
            ),
            Achievement(
                id = 34,
                title = "Секретный Агент",
                description = "Проникнуть в Чикаго",
                isSecret = true
            ),
            Achievement(
                id = 35,
                title = "Тссс...",
                description = "Тихонько покачаться на качельках",
                isSecret = false
            ),
            Achievement(
                id = 36,
                title = "Турист поневоле",
                description = "Посетить место где был Кокос",
                isSecret = true
            ),
            Achievement(
                id = 37,
                title = "Улица Лескова",
                description = "Ну и Дом тоже Лескова",
                isSecret = true
            ),
            Achievement(
                id = 38,
                title = "Лампочка",
                description = "Проверить работает ли лампочка",
                isSecret = false
            ),
            Achievement(
                id = 39,
                title = "Дальнобойщик",
                description = "Сходить за тридяветь земель, чтобы увидеть рыбку",
                isSecret = true
            ),
            Achievement(
                id = 40,
                title = "Краевед",
                description = "Найти медведя в городе",
                isSecret = false
            ),
            Achievement(
                id = 41,
                title = "Исследователь",
                description = "Найти Дон Кихота",
                isSecret = false
            ),
            Achievement(
                id = 42,
                title = "Peak",
                description = "Дойти до финальной точки",
                isSecret = false
            )

        )
    }
    var userAchievements = List(AchievementsObject.achievementsList.size) { index ->
        AchievementProgress(
            isUnlocked = false,
            unlockDate = null
        )
    }

    var userDistance = Distance(0, 0)

    val markers = listOf(
        MarkerData(0, "Выйти из дома", Point(55.02044535608244,82.94367871895479), R.drawable.ic_pin_new_zoom, "Первые шаги", false),
        MarkerData(1, "Фасолька", Point(55.018801295917896,82.94509500261452), R.drawable.ic_start, "Вкусняшки?", inside = false),
        MarkerData(2, "Хмм", Point(55.017903186821975,82.94374366615878), R.drawable.ic_pin_new_zoom, "Pinkish", inside = false),
        MarkerData(3, "Ангел", Point(55.01959838423519,82.94669636818436), R.drawable.ic_pin_new_zoom, "Аллилуйя", inside = false),
        MarkerData(4, "За забором", Point(55.02042115738532,82.94727317298754), R.drawable.ic_pin_new_zoom, "Качели", inside = false),
        MarkerData(5, "Не конфета", Point(55.01958563041036,82.94893268571892), R.drawable.ic_pin_new_zoom, "Гуливер", inside = false),
        MarkerData(6, "?", Point(55.02017631619942,82.94656167716849), R.drawable.ic_pin_new_zoom, "Сказочный ****", inside = false),
        MarkerData(7, "Лента Мёбиуса", Point(55.01578326661023,82.94826694532155), R.drawable.ic_pin_new_zoom, "Математика", inside = false),
        MarkerData(8, "Первое свидание", Point(55.01565225983447,82.94782974525212), R.drawable.ic_pin_new_zoom, "Любоф", inside = false),
        MarkerData(9, "Ну давай-давай", Point(55.01861939727456,82.9460163003578), R.drawable.ic_pin_new_zoom, "Раз", inside = false),
        MarkerData(10, "Ну давай-давай", Point(55.01815638463347,82.94449531169809), R.drawable.ic_pin_new_zoom, "Два", inside = false),
        MarkerData(11, "Качелиии", Point(55.027578295307464,82.94030190609497), R.drawable.ic_pin_new_zoom, "Где-то тут", inside = false),
        MarkerData(12, "Не замерзай", Point(55.02671681092838,82.93955507610016), R.drawable.ic_pin_new_zoom, "Прохладненько", inside = false),
        MarkerData(13, "Аниме", Point(55.02228366450625,82.93920119286491), R.drawable.ic_pin_new_zoom, "Ну что", inside = false),
        MarkerData(14, "Сверху похоже", Point(55.024926368786396,82.94207782952212), R.drawable.ic_pin_new_zoom, "Змейка", inside = false),
        MarkerData(15, "Обнимаются", Point(55.023804577363755,82.95014591423892), R.drawable.ic_pin_new_zoom, "Обнимающие человечки", inside = false),
        MarkerData(16, "Вода? Пальмы? Песок?", Point(55.024390131765784,82.95042486397644), R.drawable.ic_pin_new_zoom, "Оазис", inside = false),
        MarkerData(17, "Матросы", Point(55.021119605123154,82.93239550208501), R.drawable.ic_pin_new_zoom, "Адмиралы", inside = false),
        MarkerData(18, "Драконыч", Point(55.018346596430014,82.93482185548024), R.drawable.ic_pin_new_zoom, "Гав", inside = false),
        MarkerData(19, "И.С. Тургенев", Point(55.02096263495173,82.94723181338131), R.drawable.ic_pin_new_zoom, "Тургенев", inside = false),
        MarkerData(20, "Декоративный камень", Point(55.01838385034477,82.93513834229648), R.drawable.ic_pin_new_zoom, "Скульптура", inside = false),
        MarkerData(21, "Скульптура", Point(55.0154273612931,82.93998246773926), R.drawable.ic_pin_new_zoom, "Оленеводы", inside = false),
        MarkerData(22, "Грызем", Point(55.015885463382205,82.93468001258229), R.drawable.ic_pin_new_zoom, "Гранит Науки", inside = false),
        MarkerData(23, "Новосибирск и Саппоро", Point(55.02454574692007,82.93577325950058), R.drawable.ic_pin_new_zoom, "Камень", inside = false),
        MarkerData(24, "Ахматовой", Point(55.01615120675739,82.94135203390398), R.drawable.ic_pin_new_zoom, "Стихи", inside = false),
        MarkerData(25, "Включи чайник", Point(55.01275005118775,82.9431356861816), R.drawable.ic_pin_new_zoom, "Алиса", inside = false),
        MarkerData(26, "Стоило ли того?", Point(55.01573656113844,82.96059920467732), R.drawable.ic_pin_new_zoom, "Пару граффити", inside = false),
        MarkerData(27, "Качели", Point(55.01201436788194,82.9422459027215), R.drawable.ic_pin_new_zoom, "Качели", inside = false),
        MarkerData(28, "Качели", Point(55.01200551634871,82.94693549194159), R.drawable.ic_pin_new_zoom, "Качели", inside = false),
        MarkerData(29, "Качели", Point(55.009243651074314,82.94334291682574), R.drawable.ic_pin_new_zoom, "Качели", inside = false),
        MarkerData(30, "Качели", Point(55.009158868146685,82.94434606299734), R.drawable.ic_pin_new_zoom, "Качели", inside = false),
        MarkerData(31, "Качели", Point(55.01202226994786,82.93707908413596), R.drawable.ic_pin_new_zoom, "Покатушки", inside = false),
        MarkerData(32, "Качели", Point(55.01065849729219,82.93545385394488), R.drawable.ic_pin_new_zoom, "Качели", inside = false),
        MarkerData(33, "Вау", Point(55.01435539217383,82.93611136651349), R.drawable.ic_pin_new_zoom, "А как", inside = false),
        MarkerData(34, "Было дело", Point(55.019766289654854,82.94099294360787), R.drawable.ic_pin_new_zoom, "Чикаго", inside = false),
        MarkerData(35, "Неплохо", Point(55.024761038881245,82.94698758487856), R.drawable.ic_pin_new_zoom, "Тихо", inside = false),
        MarkerData(36, "Тут был Кокос", Point(55.02438813764259,82.9468534744278), R.drawable.ic_pin_new_zoom, "Арт", inside = false),
        MarkerData(37, "Тут был Лесков", Point(55.02213837371844,82.94931100322995), R.drawable.ic_pin_new_zoom, "Дом", inside = false),
        MarkerData(38, "Светит?", Point(55.01455589023767,82.93115090237593), R.drawable.ic_pin_new_zoom, "Лампочка", inside = false),
        MarkerData(39, "Буль-буль", Point(55.008350565794146,82.95907162996417), R.drawable.ic_pin_new_zoom, "Рыба", inside = false),
        MarkerData(40, "Косолапый", Point(55.00850568097564,82.9591419929327), R.drawable.ic_pin_new_zoom, "Мишка", inside = false),
        MarkerData(41, "Дон Кихот", Point(55.00987065514145,82.93415447210518), R.drawable.ic_pin_new_zoom, "Дон Кихот", inside = false),
        MarkerData(42, "Финал", Point(55.01998291480041,82.93133761231631), R.drawable.ic_finish, "Peak", inside = false),

    )


    companion object {
        private var routePolyline = mutableListOf<PolylineMapObject>()
    }

    // TODO сделать подобное с шаблонами или как-то еще для userAchievements и coords..
    // TODO тут наверное гонки потоков повсюду -_-

    class AchievementsPreferences(private val context: Context) {
        private val prefs = context.getSharedPreferences("user_achievements", Context.MODE_PRIVATE)
        private val gson = Gson()
        val size = AchievementsObject.achievementsList.size

        fun saveAchievements(achievements: List<AchievementProgress>) {
            val json = gson.toJson(achievements)
            prefs.edit().putString("userAchievements", json).apply()
        }

        fun loadAchievements(): List<AchievementProgress> {
            val json = prefs.getString("userAchievements", null)
            return if (json != null) {
                val type = object : TypeToken<List<AchievementProgress>>() {}.type
                gson.fromJson(json, type) ?: createEmptyAchievementsList(size)
            } else {
                createEmptyAchievementsList(size)
            }
        }
        private fun createEmptyAchievementsList(size: Int): List<AchievementProgress> {
            return List(size) { AchievementProgress().apply { isUnlocked = false } }
        }

        fun saveTracePoints(src: MutableList<Point>) {
            val json = gson.toJson(src)
            prefs.edit().putString("userTraceRoute", json).apply()
        }
        fun loadTracePoints(): MutableList<Point> {
            val json = prefs.getString("userTraceRoute", null)
            return if (json != null) {
                val type = object : TypeToken<MutableList<Point>>() {}.type
                gson.fromJson(json, type) ?: mutableListOf()

            } else {
                mutableListOf()
            }
        }

        fun saveDistance(src: Distance) {
            val json = gson.toJson(src)
            prefs.edit().putString("userDistance", json).apply()
        }
        fun loadDistance(): Distance {
            val json = prefs.getString("userDistance", null)
            return if (json != null) {
                val type = object : TypeToken<Distance>() {}.type
                gson.fromJson(json, type) ?: Distance(0, 0)
            } else {
                Distance(0, 0)
            }
        }
    }
    private lateinit var userPreferences: AchievementsPreferences
    private fun loadUserAchievements() {
        userAchievements = userPreferences.loadAchievements()

        if (userAchievements.isNotEmpty()) {
            // Логирование для отладки
            Log.d("userPreferences", "Загружено ачивок: ${userAchievements.size}")
            userAchievements.forEachIndexed { index, data ->
                Log.d("userPreferences",
                    "Data $index: ${data.isUnlocked} ${data.unlockDate}")
            }
        } else {
            Log.d("userPreferences", "Сохраненных ачивок нет")
        }
    }

    private fun loadUserTracePoints() {
        routePoints = userPreferences.loadTracePoints()
        if (routePoints.isNotEmpty()) {
            // Логирование для отладки
            Log.d("userPreferences", "Загружено точек: ${routePoints.size}")
            for (point in routePoints) {
                Log.d("point", "(${point.longitude}, ${point.latitude})")
//                addTraceLineToRoute()
            }

        } else {
            Log.d("userPreferences", "Сохраненных точек нет")
        }
        addTraceLineToRoute()
    }
    private fun loadUserDistance() {
        userDistance = userPreferences.loadDistance()
        // Логирование для отладки
        Log.d("userPreferences", "Загружено расстояние: ${userDistance.distanceMeters} и время ${formatTime(userDistance.distanceTimeSec)}")

    }

    private fun saveUserAchievements() {
        userPreferences.saveAchievements(userAchievements)
    }

    private fun resetAllAchievements() {
        userAchievements = List(AchievementsObject.achievementsList.size) { index ->
            AchievementProgress(
                isUnlocked = false,
                unlockDate = null
            )
        }

        placemarks.forEach { placemark ->
            placemark.setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_new_zoom)))
        }

        saveUserAchievements()

    }

    private fun resetAllTracePoints() {
        routePolyline.forEach { polyline ->
            binding.mapview.map.mapObjects.remove(polyline)
        }
        routePolyline.clear()

        routePoints = mutableListOf()
        userPreferences.saveTracePoints(routePoints)

    }

    private fun resetAllDistance() {
        userDistance = Distance(0, 0)
        userPreferences.saveDistance(userDistance)
    }

    fun showConfetti(context: android.content.Context) {
        // Затем запускаем конфетти
        val activity = context as? Activity
        val rootView = activity?.window?.decorView?.findViewById<ViewGroup>(android.R.id.content)

        rootView?.let {
            val konfettiView = KonfettiView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }

            it.addView(konfettiView)

            konfettiView.build()
                .addColors(Color.YELLOW, Color.RED, Color.BLUE, Color.GREEN, Color.MAGENTA)
                .setDirection(0.0, 359.0)
                .setSpeed(1f, 5f)
                .setFadeOutEnabled(true)
                .setTimeToLive(2000L)
                .addShapes(Shape.Circle, Shape.Square)
                .addSizes(Size(8), Size(12), Size(16))
                .setPosition(
                    Random.nextInt(-100, konfettiView.width + 100).toFloat(),
                    Random.nextInt(-100, konfettiView.height + 100).toFloat()
                )
                .burst(100)

            // Удаляем View после анимации
            konfettiView.postDelayed({
                it.removeView(konfettiView)
            }, 2500)
        }
    }

    fun showToastWithConfetti(context: android.content.Context, message: String) {
        // Сначала показываем Toast
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()

        showConfetti(context)
    }

    private fun unlockAchievement(idx: Int) {
        userAchievements[idx].isUnlocked = true
        // Получить текущие дату и время
        val currentDateTime = LocalDateTime.now()
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        userAchievements[idx].unlockDate = currentDateTime.format(formatter)
    }
    private fun createAchievementView(context: Context, achievement: Achievement): View {
        return LayoutInflater.from(context).inflate(R.layout.item_achievement, null).apply {
            // Находим элементы
            val imageView = findViewById<ImageView>(R.id.achievementImage)
            val titleTextView = findViewById<TextView>(R.id.achievementTitle)
            val descTextView = findViewById<TextView>(R.id.achievementDescription)
            val unlockDateTextView = findViewById<TextView>(R.id.unlockDate)
            val container = findViewById<LinearLayout>(R.id.achievementContainer)

            // Устанавливаем данные
            imageView.setImageResource(R.drawable.achievements)
            titleTextView.text = achievement.title
            descTextView.text = if (achievement.isSecret && !userAchievements[achievement.id].isUnlocked) "Секретное \uD83D\uDC40" else achievement.description
            // Настройка в зависимости от того, разблокирована ли ачивка
            if (userAchievements[achievement.id].isUnlocked) {
                container.alpha = 1f
                unlockDateTextView.visibility = View.VISIBLE
                unlockDateTextView.text = "Получено: ${userAchievements[achievement.id].unlockDate}"
                container.background = ContextCompat.getDrawable(context, R.drawable.ic_launcher_background)
            } else {
                container.alpha = 0.6f
                unlockDateTextView.visibility = View.GONE
                container.background = ContextCompat.getDrawable(context, R.drawable.ic_launcher_background)
            }

            // Обработчик клика
            setOnClickListener {
                showAchievementDetails(achievement)
            }
        }
    }

    private fun showAchievementDetails(achievement: Achievement) {
        val dialog = Dialog(this).apply {
            setContentView(R.layout.dialog_achievement_detail)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
            )
        }

        // Заполняем данными
        dialog.findViewById<ImageView>(R.id.detailImage).setImageResource(R.drawable.achievements)
        dialog.findViewById<TextView>(R.id.detailTitle).text = achievement.title
        dialog.findViewById<TextView>(R.id.detailDescription).text =  if (achievement.isSecret && !userAchievements[achievement.id].isUnlocked) "Секретное \uD83D\uDC40" else achievement.description

        if (userAchievements[achievement.id].isUnlocked) {
            dialog.findViewById<TextView>(R.id.detailUnlockDate).text = "Получено: ${userAchievements[achievement.id].unlockDate}"
        } else {
            dialog.findViewById<TextView>(R.id.detailUnlockDate).text = "Еще не получено"
        }

        dialog.findViewById<View>(R.id.closeButton).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
    private fun dialogResetSomething(title: String, message: String, msgOnSuccess: String, onResetConfirmed: () -> Unit) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            hint = "12345"
        }

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setView(input)
            .setPositiveButton("Сбросить") { dialog, which ->
                if (input.text.toString() == "12345") {
                    onResetConfirmed()
                    Toast.makeText(this, msgOnSuccess, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Неверный код", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
    fun showAchievementsDialog(context: Context, achievements: List<Achievement>) {
        val dialog = Dialog(context).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setCancelable(true)
            setContentView(R.layout.dialog_achievements)

            // Настройка прозрачного фона
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT
            )

            // Убираем анимацию чтобы избежать ошибки
            window?.attributes?.windowAnimations = 0
        }

        val container = dialog.findViewById<LinearLayout>(R.id.achievementsContainer)
        val closeButton = dialog.findViewById<Button>(R.id.closeButton) // Добавляем кнопку

        // Очищаем контейнер и добавляем ачивки
        container.removeAllViews()

        achievements.forEach { achievement ->
            val achievementView = createAchievementView(context, achievement)
            container.addView(achievementView)
        }

        // Закрытие по кнопке
        closeButton.setOnClickListener {
            dialog.dismiss()
        }

        // Закрытие по клику вне диалога
        dialog.setCanceledOnTouchOutside(true)

        dialog.show()
    }

    // Data class для ачивки
    data class Achievement(
        val id: Int,
        val title: String,
        val description: String,
        val isSecret: Boolean
    )

    data class Distance(
        var distanceMeters: Int,
        var distanceTimeSec: Long
    )
    private fun SingleLocationUpdates() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                // Получаем последнее известное местоположение
                locationManager.requestSingleUpdate(locationListener)

            }

            ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) -> {
                Toast.makeText(
                    this,
                    "Для отслеживания местоположения нужны разрешения",
                    Toast.LENGTH_LONG
                ).show()

                requestLocationPermission()
            }

            else -> {
                requestLocationPermission()
            }
        }


    }
    private fun startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Подписываемся на обновления местоположения
        locationManager.subscribeForLocationUpdates(
            0.01,
            5 * 6000L, // хз почему, но 5 секунды здесь это 30к мс..
            0.0,
            true,
            FilteringMode.OFF,
            locationListener
        )

        // Получаем последнее известное местоположение
        locationManager.requestSingleUpdate(locationListener)
    }
    // Настройки местоположения
    val locationListener = object : LocationListener {
        override fun onLocationUpdated(location: Location) {
            updateUserLocationOnMap(location)
        }

        override fun onLocationStatusUpdated(status: LocationStatus) {
            when (status) {
                LocationStatus.NOT_AVAILABLE -> {
                    Toast.makeText(
                        this@MainActivity,
                        "Местоположение недоступно",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                LocationStatus.AVAILABLE -> {
                    // Местоположение доступно
                }
                else -> {
                    Toast.makeText(
                        this@MainActivity,
                        "Статус местоположения: $status",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private var userPlacemark: PlacemarkMapObject? = null
    // Функция для создания иконки программно
    private fun moveCameraToLocation(pos: Point) {
        val point = pos
        binding.mapview.map.move(
            CameraPosition(point, 17.0f, 0.0f, 0.0f),
            Animation(Animation.Type.SMOOTH, 1.0f),
            null
        )
    }
    private fun updateUserLocationOnMap(location: Location) {
        val point = Point(location.position.latitude, location.position.longitude)
        if (userPlacemark == null) {

            // Создаем маркер пользователя
            userPlacemark = binding.mapview.map.mapObjects.addPlacemark(point).apply {
                setUserData("user_location")
                isDraggable = false
                setText("Это я")
                isVisible = true
                zIndex = 2.0f // Основная иконка поверх фона

            }
            userPlacemark?.opacity = 0.4f

            prev_loc = point

        } else {
            // Обновляем позицию существующего маркера
            userPlacemark?.geometry = point
        }

        if (followGPS) {
            // Плавное перемещение камеры к новой позиции
            moveCameraToLocation(location.position)
        }

        // Логирование информации о местоположении
        logLocationInfo(location)

        // Логирование следа
        logTraceToArray(location)

        // Проверка ближайших локаций
        val locationChecker = LocationChecker(markers)
        val closest_locations = locationChecker.getPointsInRadiusSimple(location)
//        Log.d("closest", "${closest_locations.size}")
        Log.d("Coordinates", "point ${point.latitude}, ${point.longitude} ${System.currentTimeMillis()}")

        markers.forEach { marker ->
            markers[marker.idx].inside = false
        }
        closest_locations.forEach { location ->
            markers[location.idx].inside = true
        }


    }


    private lateinit var prev_loc: Point
    private var lastCallTime: Long = 0

    private fun logTraceToArray(location: Location) {

        val cur_loc = Point(location.position.latitude, location.position.longitude)
        val dist = LocationChecker.calculateDistance(cur_loc.latitude, cur_loc.longitude, prev_loc.latitude, prev_loc.longitude)

//        Log.d("haversineDistance", "cur ${cur_loc.longitude}, ${cur_loc.latitude} prev ${prev_loc.longitude}, ${prev_loc.latitude} dist $dist")

        if (dist > 10) { // 10 метров
            routePoints.add(cur_loc)
            if (traceModeEnabled) {
                addTraceLineToRoute()
            }
            prev_loc = cur_loc
            userDistance.distanceMeters += dist.toInt()
        }
        val currentTime = System.currentTimeMillis()
        if (lastCallTime > 0) {
            val secondsPassed = (currentTime - lastCallTime) / 1000
            userDistance.distanceTimeSec += secondsPassed
//            Log.d("time", "Прошло $secondsPassed секунд")
        }
        lastCallTime = currentTime


    }
    fun formatTime(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60

        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, secs)
        } else {
            String.format("%d:%02d", minutes, secs)
        }
    }
    private fun logLocationInfo(location: Location) {
        if (showCoords) {
            val speed = (location.speed!!.toDouble() * 3.6).toInt() // km/h
            coordsText.setText("""Время: ${formatTime(userDistance.distanceTimeSec)}; Метров: ${userDistance.distanceMeters}
Оставлено следов: ${routePoints.size}
Координаты: ${"%.5f, %.5f; %.2f м".format(location.position.latitude, location.position.longitude, location.accuracy)}
Скорость: ${speed} км/ч""".trimIndent())
        }
    }
    private fun stopLocationUpdates() {
        locationManager.unsubscribe(locationListener)
    }


    private lateinit var locationCallback: LocationCallback

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
//                    onLocationUpdated(location)
                    Log.d("coord", "$location.longitude, $location.latitude")

                }
            }

            override fun onLocationAvailability(availability: LocationAvailability) {
                if (!availability.isLocationAvailable) {
                    Toast.makeText(this@MainActivity,
                        "Местоположение недоступно", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    private fun checkUserLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Включаем отображение местоположения пользователя
        userLocationLayer.isVisible = true

        // Получаем последнее известное местоположение
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                location?.let {
                    val userLocation = Point(location.latitude, location.longitude)

                    if (followGPS) {
                        // Перемещаем камеру к местоположению пользователя
                        binding.mapview.map.move(
                            CameraPosition(userLocation, 16.0f, 0.0f, 0.0f),
                            Animation(Animation.Type.SMOOTH, 1f),
                            null
                        )
                    }
                }
            }
    }

    private fun checkLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                startLocationUpdates()
            }

            ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) -> {
                Toast.makeText(
                    this,
                    "Для отслеживания местоположения нужны разрешения",
                    Toast.LENGTH_LONG
                ).show()

                requestLocationPermission()
            }

            else -> {
                requestLocationPermission()
            }
        }
    }

    private fun requestLocationPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            LOCATION_PERMISSION_REQUEST_CODE
        )
    }
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates()
            } else {
                Toast.makeText(
                    this,
                    "Разрешение на местоположение отклонено",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private lateinit var userLocationLayer: UserLocationLayer
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var followGPS: Boolean = false
    private var showCoords: Boolean = false
    private lateinit var coordsText: TextView

    // Идентификатор запроса разрешений
    private val LOCATION_PERMISSION_REQUEST_CODE = 1001
    private var zoomValue: Float = 12.5f // Для хранения текущего зума
    // Создаем коллекцию для хранения созданных меток
    val placemarks = mutableListOf<PlacemarkMapObject>()
    private lateinit var mapObjectCollection: MapObjectCollection // Коллекция различных объектов на карте
    private lateinit var binding: ActivityMainBinding
    lateinit var searchManager: SearchManager
    lateinit var searchSession: Session
       private val mapObjectTapListener = object : MapObjectTapListener {
        override fun onMapObjectTap(mapObject: MapObject, point: Point): Boolean {

            val markerData = mapObject.userData as? MarkerData
            val idx = markerData?.idx ?: -1
            val message = (markerData?.message ?: "Неизвестный объект") +
                    if (userAchievements[idx].isUnlocked) ": \uD83D\uDE0E✅" else ": \uD83D\uDE33❌"
            val is_user_inside = markerData?.inside ?: false

            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()

            if (is_user_inside && !userAchievements[idx].isUnlocked) {
                showCustomConfirmationDialog(
                    context = this@MainActivity,
                    title = "Вы собираетесь получить ачивку",
                    message = "Вы готовы?",
                    onConfirmed = {
                        // Действие при подтверждении
                        if (idx != -1) {
                            unlockAchievement(idx)
                            saveUserAchievements()
                            placemarks[idx].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_visited)))
                        }
                        vibratePhone()
                        showToastWithConfetti(this@MainActivity, "Так держать \uD83C\uDF8A")
                    },
                    onCancelled = {
                        // Действие при отмене
                        Toast.makeText(this@MainActivity, "Заходите еще", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            return true
        }
    }


    private val searchListener = object : Session.SearchListener {

        override fun onSearchResponse(response: Response) {
            try {
                val firstResult = response.collection.children.firstOrNull()?.obj
                if (firstResult != null) {
                    val toponymMetadata = firstResult.metadataContainer?.getItem(ToponymObjectMetadata::class.java)

                    // Строим информационное сообщение
                    val message = buildString {
                        // Название места
                        append("🔍 Название: ${firstResult.name ?: "не указано"}\n")

                        // Координаты
                        firstResult.geometry.firstOrNull()?.point?.let { point ->
                            append("🌐 Координаты: ${point.latitude}, ${point.longitude}")
                        }

                        // Адресная информация
                        if (toponymMetadata != null) {
//                            append("🏠 Адрес: ${toponymMetadata.address?.formattedAddress ?: "не указан"}\n")

                            // Детали адреса
                            toponymMetadata.address?.components?.forEach { component ->
                                when {
                                    component.kinds.contains(Address.Component.Kind.DISTRICT) -> {
                                        append("\n- Район: ${component.name}")
                                    }
                                    component.kinds.contains(Address.Component.Kind.STREET) -> {
                                        append("\n- Улица: ${component.name}")
                                    }
                                    component.kinds.contains(Address.Component.Kind.HOUSE) -> {
                                        append("\n- Дом: ${component.name}")
                                    }
                                }
                            }
                        }

                    }

                    // Выводим в лог
                    Log.d("SearchInfo", message)

                    // Создаем кастомный Toast с прокруткой
                    showMultiPartToast(applicationContext, message)

                } else {
                    Toast.makeText(applicationContext, "Ничего не найдено", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("SearchError", "Ошибка обработки результатов", e)
                Toast.makeText(applicationContext, "Ошибка при обработке данных", Toast.LENGTH_SHORT).show()
            }
        }

        override fun onSearchError(p0: Error) {
            TODO("Not yet implemented")
        }
    }
    fun showMultiPartToast(context: Context, fullMessage: String) {
        val parts = fullMessage.split("\n")  // Разделяем по строкам

        parts.forEachIndexed { index, part ->
            Handler(Looper.getMainLooper()).postDelayed({
                Toast.makeText(context, part, Toast.LENGTH_SHORT).show()
            }, index * 1000L)  // Показываем каждую часть с интервалом 2 секунды
        }
    }
    val inputListener = object : InputListener {
        override fun onMapTap(map: Map, point: Point) {
            searchSession = searchManager.submit(point, 20, SearchOptions(), searchListener)
        }

        override fun onMapLongTap(map: Map, point: Point) {
            // Handle long tap ...
        }
    }

    object SelectionManager {
        private var currentSelection: GeoObjectSelectionMetadata? = null

        fun handleTap(geoObject: GeoObject?, map: Map) {
            val newSelection = geoObject?.metadataContainer
                ?.getItem(GeoObjectSelectionMetadata::class.java)

            if (newSelection == currentSelection) {
                map.deselectGeoObject()
                currentSelection = null
            } else {
                currentSelection = newSelection
                newSelection?.let { map.selectGeoObject(it) }
            }
        }
    }
    private val tapListener = GeoObjectTapListener { event ->
        SelectionManager.handleTap(event.geoObject, binding.mapview.map)
        true
    }

    private fun startForegroundService() {
        val serviceIntent = Intent(this, ForegroundService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(this, serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }

    private fun stopForegroundService() {
        val serviceIntent = Intent(this, ForegroundService::class.java)
        stopService(serviceIntent)
    }


    fun vibratePhone() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                val randomNumber = Random.nextInt(1, 255)
                vibrator.vibrate(VibrationEffect.createOneShot(400, randomNumber))
            } catch (e: Exception) { // просто так, вибратор на самом деле безопасный
                Toast.makeText(this, "Не безоопасный вибратор", Toast.LENGTH_SHORT).show()

            }
        } else {
            vibrator.vibrate(400)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Для работы на onStops
//        ForegroundService.registerTaskCallback {
//            SingleLocationUpdates()
//        }

        MapKitFactory.setApiKey("") // todo вынести его отсюда!
        MapKitFactory.initialize(this) // Инициализация библиотеки
        binding = ActivityMainBinding.inflate(layoutInflater) // Раздуваем макет только после того, как установили API-ключ
        setContentView(binding.root) // Размещаем пользовательский интерфейс в экране активности

        // Инициализация cохранения в файлик
        userPreferences = AchievementsPreferences(this)
        loadUserAchievements()
        loadUserTracePoints()
        loadUserDistance()

        // Инициализация Fused Location Provider
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        // Получаем слой местоположения пользователя
        val mapKit = MapKitFactory.getInstance()
        userLocationLayer = mapKit.createUserLocationLayer(binding.mapview.mapWindow)
        // Проверяем и запрашиваем разрешения

        // Получаем LocationManager из MapKit
        locationManager = MapKitFactory.getInstance().createLocationManager()
        setupLocationCallback()
        checkLocationPermission()
        moveToStartLocation() // Перемещаем камеру в определенную область на карте
        setMarkerInStartLocation() // Устанавливаем маркер на карте
        setupShowCoords() // Сверху окошечко с текстом координат

        binding.mapview.map.addCameraListener(this) // Добавляем карте слушатель камеры для слежки за изменением величины зума
        binding.mapview.map.addTapListener(tapListener) // Добавляем карте слушатель тапов по объектам
        searchManager = SearchFactory.getInstance().createSearchManager(SearchManagerType.ONLINE)
        binding.mapview.map.addInputListener(inputListener) // Добавляем слушатель тапов по карте с извлечением информации

//        mapView.map.isRotateGesturesEnabled = false // Блокировка поворота
        binding.mapview.map.isFastTapEnabled = true        // Быстрое нажатие


        // gps кнопка слева
        binding.gpsButton.setOnClickListener {
            // Действия при нажатии
            performGpsAction()
        }
        binding.coordsButton.setOnClickListener {
            showCoordinates()
        }
        binding.coordsButton.setOnLongClickListener {
            dialogResetSomething("Сброс пройденного времени и расстояния",
                "Для сброса введите код:",
                "Расстояние и время сброшены",
                onResetConfirmed = {
                    resetAllDistance()
                })
            true
        }

        binding.achievementsButton.setOnClickListener {
            showAchievementsDialog(this, AchievementsObject.achievementsList)
            vibratePhone()
            showConfetti(this@MainActivity)
        }
        binding.achievementsButton.setOnLongClickListener {
            dialogResetSomething("Сброс достижений",
                "Для сброса всех достижений введите код:",
                "Ачивки сброшены",
                onResetConfirmed = {
                    resetAllAchievements()
                })
            true
        }
        // под gps кнопка trace
        binding.traceButton.setOnClickListener {
            switchTraceMode()
        }

        binding.traceButton.setOnLongClickListener {
            dialogResetSomething("Сброс следов",
                "Для сброса следов введите код:",
                "Следы сброшены",
                onResetConfirmed = {
                    resetAllTracePoints()
                })
            true
        }
    }
    override fun onResume() {
        super.onResume()

    }

    override fun onStart() {
        super.onStart()
        startForegroundService()

        MapKitFactory.getInstance().onStart()
        binding.mapview.onStart()
    }

    override fun onStop() {
        binding.mapview.onStop()
        userPreferences.saveDistance(userDistance)
        userPreferences.saveTracePoints(routePoints)
        MapKitFactory.getInstance().onStop()
        Log.d("check test", "onstop")

        super.onStop()
    }

    override fun onDestroy() {

        userPreferences.saveDistance(userDistance)
        userPreferences.saveTracePoints(routePoints)
        Toast.makeText(this, "Сохранил следы и расстояние", Toast.LENGTH_SHORT).show()
        stopForegroundService()

        // Не забываем удалить слушатель
        binding.mapview.map.removeInputListener(inputListener)
        stopLocationUpdates()

        super.onDestroy()
    }

    private fun setupShowCoords() {
        coordsText = findViewById(R.id.coordsView)
        coordsText.movementMethod = ScrollingMovementMethod()
        coordsText.isVisible = false
        coordsText.setTextColor(Color.WHITE)
        showCoords = false;
    }

    private fun showCoordinates() {
        showCoords = !showCoords
        if (showCoords){
            coordsText.isVisible = true
            Toast.makeText(this, "Показываю", Toast.LENGTH_SHORT).show()
        } else {
            coordsText.isVisible = false
            Toast.makeText(this, "Не показываю", Toast.LENGTH_SHORT).show()
        }
    }
    private fun performGpsAction() {
        checkUserLocation()
        followGPS = !followGPS

        if (followGPS) {
            Toast.makeText(this, "Ищу-ищу.. вроде нашел", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Отключаю движение камеры за стрелкой", Toast.LENGTH_SHORT).show()
        }
    }
    private var traceModeEnabled = false

    private var routePoints = mutableListOf<Point>()
    private fun switchTraceMode() {
        traceModeEnabled = !traceModeEnabled
        val status = if (traceModeEnabled) "ON" else "OFF"
        val message = "Следы $status 🔍"

        if (traceModeEnabled) {
            routePolyline.forEach { line ->
                line.apply {
                    isVisible = true
                    strokeWidth = 5f // Толщина линии
                    outlineColor = 0xFFFFFFFF.toInt() // Белая обводка
                    outlineWidth = 1f // Толщина обводки
                }
                line.setStrokeColor(0xFF0066FF.toInt()) // Синий цвет
            }
        } else {
            routePolyline.forEach { line ->
                line.apply { isVisible = false }
            }
        }

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }


    private val MAX_POINTERS_TO_SAVE = 50000
    private fun addTraceLineToRoute() {
        // Создаем линию маршрута
        val line = binding.mapview.map.mapObjects.addPolyline(
            com.yandex.mapkit.geometry.Polyline(routePoints)
        )
        if (routePolyline.size >= MAX_POINTERS_TO_SAVE) {
            if (traceModeEnabled) {
                Toast.makeText(this, "Достигли лимита точек", Toast.LENGTH_SHORT).show()
            }
            routePolyline.removeAt(0)
            routePoints.removeAt(0)
        }
        routePolyline.add(line)
    }

    private fun createBitmapFromVector(art: Int): Bitmap? {
        val drawable = ContextCompat.getDrawable(this, art) ?: return null
        val bitmap = Bitmap.createBitmap(
            drawable.intrinsicWidth,
            drawable.intrinsicHeight,
            Bitmap.Config.ARGB_8888
        ) ?: return null
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun setMarkerInStartLocation() {
        mapObjectCollection = binding.mapview.map.mapObjects // Инициализируем коллекцию различных объектов на карте

        // Добавляем метки в цикле
        markers.forEachIndexed  { _, marker ->
            val placemark = mapObjectCollection.addPlacemark().apply {
                // Настройки внешнего вида метки
                setIcon(ImageProvider.fromBitmap(createBitmapFromVector(marker.iconRes)))
                setText(marker.text)
                setOpacity(0.7f)
                geometry = marker.position
            }
            placemarks.add(placemark)
            placemark.addTapListener(mapObjectTapListener)
            placemark.setUserData(marker)

        }

    }
    private fun moveToStartLocation() {
        binding.mapview.map.move(
            CameraPosition(startLocation, zoomValue, 0.0f, 0.0f),
            Animation(Animation.Type.SMOOTH, 2f),
            null


        )
    }
    private val ZOOM_BOUNDARY = 18.0f

    override fun onCameraPositionChanged(
        map: Map,
        cameraPosition: CameraPosition,
        cameraUpdateReason: CameraUpdateReason,
        finished: Boolean
    ) {
        if (finished) { // Если камера закончила движение

            when(cameraUpdateReason) {
                CameraUpdateReason.APPLICATION -> {
                }

                CameraUpdateReason.GESTURES -> {
                    // Изменение жестами пользователя
                    followGPS = false
                }
                else -> {
                }
            }
            placemarks.forEachIndexed { index, marker ->

                when {
                    cameraPosition.zoom >= ZOOM_BOUNDARY && zoomValue <= ZOOM_BOUNDARY -> {
                        if (userAchievements[index].isUnlocked) {
                            placemarks[index].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_visited)))
                        } else if (markers[index].inside) {
                            placemarks[index].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_inside)))
                        } else {
                            placemarks[index].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_new)))
                        }
                    }

                    cameraPosition.zoom <= ZOOM_BOUNDARY && zoomValue >= ZOOM_BOUNDARY -> {
                        if (userAchievements[index].isUnlocked) {
                            placemarks[index].setIcon(
                                ImageProvider.fromBitmap(
                                    createBitmapFromVector(R.drawable.ic_pin_visited_zoom)
                                )
                            )
                        } else if (markers[index].inside) {
                            placemarks[index].setIcon(
                                ImageProvider.fromBitmap(
                                    createBitmapFromVector(R.drawable.ic_pin_inside_zoom)
                                )
                            )
                        } else {
                            placemarks[index].setIcon(
                                ImageProvider.fromBitmap(
                                    createBitmapFromVector(markers[index].iconRes)
                                )
                            )
                        }
                    }
                }
            }

            zoomValue = cameraPosition.zoom // После изменения позиции камеры сохраняем величину зума
        }
    }



}