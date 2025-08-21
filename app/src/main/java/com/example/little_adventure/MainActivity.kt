package com.example.little_adventure
import android.Manifest
import android.app.Dialog
import android.os.Bundle
import android.widget.Toast
import com.yandex.mapkit.Animation
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraPosition
import androidx.appcompat.app.AppCompatActivity
import com.yandex.mapkit.MapKitFactory
import com.yandex.runtime.image.ImageProvider
import androidx.appcompat.widget.Toolbar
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
import android.text.method.ScrollingMovementMethod
import android.view.LayoutInflater
import android.view.View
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

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
const val ZOOM_BOUNDARY = 16.4f


// Данные для меток (координата + иконка + текст)
data class MarkerData(
    val idx: Int,
    val message: String,
    val position: Point,
    @DrawableRes val iconRes: Int,
    val text: String,
    var visited: Boolean,
    var inside: Boolean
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
        const val RADIUS_METERS = 50.0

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

    private fun createAchievementView(context: Context, achievement: Achievement): View {
        return LayoutInflater.from(context).inflate(R.layout.item_achievement, null).apply {
            // Находим элементы
            val imageView = findViewById<ImageView>(R.id.achievementImage)
            val titleTextView = findViewById<TextView>(R.id.achievementTitle)
            val descTextView = findViewById<TextView>(R.id.achievementDescription)
            val unlockDateTextView = findViewById<TextView>(R.id.unlockDate)
            val container = findViewById<LinearLayout>(R.id.achievementContainer)

            // Устанавливаем данные
            imageView.setImageResource(achievement.imageResId)
            titleTextView.text = achievement.title
            descTextView.text = achievement.description

            // Настройка в зависимости от того, разблокирована ли ачивка
            if (achievement.isUnlocked) {
                container.alpha = 1f
                unlockDateTextView.visibility = View.VISIBLE
                unlockDateTextView.text = "Получено: ${achievement.unlockDate}"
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
        dialog.findViewById<ImageView>(R.id.detailImage).setImageResource(achievement.imageResId)
        dialog.findViewById<TextView>(R.id.detailTitle).text = achievement.title
        dialog.findViewById<TextView>(R.id.detailDescription).text = achievement.description

        if (achievement.isUnlocked) {
            dialog.findViewById<TextView>(R.id.detailUnlockDate).text = "Получено: ${achievement.unlockDate}"
        } else {
            dialog.findViewById<TextView>(R.id.detailUnlockDate).text = "Еще не получено"
        }

        dialog.findViewById<View>(R.id.closeButton).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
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
        val imageResId: Int,
        val isUnlocked: Boolean = false,
        val unlockDate: String? = null
    )

    // save/load file start
    class MarkerPreferences(private val context: Context) {
        private val prefs = context.getSharedPreferences("marker_data", Context.MODE_PRIVATE)
        private val gson = Gson()

        fun saveMarkers(markers: List<MarkerData>) {
            val json = gson.toJson(markers)
            prefs.edit().putString("markers", json).apply()
        }

        fun getMarkers(): List<MarkerData> {
            val json = prefs.getString("markers", null)
            return if (json != null) {
                val type = object : TypeToken<List<MarkerData>>() {}.type
                gson.fromJson(json, type) ?: emptyList()
            } else {
                emptyList()
            }
        }
    }
    // save/load file end

    private lateinit var locationManager: LocationManager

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
            3000L,
            0.0,
            true,
            FilteringMode.OFF,
            locationListener
        )

        // Получаем последнее известное местоположение
        locationManager.requestSingleUpdate(locationListener)
    }
    // Настройки местоположения
    private val locationListener = object : LocationListener {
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

        markers.forEach { marker ->
            markers[marker.idx].inside = false

//            if (!markers[marker.idx].visited) {
//                if (markers[marker.idx].inside) {
//                    placemarks[marker.idx].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_red_svg)))
//                } else {
//                    placemarks[marker.idx].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_blue_svg)))
//                }
//            }
        }
        closest_locations.forEach { location ->
            if (!location.visited) {
                markers[location.idx].inside = true
//                placemarks[location.idx].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_red_svg)))
            }
        }


    }


      private lateinit var prev_loc: Point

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

        }

    }

    private fun logLocationInfo(location: Location) {
        if (showCoords) {
            val speed = (location.speed!!.toDouble() * 3.6).toInt() // km/h
            coordsText.setText("""Координаты: ${location.position.latitude}, ${location.position.longitude}
Точность: ${location.accuracy} метров
Скорость: ${speed} км/ч
Следов: ${routePoints.size}""".trimIndent())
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
    // Координаты для метки (Новосибирскя)
    private val startLocation = Point(55.00658380246109,82.93645149038588)

    //  cd C:\Users\andre\AppData\Local\Android\Sdk\platform-tools
    // .\adb.exe emu geo fix 82.93645149038588 55.00658380246109
    //
    val markers = listOf(
        MarkerData(0, "Набережная", Point(55.00658380246109,82.93645149038588), R.drawable.ic_pin_new_zoom, "Михайловская Набережная", false, false),
        MarkerData(1, "Чего-то еще", Point(55.013565406231386,82.935775039429), R.drawable.ic_pin_new_zoom, "Чего-то еще", false, false),
    )

    private val mapObjectTapListener = object : MapObjectTapListener {
        override fun onMapObjectTap(mapObject: MapObject, point: Point): Boolean {

            val markerData = mapObject.userData as? MarkerData
            val message = markerData?.message ?: "Неизвестный объект"
            val is_user_inside = markerData?.inside ?: false
            val idx = markerData?.idx ?: -1

            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()

            if (is_user_inside && !markers[idx].visited) {
                showCustomConfirmationDialog(
                    context = this@MainActivity,
                    title = "Вы собираетесь получить ачивку",
                    message = "Вы готовы?",
                    onConfirmed = {
                        // Действие при подтверждении
                        if (idx != -1) {
                            markers[idx].visited = true
                            placemarks[idx].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_visited)))
                        }
                        Toast.makeText(this@MainActivity, "Так держать", Toast.LENGTH_SHORT).show()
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

    private lateinit var markerPreferences: MarkerPreferences
    private fun loadSavedMarkers() {
        val savedMarkers = markerPreferences.getMarkers()

        if (savedMarkers.isNotEmpty()) {
            // Логирование для отладки
            Log.d("MarkerPreferences", "Загружено маркеров: ${savedMarkers.size}")
            savedMarkers.forEachIndexed { index, marker ->
                Log.d("MarkerPreferences",
                    "Маркер $index: ${marker.text} (${marker.position.latitude}, ${marker.position.longitude})")
            }
        } else {
            Log.d("MarkerPreferences", "Сохраненных маркеров нет")
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapKitFactory.setApiKey("") // todo вынести его отсюда!
        MapKitFactory.initialize(this) // Инициализация библиотеки
        binding = ActivityMainBinding.inflate(layoutInflater) // Раздуваем макет только после того, как установили API-ключ
        setContentView(binding.root) // Размещаем пользовательский интерфейс в экране активности

        // Инициализация cохранения в файлик
        markerPreferences = MarkerPreferences(this)
//        loadSavedMarkers()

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

//        // три точки сверху
//        val toolbar: Toolbar = findViewById(R.id.toolbar)
//        setSupportActionBar(toolbar)

        // gps кнопка слева
        binding.gpsButton.setOnClickListener {
            // Действия при нажатии
            performGpsAction()
        }
        binding.coordsButton.setOnClickListener {
            showCoordinates()
        }
        binding.achievementsButton.setOnClickListener {
            // Создаем список ачивок
            val achievements = listOf(
                Achievement(
                    id = 1,
                    title = "Первое путешествие",
                    description = "Посетите 5 разных мест на карте",
                    imageResId = R.drawable.achievements,
                    isUnlocked = true,
                    unlockDate = "12.12.2023"
                ),
                Achievement(
                    id = 2,
                    title = "Исследователь",
                    description = "Найдите 10 скрытых мест",
                    imageResId = R.drawable.achievements,
                    isUnlocked = false
                ),
                Achievement(
                    id = 3,
                    title = "Картограф",
                    description = "Добавьте 15 собственных меток",
                    imageResId = R.drawable.achievements,
                    isUnlocked = true,
                    unlockDate = "15.01.2024"
                ),
                Achievement(
                    id = 4,
                    title = "Тест",
                    description = "тест",
                    imageResId = R.drawable.achievements,
                    isUnlocked = true,
                    unlockDate = ""
                ),
                Achievement(
                    id = 5,
                    title = "Тест",
                    description = "тест",
                    imageResId = R.drawable.achievements,
                    isUnlocked = true,
                    unlockDate = ""
                ),
                Achievement(
                    id = 6,
                    title = "Тест",
                    description = "тест",
                    imageResId = R.drawable.achievements,
                    isUnlocked = true,
                    unlockDate = ""
                ),
                Achievement(
                    id = 7,
                    title = "Тест",
                    description = "тест",
                    imageResId = R.drawable.achievements,
                    isUnlocked = true,
                    unlockDate = ""
                )
            )
            showAchievementsDialog(this,achievements)
        }
        // под gps кнопка trace
        binding.traceButton.setOnClickListener {
            switchTraceMode()
        }
    }
    override fun onResume() {
        super.onResume()
//        loadSavedMarkers()
    }

    override fun onStart() {
        super.onStart()
        MapKitFactory.getInstance().onStart()
        binding.mapview.onStart()
    }

    override fun onStop() {
        binding.mapview.onStop()
        markerPreferences.saveMarkers(markers)

        MapKitFactory.getInstance().onStop()
        stopLocationUpdates()

        super.onStop()
    }

    override fun onDestroy() {
        markerPreferences.saveMarkers(markers)

        // Не забываем удалить слушатель
        binding.mapview.map.removeInputListener(inputListener)
        stopLocationUpdates()

        super.onDestroy()
    }

    private fun setupShowCoords() {
        coordsText = findViewById(R.id.coordsView)
        coordsText.movementMethod = ScrollingMovementMethod()
        coordsText.isVisible = false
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

    private val routePoints = mutableListOf<Point>()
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

    private var routePolyline = mutableListOf<PolylineMapObject>()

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
        val marker_svg = createBitmapFromVector(R.drawable.ic_pin_new_zoom)

        // Добавляем метки в цикле
        markers.forEachIndexed  { _, marker ->
            val placemark = mapObjectCollection.addPlacemark().apply {
                // Настройки внешнего вида метки
                setIcon(ImageProvider.fromBitmap(marker_svg))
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
                        if (markers[index].visited) {
                            placemarks[index].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_visited)))
                        } else if (markers[index].inside) {
                            placemarks[index].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_inside)))
                        } else {
                            placemarks[index].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_new)))
                        }
                    }

                    cameraPosition.zoom <= ZOOM_BOUNDARY && zoomValue >= ZOOM_BOUNDARY -> {
                        if (markers[index].visited) {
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
                                    createBitmapFromVector(R.drawable.ic_pin_new_zoom)
                                )
                            )
                        }
                    }
                }
            }

            zoomValue = cameraPosition.zoom // После изменения позиции камеры сохраняем величину зума
        }
    }



//    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
//        menuInflater.inflate(R.menu.toolbar_menu, menu)
//        return true
//    }
//
//    override fun onOptionsItemSelected(item: MenuItem): Boolean {
//        return when (item.itemId) {
//            R.id.action_settings -> {
//                // Обработка нажатия на Settings
//                true
//            }
//            R.id.action_about -> {
//                // Обработка нажатия на Search
//                true
//            }
//            R.id.action_exit -> {
//                // Обработка нажатия на Search
//                true
//            }
//            else -> super.onOptionsItemSelected(item)
//        }
//    }



}