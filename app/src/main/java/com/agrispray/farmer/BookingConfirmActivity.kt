package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityBookingConfirmBinding

class BookingConfirmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookingConfirmBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingConfirmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val dspName  = intent.getStringExtra("dspName")  ?: ""
        val crop     = intent.getStringExtra("crop")     ?: ""
        val acres    = intent.getStringExtra("acres")    ?: ""
        val chemical = intent.getStringExtra("chemical") ?: ""
        val date     = intent.getStringExtra("date")     ?: ""
        val timeSlot = intent.getStringExtra("timeSlot") ?: ""
        val estimate = intent.getDoubleExtra("estimate", 0.0)

        binding.tvSummary.text = """
            Operator  : $dspName
            Crop      : $crop
            Acres     : $acres
            Chemical  : $chemical
            Date      : $date
            Time      : $timeSlot
            Est. Cost : ₹${"%.0f".format(estimate)}
        """.trimIndent()

        // Track booking button
        binding.btnTrackBooking.setOnClickListener {
            val intent = Intent(this, TrackingActivity::class.java)
            intent.putExtra("dspName",  dspName)
            intent.putExtra("crop",     crop)
            intent.putExtra("acres",    acres)
            intent.putExtra("date",     date)
            intent.putExtra("estimate", estimate)
            startActivity(intent)
        }

        // Go home button
        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }
    }
}