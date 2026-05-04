package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.farmer.databinding.ActivityDspListBinding
import com.google.firebase.firestore.FirebaseFirestore

class DspListActivity : BaseActivity() {

    private lateinit var binding: ActivityDspListBinding

    // Farm details passed from My Farms
    private var farmId   = ""
    private var farmName = ""
    private var acres    = ""
    private var cropType = ""

    private val dspList = listOf(
        DspItem("1", "Raju Drone Services",   "Raju Kumar",   4.8f, 120, "DJI Agras T30", 400.0),
        DspItem("2", "Telangana AgroFlyers",  "Suresh Reddy", 4.5f,  85, "DJI Agras T10", 350.0),
        DspItem("3", "Green Field Drones",    "Venkat Rao",   4.2f,  60, "Assembled 10L", 300.0),
        DspItem("4", "KisanSpray Solutions",  "Mahesh Babu",  4.9f, 200, "DJI Agras T40", 450.0),
        DspItem("5", "AgroWings Hyderabad",   "Ramesh Naik",  4.0f,  45, "Assembled 16L", 320.0)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDspListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // ✅ Get farm details from intent
        farmId   = intent.getStringExtra("farmId")   ?: ""
        farmName = intent.getStringExtra("farmName") ?: ""
        acres    = intent.getStringExtra("acres")    ?: ""
        cropType = intent.getStringExtra("cropType") ?: ""

        val adapter = DspAdapter(dspList) { dsp ->
            // Pass farm details to BookingActivity
            val intent = Intent(this, BookingActivity::class.java)
            intent.putExtra("dspId",    dsp.id)
            intent.putExtra("dspName",  dsp.name)
            intent.putExtra("rate",     dsp.ratePerAcre)

            // ✅ Pass farm details
            intent.putExtra("farmId",   farmId)
            intent.putExtra("farmName", farmName)
            intent.putExtra("acres",    acres)
            intent.putExtra("cropType", cropType)

            startActivity(intent)
        }

        binding.rvDsps.adapter       = adapter
        binding.rvDsps.layoutManager = LinearLayoutManager(this)
    }
}