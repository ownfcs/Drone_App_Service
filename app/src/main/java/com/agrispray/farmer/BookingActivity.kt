package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityBookingBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BookingActivity : BaseActivity() {

    private lateinit var binding: ActivityBookingBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private var dspId       = ""
    private var dspName     = ""
    private var ratePerAcre = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Firebase
        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        // Get DSP info
        dspId       = intent.getStringExtra("dspId")   ?: ""
        dspName     = intent.getStringExtra("dspName") ?: ""
        ratePerAcre = intent.getDoubleExtra("rate", 0.0)

        binding.tvDspName.text  = "Operator: $dspName"
        binding.tvRateInfo.text = "Rate: ₹$ratePerAcre per acre"

        binding.btnBack.setOnClickListener { finish() }

        // Crop spinner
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
            this,
            android.R.layout.simple_spinner_item,
            crops
        ).also {
            it.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }

        // Time slot spinner
        val slots = listOf(
            "Select Time Slot",
            "6:00 AM – 8:00 AM",
            "8:00 AM – 10:00 AM",
            "10:00 AM – 12:00 PM",
            "4:00 PM – 6:00 PM"
        )
        binding.spinnerTimeSlot.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            slots
        ).also {
            it.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }

        // Live cost estimate
        binding.etAcres.addTextChangedListener(
            object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) {
                    val acres    = s.toString().toDoubleOrNull() ?: 0.0
                    val estimate = acres * ratePerAcre
                    binding.tvEstimate.text =
                        "Estimated Cost: ₹${"%.0f".format(estimate)}"
                }
                override fun beforeTextChanged(
                    s: CharSequence?, start: Int,
                    count: Int, after: Int) {}
                override fun onTextChanged(
                    s: CharSequence?, start: Int,
                    before: Int, count: Int) {}
            }
        )

        // Confirm booking
        binding.btnConfirmBooking.setOnClickListener {
            saveBooking()
        }
    }

    private fun saveBooking() {
        val acres    = binding.etAcres.text.toString().trim()
        val chemical = binding.etChemical.text.toString().trim()
        val date     = binding.etDate.text.toString().trim()
        val crop     = binding.spinnerCrop.selectedItem.toString()
        val timeSlot = binding.spinnerTimeSlot.selectedItem.toString()

        // Validation
        if (acres.isEmpty()) {
            binding.etAcres.error = "Enter acres"
            return
        }
        if (chemical.isEmpty()) {
            binding.etChemical.error = "Enter chemical name"
            return
        }
        if (date.isEmpty()) {
            binding.etDate.error = "Enter date"
            return
        }
        if (crop == "Select Crop") {
            Toast.makeText(this,
                "Please select a crop", Toast.LENGTH_SHORT).show()
            return
        }
        if (timeSlot == "Select Time Slot") {
            Toast.makeText(this,
                "Please select a time slot", Toast.LENGTH_SHORT).show()
            return
        }

        val uid = auth.currentUser?.uid ?: return
        val estimate = (acres.toDoubleOrNull() ?: 0.0) * ratePerAcre

        // Disable button
        binding.btnConfirmBooking.isEnabled = false
        binding.btnConfirmBooking.text      = "Saving..."

        // Create booking reference
        val bookingRef = db.collection("bookings").document()

        val booking = Booking(
            bookingId  = bookingRef.id,
            farmerId   = uid,
            dspId      = dspId,
            dspName    = dspName,
            cropType   = crop,
            acres      = acres,
            chemical   = chemical,
            date       = date,
            timeSlot   = timeSlot,
            estimate   = estimate,
            status     = "REQUESTED",
            createdAt  = System.currentTimeMillis()
        )

        // Save to Firestore
        bookingRef.set(booking)
            .addOnSuccessListener {
                binding.btnConfirmBooking.isEnabled = true
                binding.btnConfirmBooking.text      = "Confirm Booking"

                Toast.makeText(this,
                    "✅ Booking saved!", Toast.LENGTH_SHORT).show()

                // Go to confirmation screen
                val intent = Intent(this, BookingConfirmActivity::class.java)
                intent.putExtra("bookingId", bookingRef.id)
                intent.putExtra("dspName",   dspName)
                intent.putExtra("crop",      crop)
                intent.putExtra("acres",     acres)
                intent.putExtra("chemical",  chemical)
                intent.putExtra("date",      date)
                intent.putExtra("timeSlot",  timeSlot)
                intent.putExtra("estimate",  estimate)
                startActivity(intent)
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnConfirmBooking.isEnabled = true
                binding.btnConfirmBooking.text      = "Confirm Booking"
                Toast.makeText(this,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG).show()
            }
    }
}