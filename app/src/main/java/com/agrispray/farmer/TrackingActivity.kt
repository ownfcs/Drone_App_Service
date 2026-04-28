package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityTrackingBinding

class TrackingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTrackingBinding

    // Status steps in order
    private val statusSteps = listOf(
        "REQUESTED",
        "CONFIRMED",
        "ON THE WAY",
        "IN PROGRESS",
        "COMPLETED"
    )
    private var currentStep = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrackingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get booking details passed from BookingConfirmActivity
        val dspName  = intent.getStringExtra("dspName")  ?: "Raju Drone Services"
        val crop     = intent.getStringExtra("crop")     ?: "Rice"
        val acres    = intent.getStringExtra("acres")    ?: "2.5"
        val date     = intent.getStringExtra("date")     ?: "2024-06-15"
        val estimate = intent.getDoubleExtra("estimate", 0.0)

        binding.tvDspName.text  = "Operator: $dspName"
        binding.tvCrop.text     = "Crop: $crop"
        binding.tvAcres.text    = "Acres: $acres"
        binding.tvDate.text     = "Date: $date"
        binding.tvEstimate.text = "Est. Cost: ₹${"%.0f".format(estimate)}"

        // Show first status
        updateStatus(0)

        // Simulate status changes every 3 seconds (for demo)
        // Real status comes from Firebase in Step 9
        binding.btnSimulateNext.setOnClickListener {
            if (currentStep < statusSteps.size - 1) {
                currentStep++
                updateStatus(currentStep)
            } else {
                Toast.makeText(this,
                    "Job Completed! Go to payment.", Toast.LENGTH_SHORT).show()
                binding.btnPay.isEnabled    = true
                binding.btnReport.isEnabled = true
                binding.btnRate.isEnabled   = true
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

        // Report button — Step 8
        binding.btnReport.setOnClickListener {
            Toast.makeText(this,
                "Spray Report coming in Step 8!", Toast.LENGTH_SHORT).show()
        }

        // Rate button — Step 8
        binding.btnRate.setOnClickListener {
            Toast.makeText(this,
                "Rating coming in Step 8!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateStatus(step: Int) {
        binding.tvCurrentStatus.text = "Status: ${statusSteps[step]}"

        // Update step indicators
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

        // Update status message
        binding.tvStatusMessage.text = when (statusSteps[step]) {
            "REQUESTED"   -> "⏳ Waiting for operator to confirm..."
            "CONFIRMED"   -> "✅ Operator confirmed your booking!"
            "ON THE WAY"  -> "🚗 Operator is on the way to your field"
            "IN PROGRESS" -> "🚁 Spraying is in progress..."
            "COMPLETED"   -> "🎉 Spraying completed successfully!"
            else          -> ""
        }
    }
}