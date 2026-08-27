package com.agrispray.farmer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.agrispray.farmer.databinding.ActivityTrackingBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REFRESH_INTERVAL_MS = 5000L

class TrackingActivity : BaseActivity() {

    private lateinit var binding: ActivityTrackingBinding
    private var bookingId = ""
    private var operatorPhone = ""
    private var currentBooking: Booking? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrackingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bookingId = intent.getStringExtra("bookingId") ?: ""

        binding.btnBack.setOnClickListener { finish() }
        
        // ← NEW: Contact buttons
        binding.btnCallOperator.setOnClickListener { callOperator() }
        binding.btnMessageOperator.setOnClickListener { messageOperator() }
        
        binding.btnPayNow.setOnClickListener { openPayment() }
        binding.btnViewReport.setOnClickListener { checkPaymentBeforeViewingReport() }
        binding.btnRateService.setOnClickListener { rateService() }

        startTrackingBooking()
    }

    // Polls while this screen is actually on-screen (RESUMED) so status
    // changes made from the DSP side (accept, on-the-way, etc.) show up
    // without the farmer having to leave and come back to this page.
    private fun startTrackingBooking() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    refreshBooking()
                    delay(REFRESH_INTERVAL_MS)
                }
            }
        }
    }

    private suspend fun refreshBooking() {
        if (currentBooking == null) {
            binding.progressTracking.visibility = View.VISIBLE
        }

        try {
            val response = RetrofitClient.api.getBookingDetails(bookingId)
            binding.progressTracking.visibility = View.GONE

            if (response.isSuccessful) {
                val booking = response.body()
                if (booking != null) {
                    currentBooking = booking
                    displayBookingDetails(booking)

                    // Only fetch operator details once
                    if (operatorPhone.isEmpty()) {
                        fetchOperatorDetails(booking.dspId ?: "")
                    }
                }
            }
        } catch (e: Exception) {
            binding.progressTracking.visibility = View.GONE
            android.util.Log.e("TRACKING", "Error loading booking details: ${e.message}")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    private fun displayBookingDetails(booking: Booking) {
        binding.tvOperatorName.text = "${getString(R.string.operator_label)}${booking.dspName}"
        binding.tvCropType.text = "${getString(R.string.crop_label)}${booking.cropType}"
        binding.tvAcres.text = "${getString(R.string.acres_label)}${booking.acres}"
        binding.tvEstimate.text = "${getString(R.string.est_cost_label)}${"%.0f".format(booking.estimate)}"
        binding.tvDate.text = "${getString(R.string.date_label)}${booking.bookingDate}"

        val statusSteps = listOf("REQUESTED", "CONFIRMED", "ON THE WAY", "IN PROGRESS", "COMPLETED")
        val currentIndex = statusSteps.indexOf(booking.status)
        val stepViews = listOf(binding.step1, binding.step2, binding.step3, binding.step4, binding.step5)

        stepViews.forEachIndexed { index, view ->
            if (index <= currentIndex && booking.status != "CANCELLED") {
                view.setBackgroundColor(resources.getColor(R.color.green_primary, null))
            } else {
                view.setBackgroundColor(resources.getColor(android.R.color.darker_gray, null))
            }
        }

        val statusText = when (booking.status) {
            "REQUESTED" -> getString(R.string.status_requested)
            "CONFIRMED" -> getString(R.string.status_confirmed)
            "ON THE WAY" -> getString(R.string.status_on_way)
            "IN PROGRESS" -> getString(R.string.status_in_progress)
            "COMPLETED" -> getString(R.string.status_completed)
            "CANCELLED" -> "CANCELLED"
            else -> booking.status
        }
        binding.tvStatus.text = "${getString(R.string.status_label)}$statusText"
        binding.tvStatus.setTextColor(resources.getColor(R.color.green_primary, null))

        binding.tvStatusMessage.text = when (booking.status) {
            "REQUESTED" -> "⏳ ${getString(R.string.msg_waiting)}"
            "CONFIRMED" -> "✅ ${getString(R.string.msg_confirmed)}"
            "ON THE WAY" -> "🚗 ${getString(R.string.msg_on_way)}"
            "IN PROGRESS" -> "🚁 ${getString(R.string.msg_in_progress)}"
            "COMPLETED" -> "🎉 ${getString(R.string.msg_completed)}"
            "CANCELLED" -> "❌ Booking was cancelled"
            else -> booking.status
        }

        // Action Buttons - Always visible as per first screenshot, enabled based on status
        binding.btnPayNow.visibility = View.VISIBLE
        binding.btnViewReport.visibility = View.VISIBLE
        binding.btnRateService.visibility = View.VISIBLE

        if (booking.paymentStatus == "PAID") {
            binding.btnPayNow.isEnabled = false
            binding.btnPayNow.alpha = 0.5f
            binding.btnViewReport.isEnabled = true
            binding.btnViewReport.alpha = 1.0f
            binding.btnRateService.isEnabled = true
            binding.btnRateService.alpha = 1.0f
        } else if (booking.status == "COMPLETED") {
            binding.btnPayNow.isEnabled = true
            binding.btnPayNow.alpha = 1.0f
            binding.btnViewReport.isEnabled = false
            binding.btnViewReport.alpha = 0.5f
            binding.btnRateService.isEnabled = false
            binding.btnRateService.alpha = 0.5f
        } else {
            binding.btnPayNow.isEnabled = false
            binding.btnPayNow.alpha = 0.5f
            binding.btnViewReport.isEnabled = false
            binding.btnViewReport.alpha = 0.5f
            binding.btnRateService.isEnabled = false
            binding.btnRateService.alpha = 0.5f
        }
    }

    // ← NEW FUNCTION
    private fun fetchOperatorDetails(dspId: String) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getDspDetails(dspId)
                if (response.isSuccessful) {
                    val dsp = response.body()
                    if (dsp != null) {
                        val operatorName = dsp.dspName ?: "Operator"
                        val phone = dsp.phone ?: ""
                        
                        binding.tvOperatorNameContact.text = operatorName
                        binding.tvOperatorPhone.text = phone
                        operatorPhone = phone
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("OPERATOR_CONTACT", "Error fetching operator: ${e.message}")
            }
        }
    }

    // ← NEW FUNCTION
    private fun callOperator() {
        if (operatorPhone.isEmpty()) {
            Toast.makeText(this,
                "Operator phone number not available",
                Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$operatorPhone")
        }
        startActivity(intent)
    }

    // ← NEW FUNCTION
    private fun messageOperator() {
        if (operatorPhone.isEmpty()) {
            Toast.makeText(this,
                "Operator phone number not available",
                Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("sms:$operatorPhone")
            putExtra("sms_body", 
                "Hi, I have a booking for spray. Can you provide more details?")
        }
        startActivity(intent)
    }

    private fun openPayment() {
        val intent = Intent(this, PaymentActivity::class.java)
        intent.putExtra("bookingId", bookingId)
        currentBooking?.let {
            intent.putExtra("dspName",  it.dspName)
            intent.putExtra("estimate", it.estimate)
            intent.putExtra("crop",     it.cropType)
            intent.putExtra("acres",    it.acres)
        }
        startActivity(intent)
    }

    private fun checkPaymentBeforeViewingReport() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getBookingDetails(bookingId)
                if (response.isSuccessful) {
                    val paymentStatus = response.body()?.paymentStatus ?: "PENDING"
                    if (paymentStatus == "PAID") {
                        val intent = Intent(this@TrackingActivity, SprayReportActivity::class.java)
                        intent.putExtra("bookingId", bookingId)
                        startActivity(intent)
                    } else {
                        Toast.makeText(this@TrackingActivity, getString(R.string.complete_payment_view_report), Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this@TrackingActivity, getString(R.string.error_checking_payment, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun rateService() {
        val intent = Intent(this, RatingActivity::class.java)
        intent.putExtra("bookingId", bookingId)
        intent.putExtra("dspId", currentBooking?.dspId)
        startActivity(intent)
    }
}