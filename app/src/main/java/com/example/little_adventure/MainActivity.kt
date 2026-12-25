package com.example.little_adventure

import android.Manifest
import android.app.Dialog
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PointF
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.example.little_adventure.data.AppPreferences
import com.example.little_adventure.data.ProgressStorage
import com.example.little_adventure.databinding.ActivityMainBinding
import com.example.little_adventure.model.AchievementProgress
import com.example.little_adventure.model.City
import com.example.little_adventure.model.Distance
import com.example.little_adventure.model.Place
import com.example.little_adventure.ui.PlaceUi
import com.example.little_adventure.ui.showAchievementCelebration
import com.example.little_adventure.ui.showAchievementsSheet
import com.example.little_adventure.ui.showPointSheet
import com.example.little_adventure.ui.showSettingsSheet
import com.example.little_adventure.util.GeoMath
import com.example.little_adventure.util.LocationChecker
import com.example.little_adventure.util.MarkerRenderer
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.snackbar.Snackbar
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
import com.yandex.mapkit.map.Cluster
import com.yandex.mapkit.map.ClusterListener
import com.yandex.mapkit.map.ClusterTapListener
import com.yandex.mapkit.map.ClusterizedPlacemarkCollection
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.CameraUpdateReason
import com.yandex.mapkit.map.GeoObjectSelectionMetadata
import com.yandex.mapkit.map.IconStyle
import com.yandex.mapkit.map.InputListener
import com.yandex.mapkit.map.Map
import com.yandex.mapkit.map.MapObject
import com.yandex.mapkit.map.MapObjectTapListener
import com.yandex.mapkit.map.PlacemarkMapObject
import com.yandex.mapkit.map.PolylineMapObject
import com.yandex.mapkit.map.TextStyle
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
import kotlin.random.Random
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import nl.dionsegijn.konfetti.KonfettiView
import nl.dionsegijn.konfetti.models.Shape
import nl.dionsegijn.konfetti.models.Size

/**
 * Главный экран: карта города, метки, геолокация, след и ачивки.
 *
 * Точки города живут в [City.places] — это одновременно и метки, и ачивки.
 * Прогресс выбранного города хранит [ProgressStorage].
 */
class MainActivity : AppCompatActivity(), CameraListener {

    companion object {
        private const val TAG = "LittleAdventure"
        private const val MAX_TRACE_POINTS = 50_000
        private const val MIN_TRACE_DISTANCE_METERS = 10.0
        private const val LABEL_ZOOM = 15.5f
        private const val CLUSTER_RADIUS = 70.0
        private const val CLUSTER_MIN_ZOOM = 16
        private const val TRACE_WIDTH = 5f
        private const val TRACE_OUTLINE_WIDTH = 1f
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
        private val UNLOCK_DATE_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

        /** MapKit инициализируется один раз на процесс: повторный setApiKey падает. */
        private var mapKitInitialized = false
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var appPreferences: AppPreferences
    private lateinit var city: City
    private lateinit var progressStorage: ProgressStorage
    private lateinit var locationChecker: LocationChecker
    private lateinit var locationManager: LocationManager
    private lateinit var userLocationLayer: UserLocationLayer
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var searchManager: SearchManager
    private lateinit var searchSession: Session
    private lateinit var placemarkCollection: ClusterizedPlacemarkCollection

    private var userAchievements: List<AchievementProgress> = emptyList()
    private var userDistance = Distance(0, 0)
    private var activeDialog: Dialog? = null
    private var nearbySnackbar: Snackbar? = null
    private val placemarks = mutableListOf<PlacemarkMapObject>()
    private var routePolyline: PolylineMapObject? = null
    private var routePoints = mutableListOf<Point>()
    private var traceModeEnabled = false
    private var followGPS = false
    private var showCoords = false
    private var zoomValue = 13f
    private var labelsVisible = false
    private var lastLocation: Point? = null
    private var lastAccuracy = 0.0
    private var lastSpeedKph = 0
    private var prevLocation: Point? = null
    private var lastCallTime = 0L
    private var locationUpdatesActive = false

    private val places: List<Place> get() = city.places
    private val map: Map get() = binding.mapview.mapWindow.map
    private val markerIconStyle = IconStyle().setAnchor(PointF(0.5f, 0.96f))
    private val markerTextStyle: TextStyle = TextStyle()
        .setSize(12f)
        .setColor(0xFF0F172A.toInt())
        .setOutlineColor(0xFFFFFFFF.toInt())
        .setPlacement(TextStyle.Placement.TOP)
        .setOffset(4f)
        .setOffsetFromIcon(true)
        .setTextOptional(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val apiKey = BuildConfig.YANDEX_MAPS_API_KEY
        if (apiKey.isBlank()) {
            Log.e(TAG, "YANDEX_MAPS_API_KEY не задан — добавьте его в local.properties")
            Toast.makeText(this, R.string.map_key_missing, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (!mapKitInitialized) {
            MapKitFactory.setApiKey(apiKey)
            MapKitFactory.initialize(this)
            mapKitInitialized = true
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.getInsetsController(window, binding.root).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        appPreferences = AppPreferences(this)
        city = appPreferences.currentCity()
        zoomValue = city.initialZoom
        progressStorage = ProgressStorage(this, city)
        locationChecker = LocationChecker(places)
        userAchievements = List(places.size) { AchievementProgress() }

        loadUserAchievements()
        loadUserTracePoints()
        loadUserDistance()

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        userLocationLayer = MapKitFactory.getInstance().createUserLocationLayer(binding.mapview.mapWindow)
        userLocationLayer.isVisible = true
        locationManager = MapKitFactory.getInstance().createLocationManager()

        applyInsets()
        setupUi()
        setupMap()
        updateStats()
        updateGpsButton()
        checkLocationPermission()
    }

    // ---------------------------------------------------------------- UI

    private fun applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.topBar.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                topMargin = bars.top
                leftMargin = bars.left
                rightMargin = bars.right
            }
            binding.bottomBar.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = bars.bottom
                leftMargin = bars.left
                rightMargin = bars.right
            }
            insets
        }
    }

