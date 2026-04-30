package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivitySprayReportBinding

class SprayReportActivity : BaseActivity() {

    private lateinit var binding: ActivitySprayReportBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySprayReportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Dummy report data — real data from Firebase in Step 9
        binding.tvAreaSprayed.text    = "2.5 acres"
        binding.tvFlightTime.text     = "45 minutes"
        binding.tvMixUsed.text        = "25 litres"
        binding.tvChemical.text       = "Chlorpyrifos 20% EC"
        binding.tvWeather.text        = "Clear, Wind: 8 km/h"
        binding.tvCompletedAt.text    = "15 Jun 2024, 9:45 AM"
        binding.tvNotes.text          = "Uniform coverage achieved. No re-spray needed."

        binding.btnRateService.setOnClickListener {
            startActivity(Intent(this, RatingActivity::class.java))
        }

        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }
    }
}