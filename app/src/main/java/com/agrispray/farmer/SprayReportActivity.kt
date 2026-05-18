package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivitySprayReportBinding
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SprayReportActivity : BaseActivity() {

    private lateinit var binding: ActivitySprayReportBinding
    private lateinit var db: FirebaseFirestore
    private var bookingId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySprayReportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        bookingId = intent.getStringExtra("bookingId") ?: ""

        binding.btnBack.setOnClickListener { finish() }
        binding.btnDownloadReport.setOnClickListener { downloadReport() }
        binding.btnShareReport.setOnClickListener { shareReport() }
        binding.btnRateService.setOnClickListener { rateService() }
        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }

        loadSprayReport()
    }

    private fun loadSprayReport() {
        binding.progressReport.visibility = View.VISIBLE

        db.collection("bookings")
            .document(bookingId)
            .get()
            .addOnSuccessListener { doc ->
                binding.progressReport.visibility = View.GONE

                if (doc.exists()) {
                    val booking = doc.toObject(Booking::class.java)
                        ?: return@addOnSuccessListener

                    displayReportDetails(booking)
                }
            }
            .addOnFailureListener { e ->
                binding.progressReport.visibility = View.GONE
                Toast.makeText(this,
                    "Error loading report: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }

    private fun displayReportDetails(booking: Booking) {
        // Operator info
        binding.tvReportDspName.text = "🚁 ${booking.dspName}"
        binding.tvReportFarmer.text = "👨‍🌾 Farmer"
        binding.tvReportFarmName.text = "🌾 ${booking.farmName}"
        binding.tvReportLocation.text = "📍 Village, Mandal, District"

        // Report details
        binding.tvReportCrop.text = booking.cropType
        binding.tvReportAcres.text = "${booking.acres} acres"
        binding.tvReportChemical.text = booking.chemical.ifEmpty { "N/A" }
        binding.tvReportDate.text = booking.date
        binding.tvReportTime.text = "09:00 AM - 02:00 PM"
        binding.tvReportWeather.text = "☀️ Sunny, 28°C"
        binding.tvReportAmount.text = "₹${"%.0f".format(booking.estimate)}"
        binding.tvReportStatus.text = "✅ ${booking.status}"

        // Load photo from DSP if available
        if (booking.photoUrl.isNotEmpty()) {
            binding.ivSprayPhoto.visibility = View.VISIBLE
            binding.tvPhotoLabel.visibility = View.VISIBLE

            Glide.with(this)
                .load(booking.photoUrl)
                .centerCrop()
                .into(binding.ivSprayPhoto)
        } else {
            binding.ivSprayPhoto.visibility = View.GONE
            binding.tvPhotoLabel.visibility = View.GONE
        }

        // Crop-specific recommendations
        val recommendation = when (booking.cropType.toLowerCase(Locale.getDefault())) {
            "rice" -> "✅ Spray was successful. Water your fields within 24 hours for best results. Avoid entry to fields for 48 hours."
            "cotton" -> "✅ Cotton spray completed successfully. Avoid irrigation for 48 hours. Monitor pest activity for 7 days."
            "wheat" -> "✅ Wheat spray done. Monitor for pest activity for 5-7 days. Apply second round if needed after 15 days."
            "maize" -> "✅ Maize field sprayed. Keep away from cattle and livestock for 24 hours. Water after 2 days."
            "sugarcane" -> "✅ Sugarcane spray completed. Avoid grazing animals for 48 hours. Water adequately after 3 days."
            else -> "✅ Spray completed successfully. Follow recommended post-spray guidelines for optimal results."
        }
        binding.tvRecommendation.text = recommendation
    }

    private fun downloadReport() {
        binding.btnDownloadReport.isEnabled = false
        binding.btnDownloadReport.text = "Generating..."

        db.collection("bookings")
            .document(bookingId)
            .get()
            .addOnSuccessListener { doc ->
                val booking = doc.toObject(Booking::class.java)
                    ?: return@addOnSuccessListener

                generateAndDownloadReport(booking)
            }
            .addOnFailureListener { e ->
                binding.btnDownloadReport.isEnabled = true
                binding.btnDownloadReport.text = "📥 Download Report"
                Toast.makeText(this,
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }
    // ← NEW FUNCTION
    private fun shareReport() {
        db.collection("bookings")
            .document(bookingId)
            .get()
            .addOnSuccessListener { doc ->
                val booking = doc.toObject(Booking::class.java)
                    ?: return@addOnSuccessListener

                generateAndShareReport(booking)
            }
            .addOnFailureListener { e ->
                Toast.makeText(this,
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }

    // ← NEW FUNCTION
    private fun generateAndShareReport(booking: Booking) {
        try {
            val reportContent = """
            ╔═══════════════════════════════════════════════════════╗
            ║      🐝 AGRISPRAY SPRAY REPORT - SUPERBEE            ║
            ║         Vizianagaram, Andhra Pradesh                 ║
            ╚═══════════════════════════════════════════════════════╝
            
            ═══════════════════════════════════════════════════════
            📋 FARM & LOCATION DETAILS
            ═══════════════════════════════════════════════════════
            Farm Name:           ${booking.farmName}
            Crop Type:           ${booking.cropType}
            Area Sprayed:        ${booking.acres} acres
            
            ═══════════════════════════════════════════════════════
            🚁 SPRAY OPERATION DETAILS
            ═══════════════════════════════════════════════════════
            Operator Name:       ${booking.dspName}
            Date of Spray:       ${booking.date}
            Chemical Used:       ${booking.chemical.ifEmpty { "N/A" }}
            
            ═══════════════════════════════════════════════════════
            💰 PAYMENT & STATUS
            ═══════════════════════════════════════════════════════
            Amount Paid:         ₹${"%.0f".format(booking.estimate)}
            Payment Status:      ✅ PAID
            Booking Status:      ${booking.status}
            
            ═══════════════════════════════════════════════════════
            💡 POST-SPRAY RECOMMENDATIONS
            ═══════════════════════════════════════════════════════
            ✅ Water your fields within 24 hours
            ✅ Keep cattle away for 48 hours
            ✅ Monitor pest activity for 5-7 days
            
            Generated: ${SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
                .format(Date())}
            
            🐝 Powered by Superbee Aeronautics Pvt. Ltd.
            ═══════════════════════════════════════════════════════
        """.trimIndent()

            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, reportContent)
                putExtra(Intent.EXTRA_SUBJECT, "Spray Report - ${booking.farmName}")
                type = "text/plain"
            }

            startActivity(
                Intent.createChooser(
                    shareIntent,
                    "Share Spray Report via"
                )
            )

        } catch (e: Exception) {
            Toast.makeText(this,
                "Error: ${e.message}",
                Toast.LENGTH_SHORT).show()
        }
    }
    private fun generateAndDownloadReport(booking: Booking) {
        try {
            val reportContent = """
                ╔═══════════════════════════════════════════════════════╗
                ║      🐝 AGRISPRAY SPRAY REPORT - SUPERBEE            ║
                ║         Vizianagaram, Andhra Pradesh                 ║
                ╚═══════════════════════════════════════════════════════╝
                
                ═══════════════════════════════════════════════════════
                📋 FARM & LOCATION DETAILS
                ═══════════════════════════════════════════════════════
                Farm Name:           ${booking.farmName}
                Crop Type:           ${booking.cropType}
                Area Sprayed:        ${booking.acres} acres
                Location:            Village, Mandal, District
                Farmer Contact:      [Phone Number]
                
                ═══════════════════════════════════════════════════════
                🚁 SPRAY OPERATION DETAILS
                ═══════════════════════════════════════════════════════
                Operator Name:       ${booking.dspName}
                Drone Model:         [Drone Model]
                Date of Spray:       ${booking.date}
                Time of Spray:       09:00 AM - 02:00 PM
                Chemical Used:       ${booking.chemical.ifEmpty { "N/A" }}
                Quantity Applied:    [X Liters]
                Weather Condition:   ☀️ Sunny, 28°C
                Wind Speed:          Calm (< 5 km/h)
                Visibility:          Clear
                
                ═══════════════════════════════════════════════════════
                💰 PAYMENT & STATUS
                ═══════════════════════════════════════════════════════
                Amount Paid:         ₹${"%.0f".format(booking.estimate)}
                Payment Status:      ✅ PAID
                Payment Method:      ${booking.paymentMethod.ifEmpty { "Not specified" }}
                Booking Status:      ${booking.status}
                
                ═══════════════════════════════════════════════════════
                💡 POST-SPRAY RECOMMENDATIONS
                ═══════════════════════════════════════════════════════
                ✅ Water your fields within 24 hours for best results.
                ✅ Keep cattle away from sprayed area for 48 hours.
                ✅ Monitor pest activity for 5-7 days.
                ✅ Apply second round if needed after 15 days.
                ✅ Keep records of spray for future reference.
                
                ═══════════════════════════════════════════════════════
                📸 OPERATOR NOTES
                ═══════════════════════════════════════════════════════
                • Spray coverage: 100%
                • No adverse weather during operation
                • All safety protocols followed
                • Photo evidence attached
                • Drone battery: Optimal
                
                ═══════════════════════════════════════════════════════
                Generated: ${SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
                .format(Date())}
                Report ID: ${bookingId}
                Booking Date: ${booking.date}
                
                🐝 Powered by Superbee Aeronautics Pvt. Ltd.
                Vizianagaram, Andhra Pradesh, India
                ═══════════════════════════════════════════════════════
            """.trimIndent()

            // Save to Downloads folder
            val downloadsDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS
            )

            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }

            val fileName = "SprayReport_${booking.farmName.replace(" ", "_")}_${System.currentTimeMillis()}.txt"
            val file = java.io.File(downloadsDir, fileName)

            file.writeText(reportContent)

            android.util.Log.d("REPORT_DOWNLOAD",
                "Report saved: ${file.absolutePath}")

            Toast.makeText(this,
                "✅ Report downloaded!\nLocation: Downloads/${file.name}",
                Toast.LENGTH_LONG).show()

            binding.btnDownloadReport.isEnabled = true
            binding.btnDownloadReport.text = "📥 Download Report"

        } catch (e: Exception) {
            binding.btnDownloadReport.isEnabled = true
            binding.btnDownloadReport.text = "📥 Download Report"

            android.util.Log.e("REPORT_ERROR", "Error: ${e.message}")

            Toast.makeText(this,
                "Error generating report: ${e.message}",
                Toast.LENGTH_SHORT).show()
        }
    }

    private fun rateService() {
        val intent = Intent(this, RatingActivity::class.java)
        intent.putExtra("bookingId", bookingId)
        startActivity(intent)
    }
}