package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityBookingBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import android.view.View
import com.agrispray.farmer.FcmHelper
class BookingActivity : BaseActivity() {

    private lateinit var binding: ActivityBookingBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private var selectedDspId = ""
    private var selectedDspName = ""
    private var ratePerAcre = 0.0

    // Farm details passed from My Farms
    private var prefillFarmId = ""
    private var prefillFarmName = ""
    private var prefillAcres = ""
    private var prefillCrop = ""
    private var prefillVillage = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        // DSP info
        selectedDspId = intent.getStringExtra("dspId") ?: ""
        selectedDspName = intent.getStringExtra("dspName") ?: ""
        ratePerAcre = intent.getDoubleExtra("rate", 0.0)

        // Pre-fill farm info (if coming from My Farms)
        prefillFarmId = intent.getStringExtra("farmId") ?: ""
        prefillFarmName = intent.getStringExtra("farmName") ?: ""
        prefillAcres = intent.getStringExtra("acres") ?: ""
        prefillCrop = intent.getStringExtra("cropType") ?: ""
        prefillVillage = intent.getStringExtra("village") ?: ""

        binding.tvDspName.text = "Operator: $selectedDspName"
        binding.tvRateInfo.text = "Rate: ₹$ratePerAcre per acre"

        binding.btnBack.setOnClickListener { finish() }

        setupCropSpinner()
        setupTimeSlots()
        prefillForm()
        setupCalculation()

