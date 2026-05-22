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
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BookingActivity : BaseActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var dspId = ""
    private var dspName = ""
    private var ratePerAcre = 0.0
    private var farmId = ""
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

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        dspId = intent.getStringExtra("dspId") ?: ""
        dspName = intent.getStringExtra("dspName") ?: ""
        ratePerAcre = intent.getDoubleExtra("rate", 0.0)
        farmId = intent.getStringExtra("farmId") ?: ""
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

        db.collection("users")
            .document(farmerId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val name = doc.getString("name") ?: "Farmer"
                    farmerName = name
                    val state = doc.getString("state") ?: "N/A"
                    val district = doc.getString("district") ?: "N/A"
                    val mandal = doc.getString("mandal") ?: "N/A"
                    val village = doc.getString("village") ?: "N/A"

                    // Store selected address
                    selectedAddress = "$name, $village, $mandal, $district, $state"

                    // Display address
                    findViewById<TextView>(R.id.tv_farmer_name_addr)?.text = getString(R.string.name_label, name)
                    findViewById<TextView>(R.id.tv_state_addr)?.text = getString(R.string.state_label, state)
                    findViewById<TextView>(R.id.tv_district_addr)?.text = getString(R.string.district_label, district)
                    findViewById<TextView>(R.id.tv_mandal_addr)?.text = getString(R.string.mandal_label, mandal)
                    findViewById<TextView>(R.id.tv_village_addr)?.text = getString(R.string.village_label_val, village)

                    android.util.Log.d("BOOKING_ADDRESS", 
                        "Address loaded: $selectedAddress")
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

    private fun captureCurrentLocation() {
        android.util.Log.d("LIVE_LOCATION", "Capturing current location...")

        if (mapLocationCaptured) {
            Toast.makeText(this,
                "Map location already selected. Cannot use live location.",
                Toast.LENGTH_SHORT).show()
            return
        }

        // Check permissions
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION),
                    LOCATION_PERMISSION_CODE
                )
                return
            }
        }

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    liveLatitude = location.latitude
                    liveLongitude = location.longitude
                    liveLocationCaptured = true

                    val locationText = String.format("%.4f, %.4f", liveLatitude, liveLongitude)
                    findViewById<TextView>(R.id.tv_live_location_status)?.text = 
                        "✅ Captured: $locationText"
                    findViewById<TextView>(R.id.tv_live_location_status)?.setTextColor(
                        android.graphics.Color.GREEN)

                    // Disable map picker
                    findViewById<Button>(R.id.btn_pick_on_map)?.isEnabled = false
                    findViewById<Button>(R.id.btn_pick_on_map)?.alpha = 0.5f

                    Toast.makeText(this,
                        "✅ Location captured!",
                        Toast.LENGTH_SHORT).show()

                    android.util.Log.d("LIVE_LOCATION",
                        "Captured: $liveLatitude, $liveLongitude")

                    // Check Zone
                    updateZoneStatus(liveLatitude, liveLongitude)
                } else {
                    Toast.makeText(this,
                        "Unable to get location. Enable location services.",
                        Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this,
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT).show()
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

    private fun fetchDspTokenAndNotify(
        dspId: String,
        farmerName: String,
        crop: String,
        acres: String,
        bookingId: String
    ) {
        android.util.Log.d("NOTIFICATION_DSP", "Fetching token for DSP: $dspId")
        db.collection("dsps").document(dspId).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val token = doc.getString("fcmToken")
                    android.util.Log.d("NOTIFICATION_DSP", "DSP Token found: ${token?.take(10)}...")
                    if (!token.isNullOrEmpty()) {
                        NotificationHelper.sendNewBookingNotification(
                            token, farmerName, crop, acres, bookingId
                        )
                    } else {
                        android.util.Log.w("NOTIFICATION_DSP", "DSP Token is empty!")
                    }
                } else {
                    android.util.Log.e("NOTIFICATION_DSP", "DSP document NOT FOUND in 'dsps' collection!")
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("NOTIFICATION_DSP", "Error fetching DSP: ${e.message}")
            }
    }

    private fun setupCropSpinner() {
        val crops = arrayOf(
            getString(R.string.crop_select),
            getString(R.string.crop_rice),
            getString(R.string.crop_wheat),
            getString(R.string.crop_corn),
            getString(R.string.crop_cotton),
            getString(R.string.crop_sugarcane),
            getString(R.string.crop_pulses),
            getString(R.string.crop_vegetables)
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
        val bookingId = db.collection("bookings").document().id

        val finalLat = if (liveLocationCaptured) liveLatitude else mapLatitude
        val finalLng = if (liveLocationCaptured) liveLongitude else mapLongitude
        val locationType = if (liveLocationCaptured) "LIVE" else "MAP"

        val bookingData = hashMapOf(
            "bookingId" to bookingId,
            "farmerId" to farmerId,
            "farmerName" to farmerName,
            "dspId" to dspId,
            "dspName" to dspName,
            "farmId" to farmId,
            "cropType" to crop,
            "acres" to acres.toDouble(),
            "estimate" to (acres.toDouble() * ratePerAcre),
            "date" to date,
            "timeSlot" to time,
            "chemical" to chemical,
            "farmerPhone" to (auth.currentUser?.phoneNumber ?: ""),
            "status" to "REQUESTED",
            "paymentStatus" to "PENDING",
            "paymentMethod" to "",
            // Location fields
            "farmerAddress" to selectedAddress,
            "farmLatitude" to finalLat,
            "farmLongitude" to finalLng,
            "locationType" to locationType,
            // Timestamps
            "createdAt" to System.currentTimeMillis()
        )

        findViewById<Button>(R.id.btn_confirm_booking)?.text = getString(R.string.booking_dots)
        findViewById<Button>(R.id.btn_confirm_booking)?.isEnabled = false

        db.collection("bookings").document(bookingId)
            .set(bookingData)
            .addOnSuccessListener {
                Toast.makeText(this,
                    "Booking Sent!",
                    Toast.LENGTH_SHORT).show()

                android.util.Log.d("BOOKING_SUBMIT",
                    "Booking created: $bookingId")

                // Notify DSP
                fetchDspTokenAndNotify(dspId, farmerName, crop, acres, bookingId)

                val intent = Intent(this, BookingConfirmActivity::class.java)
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
            }
            .addOnFailureListener { e ->
                Toast.makeText(this,
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT).show()

                android.util.Log.e("BOOKING_SUBMIT", "Error: ${e.message}")

                findViewById<Button>(R.id.btn_confirm_booking)?.text = "✅ CONFIRM BOOKING"
                findViewById<Button>(R.id.btn_confirm_booking)?.isEnabled = true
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
