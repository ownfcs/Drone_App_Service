package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityBookingBinding

class BookingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookingBinding
    private var dspId      = ""
    private var dspName    = ""
    private var ratePerAcre = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get DSP info from DspListActivity
        dspId       = intent.getStringExtra("dspId")   ?: ""
        dspName     = intent.getStringExtra("dspName") ?: ""
        ratePerAcre = intent.getDoubleExtra("rate", 0.0)

        binding.tvDspName.text    = "Operator: $dspName"
        binding.tvRateInfo.text   = "Rate: ₹$ratePerAcre per acre"

        // Crop spinner
        val crops = listOf(
            "Select Crop", "Rice", "Cotton", "Wheat",
            "Sugarcane", "Maize", "Soybean",
            "Groundnut", "Chilli", "Onion", "Other"
        )
        binding.spinnerCrop.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, crops
        ).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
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
            this, android.R.layout.simple_spinner_item, slots
        ).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        // Live cost estimate when acres changes
        binding.etAcres.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                val acres = s.toString().toDoubleOrNull() ?: 0.0
                val estimate = acres * ratePerAcre
                binding.tvEstimate.text = "Estimated Cost: ₹${"%.0f".format(estimate)}"
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        binding.btnBack.setOnClickListener { finish() }

        // Confirm booking
        binding.btnConfirmBooking.setOnClickListener {
            val acres     = binding.etAcres.text.toString().trim()
            val chemical  = binding.etChemical.text.toString().trim()
            val date      = binding.etDate.text.toString().trim()
            val crop      = binding.spinnerCrop.selectedItem.toString()
            val timeSlot  = binding.spinnerTimeSlot.selectedItem.toString()

            // Validation
            if (acres.isEmpty()) {
                binding.etAcres.error = "Enter acres"
                return@setOnClickListener
            }
            if (chemical.isEmpty()) {
                binding.etChemical.error = "Enter chemical name"
                return@setOnClickListener
            }
            if (date.isEmpty()) {
                binding.etDate.error = "Enter date"
                return@setOnClickListener
            }
            if (crop == "Select Crop") {
                Toast.makeText(this, "Please select a crop", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (timeSlot == "Select Time Slot") {
                Toast.makeText(this, "Please select a time slot", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val estimate = (acres.toDoubleOrNull() ?: 0.0) * ratePerAcre

            // Go to confirmation screen
            val intent = Intent(this, BookingConfirmActivity::class.java)
            intent.putExtra("dspName",  dspName)
            intent.putExtra("crop",     crop)
            intent.putExtra("acres",    acres)
            intent.putExtra("chemical", chemical)
            intent.putExtra("date",     date)
            intent.putExtra("timeSlot", timeSlot)
            intent.putExtra("estimate", estimate)
            startActivity(intent)
        }
    }
}