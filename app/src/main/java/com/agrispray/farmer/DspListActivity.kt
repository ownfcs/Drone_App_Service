package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityDspListBinding

class DspListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDspListBinding

    // Dummy DSP data — real data from Firebase comes in Step 9
    private val dspList = listOf(
        DspItem("1", "Raju Drone Services",    "Raju Kumar",  4.8f, 120, "DJI Agras T30", 400.0),
        DspItem("2", "Telangana AgroFlyers",   "Suresh Reddy",4.5f,  85, "DJI Agras T10", 350.0),
        DspItem("3", "Green Field Drones",     "Venkat Rao",  4.2f,  60, " Assembled 10L",  300.0),
        DspItem("4", "KisanSpray Solutions",   "Mahesh Babu", 4.9f, 200, "DJI Agras T40", 450.0),
        DspItem("5", "AgroWings Hyderabad",    "Ramesh Naik", 4.0f,  45, " Assembled 16L",  320.0)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDspListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Set up adapter
        val adapter = DspAdapter(dspList) { dsp ->
            // On Book click → go to Booking screen
            val intent = Intent(this, BookingActivity::class.java)
            intent.putExtra("dspId",   dsp.id)
            intent.putExtra("dspName", dsp.name)
            intent.putExtra("rate",    dsp.ratePerAcre)
            startActivity(intent)
        }
        binding.rvDsps.adapter = adapter
        binding.rvDsps.layoutManager =
            androidx.recyclerview.widget.LinearLayoutManager(this)
    }
}

// Data class for DSP
data class DspItem(
    val id: String,
    val name: String,
    val ownerName: String,
    val rating: Float,
    val totalJobs: Int,
    val droneModel: String,
    val ratePerAcre: Double
)