package com.agrispray.farmer

import android.app.Activity
import android.content.Intent
import android.location.Geocoder
import android.os.Bundle
import android.preference.PreferenceManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.util.Locale

class MapPickerActivity : AppCompatActivity() {

    private lateinit var map: MapView
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var selectedLat = 0.0
    private var selectedLng = 0.0
    private lateinit var tvInstruction: TextView
    private lateinit var btnConfirm: Button
    private lateinit var etSearch: EditText
    private lateinit var btnSearch: Button
    private lateinit var fabLayers: FloatingActionButton
    private lateinit var fabMyLocation: FloatingActionButton
    private var isSatellite = false
    private var currentMarker: Marker? = null

    // Google Satellite Source
    private val googleSatellite = object : OnlineTileSourceBase(
        "Google-Hybrid",
        0, 20, 256, ".png",
        arrayOf("https://mt0.google.com", "https://mt1.google.com", "https://mt2.google.com", "https://mt3.google.com")
    ) {
        override fun getTileURLString(pTileIndex: Long): String {
            return baseUrl + "/vt/lyrs=y&x=" + MapTileIndex.getX(pTileIndex) + "&y=" + MapTileIndex.getY(pTileIndex) + "&z=" + MapTileIndex.getZoom(pTileIndex)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // OSMDroid configuration
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        Configuration.getInstance().load(this, prefs)
        // Using a standard browser User-Agent to avoid being blocked by tile servers
        Configuration.getInstance().userAgentValue = "Mozilla/5.0 (Android; Mobile; rv:115.0) Gecko/115.0 Firefox/115.0"

        setContentView(R.layout.activity_map_picker)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        tvInstruction = findViewById(R.id.tv_instruction)
        btnConfirm = findViewById(R.id.btn_confirm_location)
        etSearch = findViewById(R.id.et_search_location)
        btnSearch = findViewById(R.id.btn_search)
        fabLayers = findViewById(R.id.fab_layers)
        fabMyLocation = findViewById(R.id.fab_my_location)
        map = findViewById(R.id.map)

        setupMap()
        setupSearch()

        fabLayers.setOnClickListener {
            isSatellite = !isSatellite
            if (isSatellite) {
                map.setTileSource(googleSatellite)
                Toast.makeText(this, getString(R.string.satellite_view), Toast.LENGTH_SHORT).show()
            } else {
                map.setTileSource(TileSourceFactory.MAPNIK)
                Toast.makeText(this, getString(R.string.street_view), Toast.LENGTH_SHORT).show()
            }
            map.invalidate() // Force redraw
        }

        fabMyLocation.setOnClickListener {
            centerOnCurrentLocation()
        }

        btnConfirm.setOnClickListener {
            if (selectedLat == 0.0 && selectedLng == 0.0) {
                Toast.makeText(this, "Please tap on the map to select location", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val result = Intent()
            result.putExtra("latitude", selectedLat)
            result.putExtra("longitude", selectedLng)
            setResult(Activity.RESULT_OK, result)
            finish()
        }

        findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            finish()
        }

        centerOnCurrentLocation()
    }

    private fun setupSearch() {
        btnSearch.setOnClickListener { performSearch() }
        
        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                performSearch()
                true
            } else false
        }
    }

    private fun performSearch() {
        val query = etSearch.text.toString().trim()
        if (query.isEmpty()) return

        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocationName(query, 1)
            
            if (addresses != null && addresses.isNotEmpty()) {
                val address = addresses[0]
                val p = GeoPoint(address.latitude, address.longitude)
                
                selectedLat = p.latitude
                selectedLng = p.longitude
                
                updateMarker(p)
                map.controller.animateTo(p, 16.0, 1000L)
                
                btnConfirm.isEnabled = true
                btnConfirm.alpha = 1.0f
                tvInstruction.text = "📍 Selected: %.4f, %.4f\nTap confirm to save".format(selectedLat, selectedLng)
                
                // Hide keyboard
                val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.hideSoftInputFromWindow(etSearch.windowToken, 0)
            } else {
                Toast.makeText(this, "Location not found. Try a more specific name.", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Search error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupMap() {
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        map.setUseDataConnection(true)
        map.isVerticalMapRepetitionEnabled = false
        map.isHorizontalMapRepetitionEnabled = false
        map.setScrollableAreaLimitLatitude(85.0, -85.0, 0)
        
        val mapController = map.controller
        mapController.setZoom(5.0)
        map.minZoomLevel = 3.0
        map.maxZoomLevel = 20.0

        val startPoint = GeoPoint(20.5937, 78.9629) // India
        mapController.setCenter(startPoint)

        val receiveEvents = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                if (p != null) {
                    selectedLat = p.latitude
                    selectedLng = p.longitude
                    updateMarker(p)
                    btnConfirm.isEnabled = true
                    btnConfirm.alpha = 1.0f
                    tvInstruction.text = "📍 Selected: %.4f, %.4f\nTap confirm to save".format(selectedLat, selectedLng)
                }
                return true
            }

            override fun longPressHelper(p: GeoPoint?): Boolean {
                return false
            }
        }

        val mapEventsOverlay = MapEventsOverlay(receiveEvents)
        map.overlays.add(0, mapEventsOverlay)
    }

    private fun updateMarker(p: GeoPoint) {
        if (currentMarker == null) {
            currentMarker = Marker(map)
            currentMarker?.title = "Selected Location"
            map.overlays.add(currentMarker)
        }
        currentMarker?.position = p
        map.invalidate()
    }

    private fun centerOnCurrentLocation() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val currentPoint = GeoPoint(location.latitude, location.longitude)
                map.controller.animateTo(currentPoint, 15.0, 1000L)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        super.onPause()
        map.onPause()
    }
}
