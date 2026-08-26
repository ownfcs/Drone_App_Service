package com.agrispray.farmer

import android.content.Intent
import android.location.Location
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import android.widget.ArrayAdapter
import android.view.View
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class BookingActivity : BaseActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var dspId = ""
    private var dspName = ""
    private var ratePerAcre = 0.0
    private var farmId = ""
    private var farmName = ""
    private var prefilledAcres = ""
    private var prefilledCrop = ""
    private var farmerName = ""

    // Location variables
    private var selectedAddress: String = ""  // From profile
    private var liveLatitude = 0.0
    private var liveLongitude = 0.0
    private var mapLatitude = 0.0
    private var mapLongitude = 0.0

    private var liveLocationCaptured = false
    private var mapLocationCaptured = false
    private var currentZone: ZoneType = ZoneType.GREEN

    private val mapPickerLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            mapLatitude = data?.getDoubleExtra("latitude", 0.0) ?: 0.0
            mapLongitude = data?.getDoubleExtra("longitude", 0.0) ?: 0.0
            mapLocationCaptured = true

            val locationText = String.format("%.4f, %.4f", mapLatitude, mapLongitude)
            findViewById<TextView>(R.id.tv_map_location_status)?.text =
                "✅ Selected: $locationText"
            findViewById<TextView>(R.id.tv_map_location_status)?.setTextColor(
                android.graphics.Color.GREEN)

            // Disable live location button
            findViewById<Button>(R.id.btn_get_live_location)?.isEnabled = false
            findViewById<Button>(R.id.btn_get_live_location)?.alpha = 0.5f

            Toast.makeText(this, "✅ Location picked!", Toast.LENGTH_SHORT).show()

            // Check Zone
            updateZoneStatus(mapLatitude, mapLongitude)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking)

        auth = FirebaseAuth.getInstance()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        dspId = intent.getStringExtra("dspId") ?: ""
        dspName = intent.getStringExtra("dspName") ?: ""
        ratePerAcre = intent.getDoubleExtra("rate", 0.0)
        farmId = intent.getStringExtra("farmId") ?: ""
        farmName = intent.getStringExtra("farmName") ?: ""
        prefilledAcres = intent.getStringExtra("acres") ?: ""
        prefilledCrop = intent.getStringExtra("cropType") ?: ""

        setupUI()
        setupCropSpinner()
        setupTimeSpinner()
        setupClickListeners()
        prefillData()
    }

    override fun onResume() {
        super.onResume()
        loadFarmerAddressDetails()
    }

    private fun setupUI() {
        findViewById<TextView>(R.id.tv_operator_name)?.text = getString(R.string.operator_name_label, dspName)
        findViewById<TextView>(R.id.tv_operator_rate)?.text = getString(R.string.rate_label_val, ratePerAcre.toString())

        findViewById<View>(R.id.btn_back)?.setOnClickListener { finish() }
    }

    private fun prefillData() {
        if (prefilledAcres.isNotEmpty()) {
            findViewById<EditText>(R.id.et_acres)?.setText(prefilledAcres)
            calculateEstimatedCost()
        }

        if (prefilledCrop.isNotEmpty()) {
            val spinner = findViewById<Spinner>(R.id.spinner_crop)
            val adapter = spinner?.adapter as? ArrayAdapter<String>
            if (adapter != null) {
                val position = (0 until adapter.count).firstOrNull { 
                    adapter.getItem(it).toString().equals(prefilledCrop, ignoreCase = true) 
                } ?: -1
                if (position != -1) {
                    spinner.setSelection(position)
                }
            }
        }
    }

    private fun loadFarmerAddressDetails() {
        val farmerId = auth.currentUser?.uid ?: return

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getProfile(farmerId)
                if (response.isSuccessful) {
                    val user = response.body()
                    if (user != null) {
                        val name = user.name ?: "Farmer"
                        farmerName = name
                        val state = user.state ?: "N/A"
                        val district = user.district ?: "N/A"
                        val mandal = user.mandal ?: "N/A"
                        val village = user.village ?: "N/A"

                        // Store selected address
                        selectedAddress = "$name, $village, $mandal, $district, $state"

                        // Display address
                        findViewById<TextView>(R.id.tv_farmer_name_addr)?.text = getString(R.string.name_label, name)
                        findViewById<TextView>(R.id.tv_state_addr)?.text = getString(R.string.state_label, state)
                        findViewById<TextView>(R.id.tv_district_addr)?.text = getString(R.string.district_label, district)
                        findViewById<TextView>(R.id.tv_mandal_addr)?.text = getString(R.string.mandal_label, mandal)
                        findViewById<TextView>(R.id.tv_village_addr)?.text = getString(R.string.village_label_val, village)

                        android.util.Log.d("BOOKING_ADDRESS", "Address loaded: $selectedAddress")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("BOOKING_ADDRESS", "Error loading profile: ${e.message}")
            }
        }
    }

    private fun updateZoneStatus(lat: Double, lng: Double) {
        currentZone = ZoneHelper.detectZone(lat, lng)

        findViewById<View>(R.id.card_zone_status)?.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tv_zone_title)?.text = getString(currentZone.titleRes)
        findViewById<TextView>(R.id.tv_zone_desc)?.text = getString(currentZone.descRes)
        findViewById<TextView>(R.id.tv_zone_icon)?.text = currentZone.icon

        val bgColor = android.graphics.Color.parseColor(currentZone.bgColor)
        val textColor = android.graphics.Color.parseColor(currentZone.textColor)

        findViewById<View>(R.id.layout_zone_bg)?.setBackgroundColor(bgColor)
        findViewById<TextView>(R.id.tv_zone_title)?.setTextColor(textColor)
        findViewById<TextView>(R.id.tv_zone_desc)?.setTextColor(textColor)

        // Update button state (appearance)
        val confirmBtn = findViewById<Button>(R.id.btn_confirm_booking)
        if (!currentZone.canBook) {
            confirmBtn?.alpha = 0.5f
            // We keep it enabled so we can show the "Red Zone" message on click
        } else {
            confirmBtn?.alpha = 1.0f
        }
    }

    private fun setupClickListeners() {
        findViewById<Button>(R.id.btn_edit_address)?.setOnClickListener {
            openProfileToEditAddress()
        }

        findViewById<Button>(R.id.btn_get_live_location)?.setOnClickListener {
            captureCurrentLocation()
        }

        findViewById<Button>(R.id.btn_pick_on_map)?.setOnClickListener {
            openMapPicker()
        }

        findViewById<EditText>(R.id.et_acres)?.addTextChangedListener(
            object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) {
                    calculateEstimatedCost()
                }
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            }
        )

        findViewById<EditText>(R.id.et_date)?.setOnClickListener {
            showDatePickerDialog()
        }
        findViewById<EditText>(R.id.et_date)?.isFocusable = false
        findViewById<EditText>(R.id.et_date)?.isClickable = true

        findViewById<Button>(R.id.btn_confirm_booking)?.setOnClickListener {
            if (!currentZone.canBook) {
                Toast.makeText(this,
                    getString(R.string.red_zone_error),
                    Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            submitBooking()
        }
    }

    private fun showDatePickerDialog() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = android.app.DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDay ->
                val formattedDate = String.format("%02d/%02d/%d", selectedDay, selectedMonth + 1, selectedYear)
                findViewById<EditText>(R.id.et_date)?.setText(formattedDate)
            },
            year, month, day
        )
        
        // Prevent selecting past dates
        datePickerDialog.datePicker.minDate = System.currentTimeMillis() - 1000
        datePickerDialog.show()
    }

    private fun captureCurrentLocation() {
        android.util.Log.d("LIVE_LOCATION", "Capturing current location...")

        if (mapLocationCaptured) {
            Toast.makeText(this, getString(R.string.map_location_already_selected), Toast.LENGTH_SHORT).show()
            return
        }

        // Check permissions
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_CODE)
                return
            }
        }

        // Use Current Location for better accuracy and fresh data
        findViewById<Button>(R.id.btn_get_live_location)?.isEnabled = false
        findViewById<Button>(R.id.btn_get_live_location)?.text = "📍 GETTING..."

        val locationRequest = com.google.android.gms.location.LocationRequest.Builder(
            com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, 1000
        ).setMaxUpdates(1).build()

        val locationCallback = object : com.google.android.gms.location.LocationCallback() {
            override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                val location = result.lastLocation
                if (location != null) {
                    liveLatitude = location.latitude
                    liveLongitude = location.longitude
                    liveLocationCaptured = true

                    val locationText = String.format("%.4f, %.4f", liveLatitude, liveLongitude)
                    findViewById<TextView>(R.id.tv_live_location_status)?.text = "✅ Captured: $locationText"
                    findViewById<TextView>(R.id.tv_live_location_status)?.setTextColor(android.graphics.Color.GREEN)

                    findViewById<Button>(R.id.btn_pick_on_map)?.isEnabled = false
                    findViewById<Button>(R.id.btn_pick_on_map)?.alpha = 0.5f

                    findViewById<Button>(R.id.btn_get_live_location)?.text = "✅ CAPTURED"
                    
                    Toast.makeText(this@BookingActivity, "✅ Location captured!", Toast.LENGTH_SHORT).show()
                    updateZoneStatus(liveLatitude, liveLongitude)
                } else {
                    Toast.makeText(this@BookingActivity, getString(R.string.unable_fresh_location), Toast.LENGTH_SHORT).show()
                    findViewById<Button>(R.id.btn_get_live_location)?.isEnabled = true
                    findViewById<Button>(R.id.btn_get_live_location)?.text = "📍 GET"
                }
                fusedLocationClient.removeLocationUpdates(this)
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, android.os.Looper.getMainLooper())
        } catch (e: SecurityException) {
            findViewById<Button>(R.id.btn_get_live_location)?.isEnabled = true
            findViewById<Button>(R.id.btn_get_live_location)?.text = "📍 GET"
        }
    }

    private fun openMapPicker() {
        if (liveLocationCaptured) {
            Toast.makeText(this,
                "Live location already captured. Cannot pick on map.",
                Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(this, MapPickerActivity::class.java)
        mapPickerLauncher.launch(intent)
    }

    private fun openProfileToEditAddress() {
        Toast.makeText(this,
            "Go to Profile to update address details",
            Toast.LENGTH_SHORT).show()

        val intent = Intent(this, ProfileActivity::class.java)
        startActivity(intent)
    }

    private suspend fun fetchDspTokenAndNotify(
        dspId: String,
        farmerName: String,
        crop: String,
        acres: String,
        bookingId: String
    ) {
        android.util.Log.d("NOTIFICATION_DSP", "Fetching token for DSP: $dspId")
        try {
            val response = RetrofitClient.api.getDspDetails(dspId)
            if (response.isSuccessful) {
                val dsp = response.body()
                val token = dsp?.fcmToken
                android.util.Log.d("NOTIFICATION_DSP", "DSP Token found: ${token?.take(10)}...")
                if (!token.isNullOrEmpty()) {
                    NotificationHelper.sendNewBookingNotification(
                        token, farmerName, crop, acres, bookingId
                    )
                } else {
                    android.util.Log.w("NOTIFICATION_DSP", "DSP Token is empty!")
                }
            } else {
                android.util.Log.e("NOTIFICATION_DSP", "DSP not found or API error: ${response.code()}")
            }
        } catch (e: Exception) {
            android.util.Log.e("NOTIFICATION_DSP", "Error fetching DSP: ${e.message}")
        }
    }

    private fun setupCropSpinner() {
        val crops = arrayOf(
            getString(R.string.crop_select),
            getString(R.string.crop_rice),
            getString(R.string.crop_wheat),
            getString(R.string.crop_cotton),
            getString(R.string.crop_sugarcane),
            getString(R.string.crop_maize),
            getString(R.string.crop_soybean),
            getString(R.string.crop_groundnut),
            getString(R.string.crop_pulses),
            getString(R.string.crop_chilli),
            getString(R.string.crop_onion),
            getString(R.string.crop_millets),
            getString(R.string.crop_tobacco),
            getString(R.string.crop_turmeric),
            getString(R.string.crop_ginger),
            getString(R.string.crop_potato),
            getString(R.string.crop_vegetables),
            getString(R.string.crop_fruits),
            getString(R.string.crop_spices),
            getString(R.string.crop_other)
        )

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, crops)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        findViewById<Spinner>(R.id.spinner_crop)?.adapter = adapter
    }

    private fun setupTimeSpinner() {
        val timeSlots = resources.getStringArray(R.array.time_slots_array)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, timeSlots)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        findViewById<Spinner>(R.id.spinner_time)?.adapter = adapter
    }

    private fun calculateEstimatedCost() {
        val acresStr = findViewById<EditText>(R.id.et_acres)?.text.toString()
        val acres = acresStr.toDoubleOrNull() ?: 0.0
        val cost = acres * ratePerAcre

        findViewById<TextView>(R.id.tv_estimated_cost)?.text = 
            String.format("₹%.0f", cost)
    }

    private fun submitBooking() {
        // Validation
        val acres = findViewById<EditText>(R.id.et_acres)?.text.toString().trim()
        val crop = findViewById<Spinner>(R.id.spinner_crop)?.selectedItem.toString()
        val chemical = findViewById<EditText>(R.id.et_chemical)?.text.toString().trim()
        val date = findViewById<EditText>(R.id.et_date)?.text.toString().trim()
        val time = findViewById<Spinner>(R.id.spinner_time)?.selectedItem.toString()

        if (acres.isEmpty() || crop == "Select Crop" || chemical.isEmpty() || 
            date.isEmpty() || time == "Select Time Slot") {
            Toast.makeText(this,
                getString(R.string.please_fill_all),
                Toast.LENGTH_SHORT).show()
            return
        }

        if (!liveLocationCaptured && !mapLocationCaptured) {
            Toast.makeText(this,
                getString(R.string.please_capture_location),
                Toast.LENGTH_SHORT).show()
            return
        }

        val farmerId = auth.currentUser?.uid ?: return
        val bookingId = UUID.randomUUID().toString()

        val finalLat = if (liveLocationCaptured) liveLatitude else mapLatitude
        val finalLng = if (liveLocationCaptured) liveLongitude else mapLongitude

        // Fix for SQL null issues: ensure we have valid values
        val bName = if (farmName.isNullOrEmpty()) "My Farm" else farmName

        // Try to format date for SQL DATE type (YYYY-MM-DD)
        var sqlDate: String? = null
        try {
            val parts = date.split("/")
            if (parts.size == 3) {
                // DD/MM/YYYY -> YYYY-MM-DD
                sqlDate = "${parts[2]}-${parts[1]}-${parts[0]}"
            }
        } catch (e: Exception) {
            android.util.Log.e("BOOKING_DATE", "Failed to parse date: $date")
        }

        // Generate creation timestamp (SQL style)
        val currentTimestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        val booking = Booking(
            bookingId = bookingId,
            farmerId = farmerId,
            farmerName = farmerName,
            dspId = dspId,
            dspName = dspName,
            farmId = farmId,
            farmName = bName,
            cropType = crop,
            acres = acres.toDouble(),
            estimate = (acres.toDouble() * ratePerAcre),
            bookingDate = sqlDate,
            date = date,
            timeSlot = time,
            chemical = chemical,
            farmerPhone = (auth.currentUser?.phoneNumber ?: ""),
            status = "REQUESTED",
            paymentStatus = "PENDING",
            paymentMethod = "",
            farmerAddress = selectedAddress,
            farmLatitude = finalLat,
            farmLongitude = finalLng,
            locationType = if (liveLocationCaptured) "LIVE" else "MAP",
            createdAt = currentTimestamp
        )

        android.util.Log.d("BOOKING_DEBUG", "Sending booking: $booking")

        findViewById<Button>(R.id.btn_confirm_booking)?.text = getString(R.string.booking_dots)
        findViewById<Button>(R.id.btn_confirm_booking)?.isEnabled = false

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.createBooking(booking)
                if (response.isSuccessful) {
                    Toast.makeText(this@BookingActivity, getString(R.string.booking_sent), Toast.LENGTH_SHORT).show()
                    android.util.Log.d("BOOKING_SUBMIT", "Booking created: $bookingId")

                    // Notify DSP - Wait for it to finish before closing activity
                    fetchDspTokenAndNotify(dspId, farmerName, crop, acres, bookingId)

                    val intent = Intent(this@BookingActivity, BookingConfirmActivity::class.java)
                    intent.putExtra("bookingId", bookingId)
                    intent.putExtra("dspName", dspName)
                    intent.putExtra("crop", crop)
                    intent.putExtra("acres", acres)
                    intent.putExtra("chemical", chemical)
                    intent.putExtra("date", date)
                    intent.putExtra("timeSlot", time)
                    intent.putExtra("estimate", (acres.toDouble() * ratePerAcre))
                    startActivity(intent)
                    finish()
                } else {
                    throw Exception("API Error: ${response.code()}")
                }
            } catch (e: Exception) {
                Toast.makeText(this@BookingActivity, getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
                android.util.Log.e("BOOKING_SUBMIT", "Error: ${e.message}")
                findViewById<Button>(R.id.btn_confirm_booking)?.text = "✅ CONFIRM BOOKING"
                findViewById<Button>(R.id.btn_confirm_booking)?.isEnabled = true
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                captureCurrentLocation()
            } else {
                Toast.makeText(this,
                    "Location permission required",
                    Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val LOCATION_PERMISSION_CODE = 101
    }
}
