package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import com.agrispray.farmer.databinding.ActivityBookingConfirmBinding

class BookingConfirmActivity : BaseActivity() {

    private lateinit var binding: ActivityBookingConfirmBinding
    private var bookingId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingConfirmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get all booking details
        bookingId        = intent.getStringExtra("bookingId")  ?: ""
        val dspName      = intent.getStringExtra("dspName")    ?: ""
        val crop         = intent.getStringExtra("crop")       ?: ""
        val acres        = intent.getStringExtra("acres")      ?: ""
        val chemical     = intent.getStringExtra("chemical")   ?: ""
        val date         = intent.getStringExtra("date")       ?: ""
        val timeSlot     = intent.getStringExtra("timeSlot")   ?: ""
        val estimate     = intent.getDoubleExtra("estimate",    0.0)

        // Show booking summary using string resources
        binding.tvSummary.text = """
${getString(R.string.operator_label)}$dspName
${getString(R.string.crop_label)}$crop
${getString(R.string.acres_label)}$acres
${getString(R.string.chemical_label)}$chemical
${getString(R.string.date_label)}$date
${getString(R.string.time_label)}$timeSlot
${getString(R.string.est_cost_label)}${"%.0f".format(estimate)}
        """.trimIndent()

        // Track booking button
        binding.btnTrackBooking.setOnClickListener {
            val intent = Intent(this, TrackingActivity::class.java)
            intent.putExtra("bookingId", bookingId)
            intent.putExtra("dspName",   dspName)
            intent.putExtra("crop",      crop)
            intent.putExtra("acres",     acres)
            intent.putExtra("date",      date)
            intent.putExtra("estimate",  estimate)
            startActivity(intent)
        }

        // Go home button
        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }
    }
}