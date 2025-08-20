package com.example.little_adventure
import android.Manifest
import android.os.Bundle
import android.widget.Toast
import com.yandex.mapkit.Animation
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraPosition
import androidx.appcompat.app.AppCompatActivity
import com.yandex.mapkit.MapKitFactory
import com.yandex.runtime.image.ImageProvider
import androidx.appcompat.widget.Toolbar
import androidx.appcompat.widget.ActionMenuView
import android.view.Menu
import android.view.MenuItem
import com.yandex.mapkit.map.IconStyle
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
import com.yandex.mapkit.search.BusinessObjectMetadata
import android.util.Log
import android.content.Context
import android.content.pm.PackageManager
import android.view.Gravity
import android.os.Handler
import android.os.Looper
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatButton
import com.yandex.mapkit.layers.GeoObjectTapEvent
import com.yandex.mapkit.layers.GeoObjectTapListener
import androidx.core.app.ActivityCompat
import com.yandex.mapkit.location.Location
import com.yandex.mapkit.location.LocationManager


// geo location start
import com.yandex.mapkit.user_location.UserLocationLayer
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices


// geo location end

const val ZOOM_BOUNDARY = 16.4f


class MainActivity : AppCompatActivity(), CameraListener {
    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            // Запрашиваем разрешение
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        } else {
            // Разрешение уже есть, запускаем обновление местоположения
            checkUserLocation()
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
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    checkUserLocation()
                }
            }
        }
    }
    // Данные для меток (координата + иконка + текст)
    data class MarkerData(
        val position: Point,
        @DrawableRes val iconRes: Int,
        val text: String
    )
    private lateinit var userLocationLayer: UserLocationLayer
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var followGPS: Boolean = true

    // Идентификатор запроса разрешений
    private val LOCATION_PERMISSION_REQUEST_CODE = 100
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
        MarkerData(Point(55.00658380246109,82.93645149038588), R.drawable.ic_pin_black_svg, "Михайловская Набережная"),
        MarkerData(Point(55.013565406231386,82.935775039429), R.drawable.ic_pin_black_svg, "Чего-то еще"),
    )

    private val mapObjectTapListener = object : MapObjectTapListener {
        override fun onMapObjectTap(mapObject: MapObject, point: Point): Boolean{
            Toast.makeText(applicationContext, "Набережная", Toast.LENGTH_SHORT).show()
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapKitFactory.setApiKey("") // todo вынести его отсюда!
        MapKitFactory.initialize(this) // Инициализация библиотеки
        binding = ActivityMainBinding.inflate(layoutInflater) // Раздуваем макет только после того, как установили API-ключ
        setContentView(binding.root) // Размещаем пользовательский интерфейс в экране активности

        // Инициализация Fused Location Provider
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        // Получаем слой местоположения пользователя
        val mapKit = MapKitFactory.getInstance()
        userLocationLayer = mapKit.createUserLocationLayer(binding.mapview.mapWindow)
        // Проверяем и запрашиваем разрешения
        checkLocationPermission()

        moveToStartLocation() // Перемещаем камеру в определенную область на карте
        setMarkerInStartLocation() // Устанавливаем маркер на карте
        binding.mapview.map.addCameraListener(this) // Добавляем карте слушатель камеры для слежки за изменением величины зума
        binding.mapview.map.addTapListener(tapListener) // Добавляем карте слушатель тапов по объектам
        searchManager = SearchFactory.getInstance().createSearchManager(SearchManagerType.ONLINE)
        binding.mapview.map.addInputListener(inputListener) // Добавляем слушатель тапов по карте с извлечением информации

//        mapView.map.isRotateGesturesEnabled = false // Блокировка поворота
        binding.mapview.map.isFastTapEnabled = true        // Быстрое нажатие

        // три точки сверху
        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        // gps кнопка слева
        binding.gpsButton.setOnClickListener {
            // Действия при нажатии
            performGpsAction()
        }
        // под gps кнопка trace
        binding.traceButton.setOnClickListener {
            switchTraceMode()
        }
    }
    override fun onStart() {
        super.onStart()
        MapKitFactory.getInstance().onStart()
        binding.mapview.onStart()
    }

    override fun onStop() {
        binding.mapview.onStop()
        MapKitFactory.getInstance().onStop()
        super.onStop()
    }

    private var traceModeEnabled = false
    private fun switchTraceMode() {
        traceModeEnabled = !traceModeEnabled
        val status = if (traceModeEnabled) "Включил" else "Выключил"
        val message = "$status режим следа 🔍"

        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
    private fun performGpsAction() {
        checkUserLocation()
        Toast.makeText(this, "Ищу-ищу.. вроде нашел", Toast.LENGTH_SHORT).show()
        followGPS = true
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

    override fun onDestroy() {
        // 6. Не забываем удалить слушатель
        binding.mapview.map.removeInputListener(inputListener)
        super.onDestroy()
    }

    private fun setMarkerInStartLocation() {
        mapObjectCollection = binding.mapview.map.mapObjects // Инициализируем коллекцию различных объектов на карте
        val marker_svg = createBitmapFromVector(R.drawable.ic_pin_black_svg)

        // Добавляем метки в цикле
        markers.forEachIndexed  { _, marker ->
            val placemark = mapObjectCollection.addPlacemark().apply {
                // Настройки внешнего вида метки
                setIcon(ImageProvider.fromBitmap(marker_svg))
                setText(marker.text)
                setOpacity(0.5f)
                geometry = marker.position
            }
            placemarks.add(placemark)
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
            followGPS = false
            when {
                cameraPosition.zoom >= ZOOM_BOUNDARY && zoomValue <= ZOOM_BOUNDARY -> {
                    placemarks.forEachIndexed { index, marker ->
                        placemarks[index].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_blue_svg)))
                    }
                }
                cameraPosition.zoom <= ZOOM_BOUNDARY && zoomValue >= ZOOM_BOUNDARY -> {
                    placemarks.forEachIndexed { index, marker ->
                        placemarks[index].setIcon(ImageProvider.fromBitmap(createBitmapFromVector(R.drawable.ic_pin_red_svg)))
                    }
                }
            }
            zoomValue = cameraPosition.zoom // После изменения позиции камеры сохраняем величину зума
        }
    }



    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                // Обработка нажатия на Settings
                true
            }
            R.id.action_about -> {
                // Обработка нажатия на Search
                true
            }
            R.id.action_exit -> {
                // Обработка нажатия на Search
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }



}