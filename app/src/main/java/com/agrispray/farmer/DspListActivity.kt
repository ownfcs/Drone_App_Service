package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.farmer.databinding.ActivityDspListBinding
import com.google.firebase.firestore.FirebaseFirestore

class DspListActivity : BaseActivity() {

    private lateinit var binding: ActivityDspListBinding
    private lateinit var db: FirebaseFirestore

    // Farm details passed from My Farms
    private var farmId   = ""
    private var farmName = ""
    private var acres    = ""
    private var cropType = ""

    private val dspList = mutableListOf<DspItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDspListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        binding.btnBack.setOnClickListener { finish() }

        // Get farm details from intent
        farmId   = intent.getStringExtra("farmId")   ?: ""
        farmName = intent.getStringExtra("farmName") ?: ""
        acres    = intent.getStringExtra("acres")    ?: ""
        cropType = intent.getStringExtra("cropType") ?: ""

        android.util.Log.d("DSP_LIST",
            "Loading DSPs for farm: $farmName")

        // ← ADD THIS LINE HERE
        setupSampleDsps()

        // ← AND THIS LINE HERE
        loadDspsFromFirestore()
    }

    // ← ADD THIS ENTIRE FUNCTION HERE
    private fun setupSampleDsps() {
        val dsps = listOf(
            mapOf(
                "dspName" to "Raju Drone Services",
                "ownerName" to "Raju Kumar",
                "rating" to 4.8,
                "jobsCompleted" to 120,
                "droneModel" to "DJI Agras T30",
                "ratePerAcre" to 400.0
            ),
            mapOf(
                "dspName" to "Telangana AgroFlyers",
                "ownerName" to "Suresh Reddy",
                "rating" to 4.5,
                "jobsCompleted" to 85,
                "droneModel" to "DJI Agras T10",
                "ratePerAcre" to 350.0
            ),
            mapOf(
                "dspName" to "Green Field Drones",
                "ownerName" to "Venkat Rao",
                "rating" to 4.2,
                "jobsCompleted" to 60,
                "droneModel" to "Assembled 10L",
                "ratePerAcre" to 300.0
            ),
            mapOf(
                "dspName" to "KisanSpray Solutions",
            "ownerName" to "Mahesh Babu",
            "rating" to 4.9,
            "jobsCompleted" to 200,
            "droneModel" to "DJI Agras T40",
            "ratePerAcre" to 450.0
        ),
            mapOf(
                "dspName" to "AgroWings Hyderabad",
            "ownerName" to "Ramesh Naik",
            "rating" to 4.0,
            "jobsCompleted" to 45,
            "droneModel" to "Assembled 16L",
            "ratePerAcre" to 320.0
        )
        )

        for ((index, dspData) in dsps.withIndex()) {
            db.collection("dsps")
                .document("dsp_$index")
                .set(dspData, com.google.firebase.firestore.SetOptions.merge())
        }
    }

    // ← EXISTING FUNCTION (keep as is)
    private fun loadDspsFromFirestore() {
        binding.progressDsps.visibility = View.VISIBLE
        binding.rvDsps.visibility       = View.GONE

        db.collection("dsps")
            .get()
            .addOnSuccessListener { snapshot ->
                binding.progressDsps.visibility = View.GONE
                dspList.clear()

                android.util.Log.d("DSP_LIST",
                    "Found ${snapshot.documents.size} DSPs")

                for (doc in snapshot.documents) {
                    val dspId = doc.id

                    val dspName = doc.getString("dspName")
                        ?: doc.getString("name")
                        ?: doc.getString("operatorName")
                        ?: "Unknown"

                    val ownerName = doc.getString("ownerName")
                        ?: doc.getString("owner")
                        ?: doc.getString("operatorName")
                        ?: "Unknown"

                    val rating = (doc.getDouble("rating") ?: 4.0).toFloat()
                    val jobsDone = doc.getLong("jobsCompleted")?.toInt()
                        ?: doc.getLong("totalJobs")?.toInt()
                        ?: 0
                    val droneModel = doc.getString("droneModel")
                        ?: doc.getString("drone")
                        ?: "Standard"
                    val ratePerAcre = doc.getDouble("ratePerAcre")
                        ?: doc.getDouble("rate")
                        ?: 300.0

                    android.util.Log.d("DSP_LIST",
                        "ID: $dspId | Name: $dspName | Owner: $ownerName")

                    dspList.add(
                        DspItem(
                            id            = dspId,
                            name          = dspName,
                            ownerName     = ownerName,
                            rating        = rating,
                            jobsCompleted = jobsDone,
                            droneModel    = droneModel,
                            ratePerAcre   = ratePerAcre
                        )
                    )
                }

                setupAdapter()

                if (dspList.isEmpty()) {
                    binding.tvNoDsps.visibility = View.VISIBLE
                    binding.rvDsps.visibility   = View.GONE
                } else {
                    binding.tvNoDsps.visibility = View.GONE
                    binding.rvDsps.visibility   = View.VISIBLE
                }
            }
            .addOnFailureListener { e ->
                binding.progressDsps.visibility = View.GONE
                android.util.Log.e("DSP_LIST",
                    "Error: ${e.message}")
            }
    }

    // ← EXISTING FUNCTION (keep as is)
    private fun setupAdapter() {
        val adapter = DspAdapter(dspList) { dsp ->
            android.util.Log.d("DSP_SELECT",
                "Selected DSP: ${dsp.id} - ${dsp.name}")

            val intent = Intent(this, BookingActivity::class.java)
            intent.putExtra("dspId",    dsp.id)
            intent.putExtra("dspName",  dsp.name)
            intent.putExtra("rate",     dsp.ratePerAcre)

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