    private fun setupUi() {
        binding.cityName.text = city.name
        binding.cityChip.setOnClickListener { openSettings() }
        binding.settingsButton.setOnClickListener { openSettings() }
        binding.gpsButton.setOnClickListener { performGpsAction() }
        binding.traceButton.setOnClickListener { switchTraceMode() }
        binding.coordsButton.setOnClickListener { toggleCoordinates() }
        binding.achievementsButton.setOnClickListener { openAchievements() }
    }

    private fun openAchievements() {
        nearbySnackbar?.dismiss()
        activeDialog?.dismiss()
        activeDialog = showAchievementsSheet(this, city, userAchievements) { place ->
            openPointSheet(place)
        }
    }

    private fun openSettings() {
        nearbySnackbar?.dismiss()
        activeDialog?.dismiss()
        activeDialog = showSettingsSheet(
            context = this,
            city = city,
            onCitySelected = { newCityId ->
                appPreferences.cityId = newCityId
                val newCity = appPreferences.currentCity()
                Toast.makeText(
                    this,
                    getString(R.string.city_selected_toast, newCity.name),
                    Toast.LENGTH_SHORT
                ).show()
                activeDialog?.dismiss()
                recreate()
            },
            onResetAchievements = {
                resetAllAchievements()
                Toast.makeText(this, R.string.reset_done_achievements, Toast.LENGTH_SHORT).show()
            },
            onResetJourney = {
                resetAllTracePoints()
                resetAllDistance()
                Toast.makeText(this, R.string.reset_done_journey, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun openPointSheet(place: Place) {
        nearbySnackbar?.dismiss()
        activeDialog?.dismiss()
        val distance = lastLocation?.let {
            GeoMath.distanceMeters(it.latitude, it.longitude, place.position.latitude, place.position.longitude)
        }
        activeDialog = showPointSheet(
            context = this,
            place = place,
            progress = userAchievements.getOrNull(place.id),
            distanceMeters = distance
        ) { unlockPlace(place) }
    }

    // -------------------------------------------------------------- карта

    private fun setupMap() {
        placemarkCollection = map.mapObjects.addClusterizedPlacemarkCollection(clusterListener)
        places.forEach { place ->
            val placemark = placemarkCollection.addPlacemark(
                place.position,
                markerIcon(place),
                markerIconStyle
            ).apply {
                setText("", markerTextStyle)
                setUserData(place)
                addTapListener(mapObjectTapListener)
            }
            placemarks.add(placemark)
        }
        placemarkCollection.clusterPlacemarks(CLUSTER_RADIUS, CLUSTER_MIN_ZOOM)
        map.addCameraListener(this)
        map.addTapListener(tapListener)
        searchManager = SearchFactory.getInstance().createSearchManager(SearchManagerType.ONLINE)
        map.addInputListener(inputListener)
        map.isFastTapEnabled = true
        moveToStartLocation()
    }

    private val clusterListener = ClusterListener { cluster ->
        cluster.appearance.apply {
            setIcon(
                ImageProvider.fromBitmap(MarkerRenderer.cluster(this@MainActivity, cluster.size)),
                IconStyle().setAnchor(PointF(0.5f, 0.5f))
            )
            setText("")
        }
        cluster.addClusterTapListener(object : ClusterTapListener {
            override fun onClusterTap(cluster: Cluster): Boolean {
                val target = cluster.appearance.geometry as? Point ?: return false
                val camera = map.cameraPosition
                map.move(
                    CameraPosition(
                        target,
                        minOf(camera.zoom + 2.0f, 18.0f),
                        camera.azimuth,
                        camera.tilt
                    ),
                    Animation(Animation.Type.SMOOTH, 0.4f),
                    null
                )
                return true
            }
        })
    }

    private fun markerIcon(place: Place): ImageProvider {
        val unlocked = userAchievements.getOrNull(place.id)?.isUnlocked == true
        val bitmap = MarkerRenderer.render(
            context = this,
            category = place.category,
            visited = unlocked,
            near = place.inside,
            sizeDp = 40
        )
        return ImageProvider.fromBitmap(bitmap)
    }

    private fun refreshPlacemark(index: Int) {
        val place = places.getOrNull(index) ?: return
        placemarks.getOrNull(index)?.setIcon(markerIcon(place), markerIconStyle)
    }

    private fun updateMarkerLabels(show: Boolean) {
        if (labelsVisible == show) return
        labelsVisible = show
        placemarks.forEachIndexed { index, placemark ->
            placemark.setText(if (show) places.getOrNull(index)?.markerLabel ?: "" else "", markerTextStyle)
        }
    }

    private fun moveCameraToLocation(pos: Point) {
        map.move(
            CameraPosition(pos, 16.5f, 0.0f, 0.0f),
            Animation(Animation.Type.SMOOTH, 1.0f),
            null
        )
    }

    private fun moveToStartLocation() {
        map.move(
            CameraPosition(city.center, zoomValue, 0.0f, 0.0f),
            Animation(Animation.Type.SMOOTH, 1.5f),
            null
        )
    }

    override fun onCameraPositionChanged(
        map: Map,
        cameraPosition: CameraPosition,
        cameraUpdateReason: CameraUpdateReason,
        finished: Boolean
    ) {
        if (!finished) return
        if (cameraUpdateReason == CameraUpdateReason.GESTURES) {
            followGPS = false
            updateGpsButton()
        }
        updateMarkerLabels(cameraPosition.zoom >= LABEL_ZOOM)
        zoomValue = cameraPosition.zoom
    }

    private val mapObjectTapListener = object : MapObjectTapListener {
        override fun onMapObjectTap(mapObject: MapObject, point: Point): Boolean {
            val place = mapObject.userData as? Place ?: return false
            openPointSheet(place)
            return true
        }
    }

    // ----------------------------------------------------------- ачивки

    private fun unlockPlace(place: Place) {
        val state = userAchievements.getOrNull(place.id) ?: return
        if (state.isUnlocked) return

        unlockAchievement(place.id)
        saveUserAchievements()
        refreshPlacemark(place.id)
        updateStats()
        vibratePhone(300)
        showConfetti()

        activeDialog?.dismiss()
        activeDialog = showAchievementCelebration(this, place, state.unlockDate)
    }

    private fun unlockAchievement(idx: Int) {
        val progress = userAchievements.getOrNull(idx) ?: return
        progress.isUnlocked = true
        progress.unlockDate = LocalDateTime.now().format(UNLOCK_DATE_FORMAT)
    }

    private fun saveUserAchievements() {
        progressStorage.saveAchievements(userAchievements)
    }

    private fun loadUserAchievements() {
        userAchievements = progressStorage.loadAchievements()
        Log.d(TAG, "Загружено ачивок: ${userAchievements.count { it.isUnlocked }} из ${userAchievements.size}")
    }

    private fun resetAllAchievements() {
        userAchievements = List(places.size) { AchievementProgress() }
        places.indices.forEach { refreshPlacemark(it) }
        saveUserAchievements()
        updateStats()
    }

    private fun updateStats() {
        binding.statsTime.text = formatTime(userDistance.distanceTimeSec)
        binding.statsDistance.text =
            PlaceUi.formatDistance(this, userDistance.distanceMeters.toDouble())
        val unlocked = userAchievements.count { it.isUnlocked }
        binding.achievementsButton.text =
            getString(R.string.achievements_button_with_count, unlocked, places.size)
    }

    // -------------------------------------------------------- геолокация

    private fun updateGpsButton() {
        binding.gpsButton.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this, if (followGPS) R.color.brand_amber else R.color.brand_teal)
        )
    }

    private fun performGpsAction() {
        followGPS = !followGPS
        updateGpsButton()
        checkUserLocation()
        Toast.makeText(
            this,
            if (followGPS) R.string.follow_on else R.string.follow_off,
            Toast.LENGTH_SHORT
        ).show()
    }

    private val locationListener = object : LocationListener {
        override fun onLocationUpdated(location: Location) {
            updateUserLocationOnMap(location)
        }

        override fun onLocationStatusUpdated(status: LocationStatus) {
            if (status == LocationStatus.NOT_AVAILABLE) {
                Toast.makeText(this@MainActivity, R.string.location_unavailable, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    private fun startLocationUpdates() {
        if (!hasLocationPermission() || locationUpdatesActive) return

        // Точность 5 м, обновление не чаще раза в 5 секунд. Подписка живёт
        // только пока приложение на переднем плане: в onStop она снимается,
        // чтобы не тратить батарею в фоне.
        locationManager.subscribeForLocationUpdates(
            5.0,
            5_000L,
            0.0,
            false,
            FilteringMode.OFF,
            locationListener
        )
        locationManager.requestSingleUpdate(locationListener)
        locationUpdatesActive = true
    }

    private fun stopLocationUpdates() {
        if (!locationUpdatesActive) return
        locationManager.unsubscribe(locationListener)
        locationUpdatesActive = false
    }

    private fun checkLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> startLocationUpdates()

            ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) -> {
                Toast.makeText(this, R.string.location_permission_needed, Toast.LENGTH_LONG).show()
                requestLocationPermission()
            }

            else -> requestLocationPermission()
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
                Toast.makeText(this, R.string.location_permission_denied, Toast.LENGTH_LONG).show()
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

        userLocationLayer.isVisible = true
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null && followGPS) {
                val userLocation = Point(location.latitude, location.longitude)
                moveCameraToLocation(userLocation)
            }
        }
    }

    private fun updateUserLocationOnMap(location: Location) {
        lastLocation = location.position
        lastAccuracy = location.accuracy ?: 0.0
        lastSpeedKph = ((location.speed ?: 0.0) * 3.6).roundToInt()

        if (followGPS) {
            moveCameraToLocation(location.position)
        }

        logTraceToArray(location)
        updateStats()
        renderCoords()
        updateNearby(location)
    }

    private fun updateNearby(location: Location) {
        val previous = places.map { it.inside }
        places.forEach { it.inside = false }
        locationChecker.getPointsInRadius(location).forEach { it.inside = true }

        var newlyNearby: Place? = null
        places.forEachIndexed { index, place ->
            if (previous[index] != place.inside) {
                refreshPlacemark(index)
                if (place.inside && !previous[index] && newlyNearby == null &&
                    userAchievements.getOrNull(index)?.isUnlocked != true
                ) {
                    newlyNearby = place
                }
            }
        }
        newlyNearby?.let { showNearbySnackbar(it) }
    }

    private fun showNearbySnackbar(place: Place) {
        nearbySnackbar?.dismiss()
        nearbySnackbar = Snackbar
            .make(binding.root, getString(R.string.nearby_snackbar, place.title), Snackbar.LENGTH_LONG)
            .setAnchorView(binding.achievementsButton)
            .setAction(R.string.nearby_action) { openPointSheet(place) }
        nearbySnackbar?.show()
        vibratePhone(100)
    }

    // ---------------------------------------------------- след и координаты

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

    private fun loadUserTracePoints() {
        routePoints = progressStorage.loadTracePoints()
        trimTracePoints()
        Log.d(TAG, "Загружено точек следа: ${routePoints.size}")
        addTraceLineToRoute()
    }

    private fun trimTracePoints() {
        while (routePoints.size > MAX_TRACE_POINTS) {
            routePoints.removeAt(0)
        }
    }

    private fun addTraceLineToRoute() {
        if (routePoints.size < 2) return
        trimTracePoints()
        val points = routePoints.toList()
        val polyline = routePolyline ?: map.mapObjects
            .addPolyline(Polyline(points))
            .also { line ->
                line.strokeWidth = TRACE_WIDTH
                line.outlineWidth = TRACE_OUTLINE_WIDTH
                line.outlineColor = Color.WHITE
                line.setStrokeColor(ContextCompat.getColor(this, R.color.brand_teal))
                routePolyline = line
            }
        polyline.geometry = Polyline(points)
        polyline.isVisible = traceModeEnabled
    }

    private fun switchTraceMode() {
        traceModeEnabled = !traceModeEnabled
        if (traceModeEnabled) {
            addTraceLineToRoute()
        }
        routePolyline?.isVisible = traceModeEnabled
        binding.traceButton.isSelected = traceModeEnabled
        Toast.makeText(
            this,
            if (traceModeEnabled) R.string.trace_on else R.string.trace_off,
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun resetAllTracePoints() {
        routePolyline?.let { map.mapObjects.remove(it) }
        routePolyline = null
        routePoints = mutableListOf()
        progressStorage.saveTracePoints(routePoints)
        renderCoords()
    }

    private fun toggleCoordinates() {
        showCoords = !showCoords
        binding.coordsView.visibility = if (showCoords) View.VISIBLE else View.GONE
        binding.coordsButton.isSelected = showCoords
        if (showCoords) renderCoords()
    }

    private fun renderCoords() {
        if (!showCoords) return
        val point = lastLocation
        if (point == null) {
            binding.coordsView.text = getString(R.string.waiting_for_location)
            return
        }
        binding.coordsView.text = buildString {
            append("Время: ${formatTime(userDistance.distanceTimeSec)}")
            append(" · ")
            append(PlaceUi.formatDistance(this@MainActivity, userDistance.distanceMeters.toDouble()))
            append("\nТочек следа: ${routePoints.size}")
            append(" · точность ${"%.0f".format(Locale.US, lastAccuracy)} м")
            append("\nКоординаты: ${"%.5f, %.5f".format(Locale.US, point.latitude, point.longitude)}")
            append("\nСкорость: $lastSpeedKph км/ч")
        }
    }

    private fun formatTime(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, secs)
        }
    }

    private fun resetAllDistance() {
        userDistance = Distance(0, 0)
        progressStorage.saveDistance(userDistance)
        updateStats()
        renderCoords()
    }

    // ------------------------------------------------------- прогресс/старт

    private fun loadUserDistance() {
        userDistance = progressStorage.loadDistance()
        Log.d(TAG, "Пройдено ${userDistance.distanceMeters} м за ${formatTime(userDistance.distanceTimeSec)}")
    }

    private fun saveJourney() {
        progressStorage.saveDistance(userDistance)
        progressStorage.saveTracePoints(routePoints)
    }

    // ------------------------------------------------------------ эффекты

    private fun vibratePhone(durationMs: Long = 400) {
        val vibrator = getSystemService(Vibrator::class.java) ?: return
        val amplitude = Random.nextInt(1, 255)
        vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    }

    private fun showConfetti() {
        val root = findViewById<ViewGroup>(android.R.id.content) ?: return
        val konfettiView = KonfettiView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        root.addView(konfettiView)

        val metrics = resources.displayMetrics
        konfettiView.build()
            .addColors(
                ContextCompat.getColor(this, R.color.brand_teal),
                ContextCompat.getColor(this, R.color.brand_amber),
                ContextCompat.getColor(this, R.color.brand_coral),
                ContextCompat.getColor(this, R.color.brand_sky),
                ContextCompat.getColor(this, R.color.brand_violet)
            )
            .setDirection(0.0, 359.0)
            .setSpeed(1f, 4f)
            .setFadeOutEnabled(true)
            .setTimeToLive(2200L)
            .addShapes(Shape.Circle, Shape.Square)
            .addSizes(Size(6), Size(10), Size(14))
            .setPosition(metrics.widthPixels / 2f, metrics.heightPixels * 0.32f)
            .burst(160)

        konfettiView.postDelayed({ root.removeView(konfettiView) }, 2600L)
    }

    // --------------------------------------------------------- поиск по тапу

    private val searchListener = object : Session.SearchListener {
        override fun onSearchResponse(response: Response) {
            try {
                val firstResult = response.collection.children.firstOrNull()?.obj
                if (firstResult != null) {
                    val toponymMetadata =
                        firstResult.metadataContainer?.getItem(ToponymObjectMetadata::class.java)
                    val message = buildString {
                        append("🔍 ${firstResult.name ?: "Без названия"}")
                        firstResult.geometry.firstOrNull()?.point?.let { point ->
                            append(" · ${"%.5f, %.5f".format(Locale.US, point.latitude, point.longitude)}")
                        }
                        if (toponymMetadata != null) {
                            toponymMetadata.address?.components?.forEach { component ->
                                when {
                                    component.kinds.contains(Address.Component.Kind.DISTRICT) ->
                                        append("\n- Район: ${component.name}")
                                    component.kinds.contains(Address.Component.Kind.STREET) ->
                                        append("\n- Улица: ${component.name}")
                                    component.kinds.contains(Address.Component.Kind.HOUSE) ->
                                        append("\n- Дом: ${component.name}")
                                }
                            }
                        }
                    }
                    Log.d("SearchInfo", message)
                    Snackbar.make(binding.root, message.replace("\n", " · "), Snackbar.LENGTH_LONG)
                        .setAnchorView(binding.achievementsButton)
                        .show()
                } else {
                    Toast.makeText(applicationContext, R.string.search_nothing, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("SearchError", "Ошибка обработки результатов", e)
                Toast.makeText(applicationContext, R.string.search_error, Toast.LENGTH_SHORT).show()
            }
        }

        override fun onSearchError(error: Error) {
            Log.e(TAG, "Ошибка поиска по тапу: isValid=${error.isValid}")
            Toast.makeText(applicationContext, R.string.search_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private val inputListener = object : InputListener {
        override fun onMapTap(map: Map, point: Point) {
            searchSession = searchManager.submit(point, 20, SearchOptions(), searchListener)
        }

        override fun onMapLongTap(map: Map, point: Point) {}
    }

    private object SelectionManager {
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
        SelectionManager.handleTap(event.geoObject, map)
        true
    }

    // --------------------------------------------------------------- жизнь

    override fun onStart() {
        super.onStart()
        if (!::binding.isInitialized) return
        MapKitFactory.getInstance().onStart()
        binding.mapview.onStart()
        if (hasLocationPermission()) startLocationUpdates()
    }

    override fun onStop() {
        if (!::binding.isInitialized) {
            super.onStop()
            return
        }
        // Свёрнутое приложение не ведёт прогулку: снимаем подписку на геолокацию,
        // чтобы не жечь батарею. Время и расстояние в фоне не считаются.
        stopLocationUpdates()
        prevLocation = null
        lastCallTime = 0L
        saveJourney()
        binding.mapview.onStop()
        MapKitFactory.getInstance().onStop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::progressStorage.isInitialized && ::binding.isInitialized) {
            saveJourney()
            map.removeInputListener(inputListener)
            map.removeCameraListener(this)
            if (::searchSession.isInitialized) searchSession.cancel()
            activeDialog?.dismiss()
            nearbySnackbar?.dismiss()
            stopLocationUpdates()
        }
        super.onDestroy()
    }
}
