package com.agrispray.farmer

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class MapPickerActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var googleMap: GoogleMap
    private var selectedLat = 0.0
    private var selectedLng = 0.0
    private lateinit var tvInstruction: TextView
    private lateinit var btnConfirm: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map_picker)

        tvInstruction = findViewById(R.id.tv_instruction)
        btnConfirm    = findViewById(R.id.btn_confirm_location)

        btnConfirm.isEnabled = false

        // Load map
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        btnConfirm.setOnClickListener {
            if (selectedLat == 0.0 && selectedLng == 0.0) {
                Toast.makeText(this,
                    "Please tap on the map to select location",
                    Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // Send location back to ProfileFragment
            val result = Intent()
            result.putExtra("latitude",  selectedLat)
            result.putExtra("longitude", selectedLng)
            setResult(Activity.RESULT_OK, result)
            finish()
        }

        findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            finish()
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // Default center — India
        val india = LatLng(20.5937, 78.9629)
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(india, 5f))

        // Tap on map to place pin
        googleMap.setOnMapClickListener { latLng ->
            // Clear old markers
            googleMap.clear()

            // Add new marker
            googleMap.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title("Your Farm Location")
            )

            // Zoom in
            googleMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(latLng, 15f)
            )

            selectedLat = latLng.latitude
            selectedLng = latLng.longitude

            tvInstruction.text =
                "📍 Selected: %.4f, %.4f\nTap confirm to save"
                    .format(selectedLat, selectedLng)

            btnConfirm.isEnabled = true
        }
    }
}