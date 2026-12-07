
package com.example.jogjavista

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.jogjavista.data.TourismPlace
import com.example.jogjavista.databinding.ActivityMapBinding
import com.example.jogjavista.network.OfflineTourismRepository
import com.example.jogjavista.network.TourismRepository
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.json.JSONObject
import java.util.concurrent.Executors

class MapActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMapBinding

    private var places: List<TourismPlace> = emptyList()

    private var focusId: String? = null

    private var mapReady = false
    private var placesLoaded = false

    // Informasi rute
    private var showRoute = false
    private var routeLat = Double.NaN
    private var routeLon = Double.NaN
    private var routeName = "Destinasi Wisata"

    private var routeRequestStarted = false

    private var navigationActive = false
    private var pendingNavigationStart = false

    private val navigationLocationRequest =
        LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            3000L
        )
            .setMinUpdateIntervalMillis(1500L)
            .build()

    private val navigationLocationCallback =
        object : LocationCallback() {

            override fun onLocationResult(
                locationResult: LocationResult
            ) {
                val location = locationResult.lastLocation ?: return

                if (!navigationActive) return

                val latitude = location.latitude
                val longitude = location.longitude

                binding.webViewMap.evaluateJavascript(
                    "updateNavigationLocation($latitude, $longitude);",
                    null
                )
            }
        }

    // Background thread
    private val ioExecutor = Executors.newSingleThreadExecutor()

    // Google Location Services
    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    // Bridge untuk komunikasi JavaScript dan Android
    inner class MapBridge {

        @JavascriptInterface
        fun showMessage(message: String) {
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    Toast.makeText(
                        this@MapActivity,
                        message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        @JavascriptInterface
        fun showRouteInfo(
            distance: Double,
            duration: Int,
            destinationName: String
        ) {
            showRouteInformation(
                distance,
                duration,
                destinationName
            )
        }
    }

    // Permintaan izin lokasi
    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val fineGranted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

            val coarseGranted =
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (fineGranted || coarseGranted) {

                if (pendingNavigationStart) {
                    pendingNavigationStart = false
                    startNavigationTracking()
                } else if (showRoute) {
                    getDeviceLocation()
                }

            } else {
                pendingNavigationStart = false

                Toast.makeText(
                    this,
                    "Izin lokasi belum diberikan.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Menyembunyikan kotak informasi rute saat awal
        binding.cardRouteInfo.visibility = View.GONE

        // Mengambil data dari DetailActivity
        focusId = intent.getStringExtra("focus_id")

        showRoute = intent.getBooleanExtra(
            "show_route",
            false
        )

        // Tombol Mulai Rute hanya muncul pada mode rute
        binding.btnStartNavigation.visibility =
            if (showRoute) View.VISIBLE else View.GONE

        if (showRoute) {

            routeLat = intent.getDoubleExtra(
                "route_lat",
                Double.NaN
            )

            routeLon = intent.getDoubleExtra(
                "route_lon",
                Double.NaN
            )

            routeName = intent.getStringExtra(
                "route_name"
            ) ?: "Destinasi Wisata"
        }

        setupWebView()

        loadTourismData()

        binding.btnStartNavigation.setOnClickListener {

            if (navigationActive) {

                stopNavigationTracking()

            } else {

                requestNavigationStart()
            }
        }
    }

    // Memeriksa izin sebelum memulai navigasi
    private fun requestNavigationStart() {

        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {

            startNavigationTracking()

        } else {

            pendingNavigationStart = true

            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Memulai pembaruan lokasi GPS secara berkala
    @SuppressLint("MissingPermission")
    private fun startNavigationTracking() {

        if (navigationActive) return

        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) return

        navigationActive = true

        binding.btnStartNavigation.text = "■ Selesai Navigasi"

        binding.webViewMap.evaluateJavascript(
            "setNavigationActive(true);",
            null
        )

        fusedLocationClient.requestLocationUpdates(
            navigationLocationRequest,
            navigationLocationCallback,
            Looper.getMainLooper()
        )

        Toast.makeText(
            this,
            "Navigasi dimulai. Ikuti garis rute pada peta.",
            Toast.LENGTH_LONG
        ).show()
    }

    // Menghentikan pembaruan lokasi GPS
    private fun stopNavigationTracking() {

        navigationActive = false

        fusedLocationClient.removeLocationUpdates(
            navigationLocationCallback
        )

        binding.btnStartNavigation.text = "▶ Mulai Rute"

        binding.webViewMap.evaluateJavascript(
            "setNavigationActive(false);",
            null
        )

        Toast.makeText(
            this,
            "Navigasi dihentikan.",
            Toast.LENGTH_SHORT
        ).show()
    }

    // Menampilkan informasi rute pada kotak permanen
    private fun showRouteInformation(
        distance: Double,
        duration: Int,
        destinationName: String
    ) {
        runOnUiThread {

            if (isFinishing || isDestroyed) return@runOnUiThread

            if (!distance.isFinite() || distance < 0 || duration < 0) {
                return@runOnUiThread
            }

            binding.tvRouteDistance.text =
                String.format("%.2f km", distance)

            binding.tvRouteDuration.text =
                "$duration menit"

            binding.tvRouteDestination.text =
                "Tujuan: $destinationName"

            binding.cardRouteInfo.visibility =
                View.VISIBLE
        }
    }

    // Menyiapkan WebView
    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    private fun setupWebView() {

        binding.webViewMap.apply {

            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true

            // Mengaktifkan dukungan zoom
            settings.setSupportZoom(true)
            settings.builtInZoomControls = false
            settings.displayZoomControls = false

            // Menghubungkan JavaScript dengan Android
            addJavascriptInterface(
                MapBridge(),
                "Android"
            )

            // Mempertahankan gestur Leaflet
            setOnTouchListener { view, event ->

                if (event.pointerCount > 1) {
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                }

                if (
                    event.action == android.view.MotionEvent.ACTION_UP ||
                    event.action == android.view.MotionEvent.ACTION_CANCEL
                ) {
                    view.parent?.requestDisallowInterceptTouchEvent(false)
                }

                false
            }

            webViewClient = object : WebViewClient() {

                override fun onPageFinished(
                    view: WebView?,
                    url: String?
                ) {
                    super.onPageFinished(view, url)

                    mapReady = true

                    renderPlacesIfReady()
                }
            }

            // Membuka peta lokal
            loadUrl("file:///android_asset/map.html")
        }
    }

    // Memuat data destinasi
    private fun loadTourismData() {

        val apiPlaces = TourismRepository.cachedPlaces

        val intentJson = intent.getStringExtra("places_json")

        ioExecutor.execute {

            val offlineResult = runCatching {
                OfflineTourismRepository.getAllPlaces(
                    applicationContext
                )
            }

            val offlinePlaces =
                offlineResult.getOrDefault(emptyList())

            val intentPlaces = runCatching {

                if (intentJson.isNullOrBlank()) {

                    emptyList()

                } else {
                    val type = object :
                        TypeToken<List<TourismPlace>>() {}.type

                    Gson().fromJson<List<TourismPlace>>(
                        intentJson,
                        type
                    ) ?: emptyList()
                }

            }.getOrDefault(emptyList())

            // Menggabungkan sumber data destinasi
            val combinedPlaces = (
                    offlinePlaces +
                            apiPlaces +
                            intentPlaces
                    ).distinctBy {
                    it.id
                }

            runOnUiThread {

                if (isFinishing || isDestroyed) {
                    return@runOnUiThread
                }

                places = combinedPlaces
                placesLoaded = true

                if (places.isEmpty()) {

                    val message =
                        if (offlineResult.isFailure) {
                            "File tourism_places.json belum tersedia."
                        } else {
                            "Data destinasi wisata belum tersedia."
                        }

                    Toast.makeText(
                        this,
                        message,
                        Toast.LENGTH_LONG
                    ).show()
                }

                renderPlacesIfReady()
            }
        }
    }

    // Menampilkan marker setelah peta dan data siap
    private fun renderPlacesIfReady() {

        if (!mapReady || !placesLoaded) return

        val json = Gson().toJson(places)

        binding.webViewMap.evaluateJavascript(
            "renderPlaces(JSON.parse(${JSONObject.quote(json)}));",
            null
        )

        // Memusatkan peta pada destinasi pilihan
        focusId?.let { id ->

            binding.webViewMap.evaluateJavascript(
                "focusPlace(${JSONObject.quote(id)});",
                null
            )
        }

        // Otomatis meminta lokasi ketika mode rute aktif
        if (
            showRoute &&
            !routeRequestStarted &&
            routeLat.isFinite() &&
            routeLon.isFinite()
        ) {

            routeRequestStarted = true

            requestLocation()
        }
    }

    // Meminta izin lokasi
    private fun requestLocation() {

        if (!mapReady) {

            Toast.makeText(
                this,
                "Peta sedang dimuat.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {

            getDeviceLocation()

        } else {

            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Mengambil lokasi GPS pengguna
    @SuppressLint("MissingPermission")
    private fun getDeviceLocation() {

        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) return

        val priority = if (fineGranted) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        fusedLocationClient.getCurrentLocation(
            priority,
            CancellationTokenSource().token
        ).addOnSuccessListener { location ->

            if (isFinishing || isDestroyed) {
                return@addOnSuccessListener
            }

            if (location != null) {

                val latitude = location.latitude
                val longitude = location.longitude

                // Menampilkan marker lokasi pengguna
                binding.webViewMap.evaluateJavascript(
                    "showUserLocation($latitude, $longitude);",
                    null
                )

                // Menggambar rute apabila mode rute aktif
                if (showRoute) {

                    val safeName = JSONObject.quote(routeName)

                    binding.webViewMap.evaluateJavascript(
                        "drawRoute(" +
                                "$latitude, " +
                                "$longitude, " +
                                "$routeLat, " +
                                "$routeLon, " +
                                "$safeName" +
                                ");",
                        null
                    )

                } else {

                    Toast.makeText(
                        this,
                        "Lokasi berhasil ditemukan.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } else {

                Toast.makeText(
                    this,
                    "Lokasi belum tersedia. Periksa GPS perangkat.",
                    Toast.LENGTH_LONG
                ).show()
            }

        }.addOnFailureListener {

            if (isFinishing || isDestroyed) {
                return@addOnFailureListener
            }

            Toast.makeText(
                this,
                "Gagal memperoleh lokasi perangkat.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Membersihkan WebView dan background task
    override fun onDestroy() {

        navigationActive = false

        fusedLocationClient.removeLocationUpdates(
            navigationLocationCallback
        )

        ioExecutor.shutdownNow()

        if (::binding.isInitialized) {

            binding.webViewMap.apply {
                stopLoading()
                loadUrl("about:blank")
                removeJavascriptInterface("Android")
                removeAllViews()
                destroy()
            }
        }

        super.onDestroy()
    }
}