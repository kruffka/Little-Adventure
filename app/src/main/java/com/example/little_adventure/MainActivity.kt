package com.example.little_adventure
import android.Manifest
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.method.ScrollingMovementMethod
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.example.little_adventure.data.AchievementsData
import com.example.little_adventure.data.MarkersData
import com.example.little_adventure.data.ProgressStorage
import com.example.little_adventure.databinding.ActivityMainBinding
import com.example.little_adventure.model.AchievementProgress
import com.example.little_adventure.model.Distance
import com.example.little_adventure.model.MarkerData
import com.example.little_adventure.ui.showAchievementDetails
import com.example.little_adventure.ui.showAchievementsDialog
import com.example.little_adventure.ui.showCustomConfirmationDialog
import com.example.little_adventure.ui.showResetDialog
import com.example.little_adventure.util.GeoMath
import com.example.little_adventure.util.LocationChecker
import com.yandex.mapkit.Animation
import com.yandex.mapkit.GeoObject
import com.yandex.mapkit.MapKitFactory
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.geometry.Polyline
import com.yandex.mapkit.layers.GeoObjectTapListener
import com.yandex.mapkit.location.FilteringMode
import com.yandex.mapkit.location.Location
import com.yandex.mapkit.location.LocationListener
import com.yandex.mapkit.location.LocationManager
import com.yandex.mapkit.location.LocationStatus
import com.yandex.mapkit.map.CameraListener
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.CameraUpdateReason
import com.yandex.mapkit.map.GeoObjectSelectionMetadata
import com.yandex.mapkit.map.InputListener
import com.yandex.mapkit.map.Map
import com.yandex.mapkit.map.MapObject
import com.yandex.mapkit.map.MapObjectCollection
import com.yandex.mapkit.map.MapObjectTapListener
import com.yandex.mapkit.map.PlacemarkMapObject
import com.yandex.mapkit.map.PolylineMapObject
import com.yandex.mapkit.search.Address
import com.yandex.mapkit.search.Response
import com.yandex.mapkit.search.SearchFactory
import com.yandex.mapkit.search.SearchManager
import com.yandex.mapkit.search.SearchManagerType
import com.yandex.mapkit.search.SearchOptions
import com.yandex.mapkit.search.Session
import com.yandex.mapkit.search.ToponymObjectMetadata
import com.yandex.mapkit.user_location.UserLocationLayer
import com.yandex.runtime.Error
import com.yandex.runtime.image.ImageProvider
import kotlin.math.*
import kotlin.random.Random
import nl.dionsegijn.konfetti.KonfettiView
import nl.dionsegijn.konfetti.models.Shape
import nl.dionsegijn.konfetti.models.Size
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class MainActivity : AppCompatActivity(), CameraListener {


    private lateinit var locationManager: LocationManager

    // Стартовая камера — первая точка маршрута.
    private val startLocation = MarkersData.list.first().position


    // Создаем список ачивок
    var userAchievements = List(AchievementsData.list.size) { index ->
        AchievementProgress(
            isUnlocked = false,
            unlockDate = null
        )
    }

    var userDistance = Distance(0, 0)

    val markers = MarkersData.list

    private val locationChecker = LocationChecker(markers)

    /** Линия следа на карте: одна на весь маршрут. */
    private var routePolyline: PolylineMapObject? = null

    companion object {
        private const val TAG = "LittleAdventure"

        /** Сколько точек следа храним: старые отбрасываем, чтобы не росла память. */
        private const val MAX_TRACE_POINTS = 50_000

        /** Код для сброса прогресса (защита от случайного долгого нажатия). */
        private const val RESET_CODE = "12345"

        /** Минимальное расстояние между точками следа, метры. */
        private const val MIN_TRACE_DISTANCE_METERS = 10.0

        /** Задержка между частями многострочного тоста, миллисекунды. */
        private const val TOAST_PART_DELAY_MS = 1000L

        private val UNLOCK_DATE_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

        private const val TRACE_WIDTH = 5f
        private const val TRACE_OUTLINE_WIDTH = 1f
        private val TRACE_COLOR = 0xFF0066FF.toInt()
    }

    private lateinit var progressStorage: ProgressStorage
    private fun loadUserAchievements() {
        userAchievements = progressStorage.loadAchievements()
        Log.d(TAG, "Загружено ачивок: ${userAchievements.count { it.isUnlocked }} из ${userAchievements.size}")
    }

    private fun loadUserTracePoints() {
        routePoints = progressStorage.loadTracePoints()
        Log.d(TAG, "Загружено точек следа: ${routePoints.size}")
        addTraceLineToRoute()
    }

    private fun loadUserDistance() {
        userDistance = progressStorage.loadDistance()
        Log.d(TAG, "Пройдено ${userDistance.distanceMeters} м за ${formatTime(userDistance.distanceTimeSec)}")
    }

    private fun saveUserAchievements() {
        progressStorage.saveAchievements(userAchievements)
    }

    private fun resetAllAchievements() {
        userAchievements = List(AchievementsData.list.size) { AchievementProgress() }

        placemarks.forEachIndexed { index, placemark ->
            placemark.setIcon(
                ImageProvider.fromBitmap(
                    createBitmapFromVector(markerIconFor(index, zoomValue >= ZOOM_BOUNDARY))
                )
            )
        }

        saveUserAchievements()

    }

    private fun resetAllTracePoints() {
        routePolyline?.let { binding.mapview.map.mapObjects.remove(it) }
        routePolyline = null

        routePoints = mutableListOf()
        progressStorage.saveTracePoints(routePoints)
    }

    private fun resetAllDistance() {
        userDistance = Distance(0, 0)
        progressStorage.saveDistance(userDistance)
    }

    private fun showConfetti(context: Context) {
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

    private fun showToastWithConfetti(context: Context, message: String) {
        // Сначала показываем Toast
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()

        showConfetti(context)
    }

    private fun unlockAchievement(idx: Int) {
        val progress = userAchievements.getOrNull(idx) ?: return
        progress.isUnlocked = true
        progress.unlockDate = LocalDateTime.now().format(UNLOCK_DATE_FORMAT)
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

        // Точность 5 м, обновление не чаще раза в 5 секунд, без фонового режима:
        // отдельного foreground-сервиса в приложении нет.
        locationManager.subscribeForLocationUpdates(
            5.0,
            5_000L,
            0.0,
            false,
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
        val placemark = userPlacemark
        if (placemark == null) {
            userPlacemark = binding.mapview.map.mapObjects.addPlacemark(point).apply {
                setUserData("user_location")
                isDraggable = false
                setText("Это я")
                isVisible = true
                zIndex = 2.0f // Основная иконка поверх фона
                opacity = 0.4f
            }
        } else {
            placemark.geometry = point
        }

        if (followGPS) {
            moveCameraToLocation(location.position)
        }

        logTraceToArray(location)
        logLocationInfo(location)

        // Обновляем, какие метки сейчас в радиусе срабатывания, и перерисовываем
        // иконки только у тех меток, где состояние реально изменилось.
        val previousInside = markers.map { it.inside }
        markers.forEach { it.inside = false }
        locationChecker.getPointsInRadius(location).forEach { it.inside = true }
        markers.forEachIndexed { index, marker ->
            if (previousInside[index] != marker.inside) {
                placemarks.getOrNull(index)?.setIcon(
                    ImageProvider.fromBitmap(
                        createBitmapFromVector(markerIconFor(index, zoomValue >= ZOOM_BOUNDARY))
                    )
                )
            }
        }
    }

    private var prevLocation: Point? = null
    private var lastCallTime: Long = 0

    private fun logTraceToArray(location: Location) {
        val currentPoint = Point(location.position.latitude, location.position.longitude)
        val previousPoint = prevLocation
        if (previousPoint == null) {
            prevLocation = currentPoint
        } else {
            val distance = GeoMath.distanceMeters(
                currentPoint.latitude, currentPoint.longitude,
                previousPoint.latitude, previousPoint.longitude
            )
            if (distance > MIN_TRACE_DISTANCE_METERS) {
                routePoints.add(currentPoint)
                trimTracePoints()
                if (traceModeEnabled) {
                    addTraceLineToRoute()
                }
                prevLocation = currentPoint
                userDistance.distanceMeters += distance.roundToInt()
            }
        }

        val now = System.currentTimeMillis()
        if (lastCallTime > 0) {
            userDistance.distanceTimeSec += (now - lastCallTime) / 1000
        }
        lastCallTime = now
    }

    private fun formatTime(seconds: Long): String {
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
            val speed = ((location.speed ?: 0.0) * 3.6).toInt() // km/h
            coordsText.setText("""Время: ${formatTime(userDistance.distanceTimeSec)}; Метров: ${userDistance.distanceMeters}
Оставлено следов: ${routePoints.size}
Координаты: ${"%.5f, %.5f; %.2f м".format(location.position.latitude, location.position.longitude, location.accuracy ?: 0.0)}
Скорость: ${speed} км/ч""".trimIndent())
        }
    }
    private fun stopLocationUpdates() {
        locationManager.unsubscribe(locationListener)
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
    private var activeDialog: Dialog? = null
    private lateinit var searchManager: SearchManager
    private lateinit var searchSession: Session
    private val mapObjectTapListener = object : MapObjectTapListener {
        override fun onMapObjectTap(mapObject: MapObject, point: Point): Boolean {
            // Тап по пользовательской метке или другому объекту карты — не наша метка.
            val markerData = mapObject.userData as? MarkerData ?: return false
            val idx = markerData.idx
            val isUnlocked = userAchievements.getOrNull(idx)?.isUnlocked == true

            val message = markerData.message + if (isUnlocked) ": \uD83D\uDE0E✅" else ": \uD83D\uDE33❌"
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()

            if (markerData.inside && !isUnlocked) {
                showCustomConfirmationDialog(
                    context = this@MainActivity,
                    title = "Вы собираетесь получить ачивку",
                    message = "Вы готовы?",
                    onConfirmed = {
                        unlockAchievement(idx)
                        saveUserAchievements()
                        placemarks.getOrNull(idx)?.setIcon(
                            ImageProvider.fromBitmap(
                                createBitmapFromVector(markerIconFor(idx, zoomValue >= ZOOM_BOUNDARY))
                            )
                        )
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

        override fun onSearchError(error: Error) {
            Log.e(TAG, "Ошибка поиска по тапу: isValid=${error.isValid}")
            Toast.makeText(applicationContext, "Не удалось получить адрес точки", Toast.LENGTH_SHORT).show()
        }
    }
    private fun showMultiPartToast(context: Context, fullMessage: String) {
        val parts = fullMessage.split("\n")  // Разделяем по строкам

        parts.forEachIndexed { index, part ->
            Handler(Looper.getMainLooper()).postDelayed({
                Toast.makeText(context, part, Toast.LENGTH_SHORT).show()
            }, index * TOAST_PART_DELAY_MS)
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

    private fun vibratePhone() {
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

        val apiKey = BuildConfig.YANDEX_MAPS_API_KEY
        if (apiKey.isBlank()) {
            Log.e(TAG, "YANDEX_MAPS_API_KEY не задан — добавьте его в local.properties")
            Toast.makeText(
                this,
                "Не задан ключ Yandex MapKit: добавьте YANDEX_MAPS_API_KEY в local.properties",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }
        MapKitFactory.setApiKey(apiKey)
        MapKitFactory.initialize(this)
        binding = ActivityMainBinding.inflate(layoutInflater) // Раздуваем макет только после того, как установили API-ключ
        setContentView(binding.root) // Размещаем пользовательский интерфейс в экране активности

        // Инициализация cохранения в файлик
        progressStorage = ProgressStorage(this)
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
        checkLocationPermission()
        moveToStartLocation() // Перемещаем камеру в определенную область на карте
        setMarkerInStartLocation() // Устанавливаем маркер на карте
        setupShowCoords() // Сверху окошечко с текстом координат

        binding.mapview.map.addCameraListener(this) // Добавляем карте слушатель камеры для слежки за изменением величины зума
        binding.mapview.map.addTapListener(tapListener) // Добавляем карте слушатель тапов по объектам
        searchManager = SearchFactory.getInstance().createSearchManager(SearchManagerType.ONLINE)
        binding.mapview.map.addInputListener(inputListener) // Добавляем слушатель тапов по карте с извлечением информации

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
            showResetDialog(
                this,
                "Сброс пройденного времени и расстояния",
                "Для сброса введите код:",
                "Расстояние и время сброшены",
                RESET_CODE
            ) { resetAllDistance() }
            true
        }

        binding.achievementsButton.setOnClickListener {
            activeDialog?.dismiss()
            activeDialog = showAchievementsDialog(this, AchievementsData.list, userAchievements) { achievement ->
                activeDialog?.dismiss()
                activeDialog = showAchievementDetails(this, achievement, userAchievements)
            }
            vibratePhone()
        }
        binding.achievementsButton.setOnLongClickListener {
            showResetDialog(
                this,
                "Сброс достижений",
                "Для сброса всех достижений введите код:",
                "Ачивки сброшены",
                RESET_CODE
            ) { resetAllAchievements() }
            true
        }
        // под gps кнопка trace
        binding.traceButton.setOnClickListener {
            switchTraceMode()
        }

        binding.traceButton.setOnLongClickListener {
            showResetDialog(
                this,
                "Сброс следов",
                "Для сброса следов введите код:",
                "Следы сброшены",
                RESET_CODE
            ) { resetAllTracePoints() }
            true
        }
    }
    override fun onStart() {
        super.onStart()
        if (!::binding.isInitialized) return
        MapKitFactory.getInstance().onStart()
        binding.mapview.onStart()
    }

    override fun onStop() {
        if (!::binding.isInitialized) {
            super.onStop()
            return
        }
        if (::progressStorage.isInitialized) {
            progressStorage.saveDistance(userDistance)
            progressStorage.saveTracePoints(routePoints)
        }
        binding.mapview.onStop()
        MapKitFactory.getInstance().onStop()

        super.onStop()
    }

    override fun onDestroy() {
        // onCreate мог выйти раньше (нет ключа MapKit) — тогда ничего не сохраняем.
        if (::progressStorage.isInitialized && ::binding.isInitialized) {
            progressStorage.saveDistance(userDistance)
            progressStorage.saveTracePoints(routePoints)

            binding.mapview.map.removeInputListener(inputListener)
            binding.mapview.map.removeCameraListener(this)
            if (::searchSession.isInitialized) searchSession.cancel()
            activeDialog?.dismiss()
            stopLocationUpdates()
        }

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
        followGPS = !followGPS
        checkUserLocation()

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
        if (traceModeEnabled) {
            addTraceLineToRoute()
        }
        routePolyline?.isVisible = traceModeEnabled
        Toast.makeText(
            this,
            if (traceModeEnabled) "Следы ON \uD83D\uDD0D" else "Следы OFF \uD83D\uDD0D",
            Toast.LENGTH_SHORT
        ).show()
    }

    /**
     * Перерисовывает линию следа по накопленным точкам.
     *
     * Держим один PolylineMapObject и обновляем его точки, а не создаём новую
     * линию на каждое обновление координат: иначе карта забивается объектами,
     * а геометрия многократно дублируется.
     */
    private fun trimTracePoints() {
        while (routePoints.size > MAX_TRACE_POINTS) {
            routePoints.removeAt(0)
        }
    }

    private fun addTraceLineToRoute() {
        if (routePoints.size < 2) return
        trimTracePoints()

        val points = routePoints.toList()
        val polyline = routePolyline ?: binding.mapview.map.mapObjects
            .addPolyline(Polyline(points))
            .also { line ->
                line.strokeWidth = TRACE_WIDTH
                line.outlineWidth = TRACE_OUTLINE_WIDTH
                line.outlineColor = Color.WHITE
                line.setStrokeColor(TRACE_COLOR)
                routePolyline = line
            }

        polyline.geometry = Polyline(points)
        polyline.isVisible = traceModeEnabled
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
        if (!finished) return

        if (cameraUpdateReason == CameraUpdateReason.GESTURES) {
            // Пользователь сам двигает карту — перестаём следовать за GPS.
            followGPS = false
        }

        val closeZoom = cameraPosition.zoom >= ZOOM_BOUNDARY
        val zoomBoundaryCrossed = closeZoom != (zoomValue >= ZOOM_BOUNDARY)
        if (zoomBoundaryCrossed) {
            placemarks.forEachIndexed { index, placemark ->
                placemark.setIcon(
                    ImageProvider.fromBitmap(createBitmapFromVector(markerIconFor(index, closeZoom)))
                )
            }
        }

        zoomValue = cameraPosition.zoom
    }

    /** Иконка метки с учётом прогресса и текущего зума. */
    private fun markerIconFor(index: Int, closeZoom: Boolean): Int = when {
        userAchievements.getOrNull(index)?.isUnlocked == true ->
            if (closeZoom) R.drawable.ic_pin_visited else R.drawable.ic_pin_visited_zoom

        markers.getOrNull(index)?.inside == true ->
            if (closeZoom) R.drawable.ic_pin_inside else R.drawable.ic_pin_inside_zoom

        closeZoom -> R.drawable.ic_pin_new
        else -> markers[index].iconRes
    }

}