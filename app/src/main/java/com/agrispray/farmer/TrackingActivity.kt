package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityTrackingBinding
import com.google.firebase.firestore.FirebaseFirestore

class TrackingActivity : BaseActivity() {

    private lateinit var binding: ActivityTrackingBinding
    private lateinit var db: FirebaseFirestore
    private var bookingId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrackingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db        = FirebaseFirestore.getInstance()
        bookingId = intent.getStringExtra("bookingId") ?: ""

        val dspName  = intent.getStringExtra("dspName")  ?: ""
        val crop     = intent.getStringExtra("crop")     ?: ""
        val acres    = intent.getStringExtra("acres")    ?: ""
        val date     = intent.getStringExtra("date")     ?: ""
        val estimate = intent.getDoubleExtra("estimate", 0.0)

        binding.tvDspName.text  = "${getString(R.string.operator_label)}$dspName"
        binding.tvCrop.text     = "${getString(R.string.crop_label)}$crop"
        binding.tvAcres.text    = "${getString(R.string.acres_label)}$acres"
        binding.tvDate.text     = "${getString(R.string.date_label)}$date"
        binding.tvEstimate.text = "${getString(R.string.est_cost_label)}${"%.0f".format(estimate)}"

        binding.btnBack.setOnClickListener { finish() }

        // ✅ Real-time listener — updates automatically when DSP changes status
        listenToBookingStatus()

        binding.btnPay.setOnClickListener {
            val intent = Intent(this, PaymentActivity::class.java)
            intent.putExtra("dspName",  dspName)
            intent.putExtra("estimate", estimate)
            startActivity(intent)
        }

        binding.btnReport.setOnClickListener {
            val intent = Intent(this, SprayReportActivity::class.java)
            intent.putExtra("bookingId", bookingId) // ← pass bookingId
            startActivity(intent)
        }

        binding.btnRate.setOnClickListener {
            startActivity(Intent(this, RatingActivity::class.java))
        }

        // Hide simulate button — real status from Firestore now
        binding.btnSimulateNext.visibility = View.GONE
    }

    private fun listenToBookingStatus() {
        if (bookingId.isEmpty()) {
            Toast.makeText(this, "No booking ID!", Toast.LENGTH_LONG).show()
            return
        }

        FirebaseFirestore.getInstance()
            .collection("bookings")
            .document(bookingId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener

                if (snapshot != null && snapshot.exists()) {
                    // Get status
                    val status   = snapshot.getString("status") ?: "REQUESTED"

                    // Get photo URL
                    val photoUrl = snapshot.getString("latestPhotoUrl") ?: ""

                    // Update status UI
                    updateStatusUI(status)

                    // Show photo if available
                    if (photoUrl.isNotEmpty()) {
                        showStatusPhoto(photoUrl, status)
                    }
                }
            }
    }

    private fun listenToPhotos() {
        if (bookingId.isEmpty()) return

        FirebaseFirestore.getInstance()
            .collection("bookings")
            .document(bookingId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener

                val photoUrl = snapshot?.getString("latestPhotoUrl")
                if (!photoUrl.isNullOrEmpty()) {
                    // Show photo section
                    binding.layoutPhoto.visibility = View.VISIBLE
                    // Load image using Glide
                    com.bumptech.glide.Glide.with(this)
                        .load(photoUrl)
                        .placeholder(android.R.drawable.ic_menu_camera)
                        .into(binding.ivStatusPhoto)
                }
            }
    }
    private fun showStatusPhoto(photoUrl: String, status: String) {
        runOnUiThread {
            try {
                binding.layoutPhoto.visibility = View.VISIBLE
                binding.tvPhotoLabel.text =
                    "📸 Photo from operator — $status"

                // Load image using Glide
                com.bumptech.glide.Glide.with(this)
                    .load(photoUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .centerCrop()
                    .into(binding.ivStatusPhoto)

            } catch (e: Exception) {
                // Glide not available — show URL as text
                binding.tvPhotoLabel.text =
                    "📸 Photo available: $photoUrl"
            }
        }
    }
    private fun updateStatusUI(status: String) {
        val statusSteps = listOf(
            "REQUESTED",
            "CONFIRMED",
            "ON THE WAY",
            "IN PROGRESS",
            "COMPLETED"
        )

        val currentIndex = statusSteps.indexOf(status)

        // Update progress bar colors
        val stepViews = listOf(
            binding.step1,
            binding.step2,
            binding.step3,
            binding.step4,
            binding.step5
        )

        stepViews.forEachIndexed { index, view ->
            if (index <= currentIndex) {
                view.setBackgroundColor(
                    resources.getColor(R.color.green_primary, null)
                )
            } else {
                view.setBackgroundColor(
                    resources.getColor(android.R.color.darker_gray, null)
                )
            }
        }

        // Update status text
        val localizedStatus = when (status) {
            "REQUESTED"   -> getString(R.string.status_requested)
            "CONFIRMED"   -> getString(R.string.status_confirmed)
            "ON THE WAY"  -> getString(R.string.status_on_way)
            "IN PROGRESS" -> getString(R.string.status_in_progress)
            "COMPLETED"   -> getString(R.string.status_completed)
            "CANCELLED"   -> "CANCELLED"
            else          -> status
        }

        binding.tvCurrentStatus.text =
            "${getString(R.string.status_label)}$localizedStatus"

        // Update message
        binding.tvStatusMessage.text = when (status) {
            "REQUESTED"   -> "⏳ ${getString(R.string.msg_waiting)}"
            "CONFIRMED"   -> "✅ ${getString(R.string.msg_confirmed)}"
            "ON THE WAY"  -> "🚗 ${getString(R.string.msg_on_way)}"
            "IN PROGRESS" -> "🚁 ${getString(R.string.msg_in_progress)}"
            "COMPLETED"   -> "🎉 ${getString(R.string.msg_completed)}"
            "CANCELLED"   -> "❌ Booking was cancelled"
            else          -> ""
        }

        // Show action buttons when completed
        if (status == "COMPLETED") {
            binding.btnPay.isEnabled    = true
            binding.btnPay.alpha        = 1.0f
            binding.btnReport.isEnabled = true
            binding.btnReport.alpha     = 1.0f
            binding.btnRate.isEnabled   = true
            binding.btnRate.alpha       = 1.0f
        }
    }
}