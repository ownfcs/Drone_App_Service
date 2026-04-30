package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityTrackingBinding

class TrackingActivity : BaseActivity() {

    private lateinit var binding: ActivityTrackingBinding

    // Status steps — initialized in onCreate after context is ready
    private lateinit var statusSteps: List<String>
    private var currentStep = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrackingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize status steps with localized strings
        statusSteps = listOf(
            getString(R.string.status_requested),
            getString(R.string.status_confirmed),
            getString(R.string.status_on_way),
            getString(R.string.status_in_progress),
            getString(R.string.status_completed)
        )

        // Get booking details
        val dspName  = intent.getStringExtra("dspName")  ?: "Drone Services"
        val crop     = intent.getStringExtra("crop")     ?: "Rice"
        val acres    = intent.getStringExtra("acres")    ?: "2"
        val date     = intent.getStringExtra("date")     ?: ""
        val estimate = intent.getDoubleExtra("estimate", 0.0)

        // Show booking info with localized labels
        binding.tvDspName.text  = "${getString(R.string.operator_label)}$dspName"
        binding.tvCrop.text     = "${getString(R.string.crop_label)}$crop"
        binding.tvAcres.text    = "${getString(R.string.acres_label)}$acres"
        binding.tvDate.text     = "${getString(R.string.date_label)}$date"
        binding.tvEstimate.text = "${getString(R.string.est_cost_label)}${"%.0f".format(estimate)}"

        // Show first status
        updateStatus(0)

        // Simulate next status button
        binding.btnSimulateNext.setOnClickListener {
            if (currentStep < statusSteps.size - 1) {
                currentStep++
                updateStatus(currentStep)
            } else {
                Toast.makeText(this,
                    getString(R.string.msg_completed),
                    Toast.LENGTH_SHORT).show()
                binding.btnPay.isEnabled    = true
                binding.btnPay.alpha        = 1.0f
                binding.btnReport.isEnabled = true
                binding.btnReport.alpha     = 1.0f
                binding.btnRate.isEnabled   = true
                binding.btnRate.alpha       = 1.0f
            }
        }

        binding.btnBack.setOnClickListener { finish() }

        // Payment button
        binding.btnPay.setOnClickListener {
            val intent = Intent(this, PaymentActivity::class.java)
            intent.putExtra("dspName",  dspName)
            intent.putExtra("estimate", estimate)
            startActivity(intent)
        }

        // Report button
        binding.btnReport.setOnClickListener {
            startActivity(Intent(this, SprayReportActivity::class.java))
        }

        // Rate button
        binding.btnRate.setOnClickListener {
            startActivity(Intent(this, RatingActivity::class.java))
        }
    }

    private fun updateStatus(step: Int) {
        binding.tvCurrentStatus.text =
            "${getString(R.string.status_label)}${statusSteps[step]}"

        // Update step colors
        val stepViews = listOf(
            binding.step1,
            binding.step2,
            binding.step3,
            binding.step4,
            binding.step5
        )

        stepViews.forEachIndexed { index, view ->
            if (index <= step) {
                view.setBackgroundColor(
                    resources.getColor(R.color.green_primary, null)
                )
            } else {
                view.setBackgroundColor(
                    resources.getColor(android.R.color.darker_gray, null)
                )
            }
        }

        // Status message
        binding.tvStatusMessage.text = when (step) {
            0 -> "⏳ ${getString(R.string.msg_waiting)}"
            1 -> "✅ ${getString(R.string.msg_confirmed)}"
            2 -> "🚗 ${getString(R.string.msg_on_way)}"
            3 -> "🚁 ${getString(R.string.msg_in_progress)}"
            4 -> "🎉 ${getString(R.string.msg_completed)}"
            else -> ""
        }
    }
}