        binding.btnConfirmBooking.setOnClickListener {
            createBooking()
        }
    }

    private fun setupCropSpinner() {
        val crops = listOf(
            getString(R.string.crop_select),
            getString(R.string.crop_rice),
            getString(R.string.crop_cotton),
            getString(R.string.crop_wheat),
            getString(R.string.crop_sugarcane),
            getString(R.string.crop_maize),
            getString(R.string.crop_soybean),
            getString(R.string.crop_groundnut),
            getString(R.string.crop_chilli),
            getString(R.string.crop_onion),
            getString(R.string.crop_other)
        )
        binding.spinnerCrop.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, crops
        ).also {
            it.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }
    }

    private fun setupTimeSlots() {
        val slots = listOf(
            "Select Time Slot",
            "6:00 AM – 8:00 AM",
            "8:00 AM – 10:00 AM",
            "10:00 AM – 12:00 PM",
            "4:00 PM – 6:00 PM"
        )
        binding.spinnerTimeSlot.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, slots
        ).also {
            it.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }
    }

    private fun prefillForm() {
        if (prefillAcres.isNotEmpty()) {
            // Pre-fill acres
            binding.etAcres.setText(prefillAcres)
            // Lock acres field
            binding.etAcres.isEnabled = false
            binding.etAcres.alpha = 0.7f
            updateEstimate(prefillAcres)
        }

        // Pre-select crop and lock it
        // Pre-select crop and lock it
        if (prefillCrop.isNotEmpty()) {
            val adapter = binding.spinnerCrop.adapter
                    as? ArrayAdapter<String>

            var index = -1

            // Try exact match first
            for (i in 0 until (adapter?.count ?: 0)) {
                if (adapter?.getItem(i) == prefillCrop) {
                    index = i
                    break
                }
            }

            // If not found try English crop names
            if (index == -1) {
                val englishCrops = listOf(
                    "Select Crop", "Rice", "Cotton", "Wheat",
                    "Sugarcane", "Maize", "Soybean",
                    "Groundnut", "Chilli", "Onion", "Other"
                )
                val englishIndex = englishCrops.indexOf(prefillCrop)
                if (englishIndex >= 0) index = englishIndex
            }

            if (index > 0) {
                binding.spinnerCrop.setSelection(index)
                binding.spinnerCrop.isEnabled = false
                binding.spinnerCrop.alpha = 0.7f
            }
        }
    }

    private fun setupCalculation() {
        binding.etAcres.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                updateEstimate(s.toString())
            }

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun updateEstimate(acresStr: String) {
        val acres = acresStr.toDoubleOrNull() ?: 0.0
        val estimate = acres * ratePerAcre
        binding.tvEstimate.text =
            "Estimated Cost: ₹${"%.0f".format(estimate)}"
    }

    private fun createBooking() {
        val acres = binding.etAcres.text.toString().trim()
        val chemical = binding.etChemical.text.toString().trim()
        val date = binding.etDate.text.toString().trim()
        val crop = binding.spinnerCrop.selectedItem.toString()
        val timeSlot = binding.spinnerTimeSlot.selectedItem.toString()

        if (acres.isEmpty()) {
            binding.etAcres.error = "Enter acres"; return
        }
        if (chemical.isEmpty()) {
            binding.etChemical.error = "Enter chemical"; return
        }
        if (date.isEmpty()) {
            binding.etDate.error = "Enter date"; return
        }
        if (crop == getString(R.string.crop_select)) {
            Toast.makeText(
                this,
                "Please select a crop", Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (timeSlot == "Select Time Slot") {
            Toast.makeText(
                this,
                "Please select a time slot", Toast.LENGTH_SHORT
            ).show()
            return
        }

        val uid = auth.currentUser?.uid ?: return
        val phone = auth.currentUser?.phoneNumber ?: ""
        val estimate = (acres.toDoubleOrNull() ?: 0.0) * ratePerAcre

        binding.btnConfirmBooking.isEnabled = false
        binding.btnConfirmBooking.text = "Saving..."

        // Get full farmer profile
        db.collection("users").document(uid).get()
            .addOnSuccessListener { userDoc ->
                val farmerName = userDoc.getString("name") ?: ""
                val village = userDoc.getString("village") ?: prefillVillage
                val mandal = userDoc.getString("mandal") ?: ""
                val district = userDoc.getString("district") ?: ""
                val state = userDoc.getString("state") ?: ""
                val lat = userDoc.getDouble("latitude") ?: 0.0
                val lng = userDoc.getDouble("longitude") ?: 0.0

                val bookingRef = db.collection("bookings").document()

                val booking = Booking(
                    bookingId = bookingRef.id,
                    farmerId = uid, // Farmer's Firebase Auth UID
                    farmId = prefillFarmId,
                    dspId = selectedDspId,
                    dspName = selectedDspName,
                    farmerName = farmerName,
                    farmerPhone = phone,
                    farmName = prefillFarmName,
                    village = village,
                    mandal = mandal,
                    district = district,
                    state = state,
                    cropType = crop,
                    acres = acres,
                    chemical = chemical,
                    date = date,
                    timeSlot = timeSlot,
                    estimate = estimate,
                    latitude = lat,
                    longitude = lng,
                    status = "REQUESTED",
                    createdAt = System.currentTimeMillis()
                )

                bookingRef.set(booking)
                    .addOnSuccessListener {
                        binding.btnConfirmBooking.isEnabled = true
                        binding.btnConfirmBooking.text = "Confirm Booking"

                        android.util.Log.d("BOOKING",
                            "Booking created with dspId: $selectedDspId")

                        // Notify DSP about new booking
                        notifyDspAboutNewBooking(
                            dspId      = selectedDspId,
                            farmerName = farmerName,
                            bookingId  = bookingRef.id,
                            crop       = crop
                        )

                        val intent = Intent(this, BookingConfirmActivity::class.java)
                        intent.putExtra("bookingId", bookingRef.id)
                        intent.putExtra("dspName", selectedDspName)
                        intent.putExtra("crop", crop)
                        intent.putExtra("acres", acres)
                        intent.putExtra("chemical", chemical)
                        intent.putExtra("date", date)
                        intent.putExtra("timeSlot", timeSlot)
                        intent.putExtra("estimate", estimate)
                        startActivity(intent)
                        finish()
                    }
                    .addOnFailureListener { e ->
                        binding.btnConfirmBooking.isEnabled = true
                        binding.btnConfirmBooking.text = "Confirm Booking"
                        Toast.makeText(
                            this,
                            "Error: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .addOnFailureListener {
                binding.btnConfirmBooking.isEnabled = true
                binding.btnConfirmBooking.text = "Confirm Booking"
                Toast.makeText(
                    this,
                    "Could not load profile",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun notifyDspAboutNewBooking(
        dspId     : String,
        farmerName: String,
        bookingId : String,
        crop      : String
    ) {
        android.util.Log.d("FCM_BOOKING",
            "Notifying DSP: $dspId about new booking")

        // Get DSP's FCM token
        db.collection("dsps")
            .document(dspId)
            .get()
            .addOnSuccessListener { doc ->
                val dspToken = doc?.getString("fcmToken") ?: ""

                android.util.Log.d("FCM_BOOKING",
                    "DSP token: ${dspToken.take(20)}...")

                if (dspToken.isEmpty()) {
                    android.util.Log.e("FCM_BOOKING",
                        "❌ DSP token is EMPTY!")
                    return@addOnSuccessListener
                }

                // Send notification to DSP
                FcmHelper.sendNotification(
                    toToken   = dspToken,
                    title     = "🔔 New Booking Request!",
                    body      = "$farmerName wants to book a spray • $crop",
                    bookingId = bookingId,
                    type      = "NEW_BOOKING"
                )

                android.util.Log.d("FCM_BOOKING",
                    "✅ Notification sent to DSP!")
            }
            .addOnFailureListener { e ->
                android.util.Log.e("FCM_BOOKING",
                    "Failed: ${e.message}")
            }
    }
}