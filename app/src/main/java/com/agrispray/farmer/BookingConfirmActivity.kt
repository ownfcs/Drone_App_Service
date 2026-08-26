package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.agrispray.farmer.databinding.ActivityBookingConfirmBinding
import com.google.firebase.firestore.FirebaseFirestore

class BookingConfirmActivity : BaseActivity() {

    private lateinit var binding: ActivityBookingConfirmBinding
    private var bookingId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingConfirmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get all booking details from intent
        bookingId = intent.getStringExtra("bookingId") ?: ""
        val dspName = intent.getStringExtra("dspName") ?: ""
        val crop = intent.getStringExtra("crop") ?: ""
        val acres = intent.getStringExtra("acres") ?: ""
        val chemical = intent.getStringExtra("chemical") ?: ""
        val date = intent.getStringExtra("date") ?: ""
        val timeSlot = intent.getStringExtra("timeSlot") ?: ""
        val estimate = intent.getDoubleExtra("estimate", 0.0)

        if (dspName.isEmpty() && bookingId.isNotEmpty()) {
            // If extras are missing, fetch from Firestore
            fetchBookingDetails(bookingId)
        } else {
            // Show booking summary immediately if we have data
            displaySummary(dspName, crop, acres, chemical, date, timeSlot, estimate)
        }

        // Track booking button
        binding.btnTrackBooking.setOnClickListener {
            val intent = Intent(this, TrackingActivity::class.java)
            intent.putExtra("bookingId", bookingId)
            // Note: If data was fetched from Firestore, we should use the updated variables here
            // For simplicity, we assume dspName etc. are available or will be handled in TrackingActivity
            startActivity(intent)
        }

        // Go home button
        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }
    }

    private fun fetchBookingDetails(id: String) {
        FirebaseFirestore.getInstance().collection("bookings").document(id)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val dName = doc.getString("dspName") ?: ""
                    val cType = doc.getString("cropType") ?: ""
                    
                    val acresVal = doc.get("acres")
                    val aNum = when (acresVal) {
                        is Number -> acresVal.toString()
                        else -> acresVal?.toString() ?: ""
                    }

                    val chem = doc.getString("chemical") ?: ""
                    val dDate = doc.getString("date") ?: ""
                    val tSlot = doc.getString("timeSlot") ?: ""
                    val est = doc.getDouble("estimate") ?: 0.0

                    displaySummary(dName, cType, aNum, chem, dDate, tSlot, est)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, getString(R.string.error_loading_details, e.message), Toast.LENGTH_SHORT).show()
            }
    }

    private fun displaySummary(
        dspName: String,
        crop: String,
        acres: String,
        chemical: String,
        date: String,
        timeSlot: String,
        estimate: Double
    ) {
        val localizedCrop = Booking.localizeCrop(this, crop)
        binding.tvSummary.text = """
${getString(R.string.operator_label)}$dspName
${getString(R.string.crop_label)}$localizedCrop
${getString(R.string.acres_label)}$acres
${getString(R.string.chemical_label)}$chemical
${getString(R.string.date_label)}$date
${getString(R.string.time_label)}$timeSlot
${getString(R.string.est_cost_label)}${"%.0f".format(estimate)}
        """.trimIndent()
    }
}
