package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivitySprayReportBinding
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class SprayReportActivity : BaseActivity() {

    private lateinit var binding: ActivitySprayReportBinding
    private lateinit var db: FirebaseFirestore
    private var bookingId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySprayReportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db        = FirebaseFirestore.getInstance()
        bookingId = intent.getStringExtra("bookingId") ?: ""

        binding.btnBack.setOnClickListener { finish() }

        binding.btnRateService.setOnClickListener {
            val intent = Intent(this, RatingActivity::class.java)
            intent.putExtra("bookingId", bookingId)
            startActivity(intent)
        }

        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }

        if (bookingId.isEmpty()) {
            Toast.makeText(this,
                "Booking ID missing", Toast.LENGTH_SHORT).show()
            finish()
            return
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

                if (doc == null || !doc.exists()) {
                    Toast.makeText(this,
                        "Report not found",
                        Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                // ── Real booking values ───────────────────────
                val dspName    = doc.getString("dspName")    ?: "—"
                val farmerName = doc.getString("farmerName") ?: "—"
                val farmName   = doc.getString("farmName")   ?: "—"
                val cropType   = doc.getString("cropType")   ?: "—"
                val acres      = doc.getString("acres")      ?: "—"
                val chemical   = doc.getString("chemical")   ?: "—"
                val date       = doc.getString("date")       ?: "—"
                val timeSlot   = doc.getString("timeSlot")   ?: "—"
                val estimate   = doc.getDouble("estimate")   ?: 0.0
                val status     = doc.getString("status")     ?: "—"
                val village    = doc.getString("village")    ?: ""
                val district   = doc.getString("district")   ?: ""
                val state      = doc.getString("state")      ?: ""
                val photoUrl   = doc.getString("latestPhotoUrl") ?: ""

                // ── Fill fields (value only — no label prefix) ─
                binding.tvReportDspName.text  = "🚁 Operator: $dspName"
                binding.tvReportFarmer.text   = "👤 Farmer: $farmerName"
                binding.tvReportFarmName.text = "🌾 Farm: $farmName"
                    if (farmName.isNotEmpty() && farmName != "—")
                        "🌾 Farm: $farmName" else ""
                binding.tvReportLocation.text =
                    "📍 $village, $district, $state"
                        .replace(", ,", ",")
                        .trim(',', ' ')

                // ── Value only — label is in XML ──────────────
                binding.tvReportCrop.text     = cropType
                binding.tvReportAcres.text    = "$acres acres"
                binding.tvReportChemical.text = chemical
                binding.tvReportDate.text     = date
                binding.tvReportTime.text     = timeSlot
                binding.tvReportAmount.text   =
                    "₹${"%.0f".format(estimate)}"
                binding.tvReportStatus.text   = "✅ $status"

                // ── Weather during spray ──────────────────────
                val weatherNote = getWeatherNote(timeSlot)
                binding.tvReportWeather.text  = weatherNote

                // ── Recommendation ────────────────────────────
                binding.tvRecommendation.text =
                    generateRecommendation(
                        crop     = cropType,
                        chemical = chemical,
                        acres    = acres,
                        timeSlot = timeSlot,
                        status   = status
                    )

                // ── Photo ─────────────────────────────────────
                if (photoUrl.isNotEmpty()) {
                    binding.ivSprayPhoto.visibility  = View.VISIBLE
                    binding.tvPhotoLabel.visibility  = View.VISIBLE
                    com.bumptech.glide.Glide.with(this)
                        .load(photoUrl)
                        .placeholder(android.R.drawable.ic_menu_camera)
                        .centerCrop()
                        .into(binding.ivSprayPhoto)
                } else {
                    binding.ivSprayPhoto.visibility  = View.GONE
                    binding.tvPhotoLabel.visibility  = View.GONE
                }
            }
            .addOnFailureListener { e ->
                binding.progressReport.visibility = View.GONE
                Toast.makeText(this,
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }

    // ── Weather note based on time slot ──────────────────────
    private fun getWeatherNote(timeSlot: String): String {
        return when {
            timeSlot.contains("6:00 AM") ||
                    timeSlot.contains("8:00 AM") ->
                "🌅 Early morning — Cool & calm winds. Ideal spray conditions."

            timeSlot.contains("10:00 AM") ||
                    timeSlot.contains("12:00 PM") ->
                "☀️ Late morning — Moderate temperature. Good conditions."

            timeSlot.contains("4:00 PM") ||
                    timeSlot.contains("6:00 PM") ->
                "🌇 Evening — Reduced wind & heat. Suitable for spraying."

            else -> "🌤️ Weather conditions were monitored during spray."
        }
    }

    // ── Smart recommendation based on crop + chemical ────────
    private fun generateRecommendation(
        crop    : String,
        chemical: String,
        acres   : String,
        timeSlot: String,
        status  : String
    ): String {
        if (status != "COMPLETED") {
            return "ℹ️ Report will be finalized once spray is completed."
        }

        val sb = StringBuilder()

        // Coverage
        //sb.append("✅ Uniform coverage achieved across $acres acres.\n\n")

        // Crop specific advice
        val cropAdvice = when {
            crop.contains("Rice",     ignoreCase = true) ->
                "🌾 Rice: Monitor for blast and brown spot within 7 days. " +
                        "Next spray recommended after 14 days if symptoms persist."

            crop.contains("Cotton",   ignoreCase = true) ->
                "🌿 Cotton: Check for bollworm activity after 5 days. " +
                        "Ensure chemical penetration into boll clusters."

            crop.contains("Wheat",    ignoreCase = true) ->
                "🌾 Wheat: Watch for rust symptoms. " +
                        "Next treatment recommended after 10-14 days."

            crop.contains("Chilli",   ignoreCase = true) ||
                    crop.contains("Chili",    ignoreCase = true) ->
                "🌶️ Chilli: Monitor for thrips and mites after 5 days. " +
                        "Ensure coverage on undersides of leaves."

            crop.contains("Sugarcane", ignoreCase = true) ->
                "🎋 Sugarcane: Check internode borer activity. " +
                        "Repeat application after 21 days if needed."

            crop.contains("Onion",    ignoreCase = true) ->
                "🧅 Onion: Watch for thrips infestation after 7 days. " +
                        "Ensure coverage on leaf blades."

            crop.contains("Groundnut", ignoreCase = true) ->
                "🥜 Groundnut: Monitor for leaf spot. " +
                        "Next spray after 14 days."

            crop.contains("Maize",    ignoreCase = true) ->
                "🌽 Maize: Check for fall armyworm. " +
                        "Apply again after 10 days if infestation continues."

            crop.contains("Soybean",  ignoreCase = true) ->
                "🫘 Soybean: Monitor pod borers. " +
                        "Spray effectiveness expected for 10-12 days."

            else ->
                "🌱 Monitor crop health regularly after spray. " +
                        "Consult agronomist if issues persist."
        }
        sb.append(cropAdvice)
        sb.append("\n\n")

        // Time slot advice
        val timeAdvice = when {
            timeSlot.contains("6:00 AM") ||
                    timeSlot.contains("8:00 AM") ->
                "⏰ Early morning spray ensures maximum chemical absorption " +
                        "before afternoon heat."

            timeSlot.contains("4:00 PM") ||
                    timeSlot.contains("6:00 PM") ->
                "⏰ Evening spray minimizes evaporation loss. " +
                        "Dew formation may enhance absorption."

            else ->
                "⏰ Spray conducted during suitable weather window."
        }
        sb.append(timeAdvice)
        sb.append("\n\n")

        // General advice
        sb.append(
            "⚠️ Do not irrigate within 24 hours of spraying. " +
                    "Keep children and animals away from field for 48 hours."
        )

        return sb.toString()
    }
}