package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.farmer.databinding.ActivityDspListBinding
import com.google.firebase.firestore.FirebaseFirestore

class DspListActivity : BaseActivity() {

    private lateinit var binding: ActivityDspListBinding
    private lateinit var db: FirebaseFirestore

    private var farmId   = ""
    private var farmName = ""
    private var acres    = ""
    private var cropType = ""

    private val allDspList = mutableListOf<DspItem>()
    private var dspAdapter: DspAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDspListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        binding.btnBack.setOnClickListener { finish() }

        farmId   = intent.getStringExtra("farmId")   ?: ""
        farmName = intent.getStringExtra("farmName") ?: ""
        acres    = intent.getStringExtra("acres")    ?: ""
        cropType = intent.getStringExtra("cropType") ?: ""

        setupSearch()
        setupSampleDsps()
        loadDspsFromFirestore()
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}
            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                filterDsps(s.toString())
            }
        })
    }

    private fun setupAdapter() {
        if (dspAdapter != null) return

        android.util.Log.d("DSP_ADAPTER",
            "Creating adapter with allDspList (${allDspList.size} items)")

        // ← Create a COPY for the adapter, not the original
        val adapterList = allDspList.toMutableList()

        dspAdapter = DspAdapter(adapterList) { dsp ->
            android.util.Log.d("DSP_CLICK", "Selected DSP: ${dsp.name}")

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

        binding.rvDsps.layoutManager = LinearLayoutManager(this)
        binding.rvDsps.adapter = dspAdapter

        android.util.Log.d("DSP_ADAPTER", "Adapter set to RecyclerView")
    }

    private fun filterDsps(query: String) {
        android.util.Log.d("DSP_FILTER",
            "filterDsps: query='$query', allDspList.size=${allDspList.size}")

        if (query.isEmpty()) {
            // Show all
            if (allDspList.isEmpty()) {
                binding.tvNoDsps.visibility = View.VISIBLE
                binding.rvDsps.visibility   = View.GONE
            } else {
                binding.tvNoDsps.visibility = View.GONE
                binding.rvDsps.visibility   = View.VISIBLE
                dspAdapter?.setDsps(allDspList)
            }
        } else {
            // Filter results
            val filtered = mutableListOf<DspItem>()
            val lowerQuery = query.toLowerCase()

            for (dsp in allDspList) {
                if (dsp.name.toLowerCase().contains(lowerQuery) ||
                    dsp.ownerName.toLowerCase().contains(lowerQuery) ||
                    dsp.droneModel.toLowerCase().contains(lowerQuery)) {
                    filtered.add(dsp)
                }
            }

            android.util.Log.d("DSP_FILTER",
                "Filtered: ${filtered.size} items")

            if (filtered.isEmpty()) {
                binding.tvNoDsps.visibility = View.VISIBLE
                binding.rvDsps.visibility   = View.GONE
            } else {
                binding.tvNoDsps.visibility = View.GONE
                binding.rvDsps.visibility   = View.VISIBLE
                dspAdapter?.setDsps(filtered)
            }
        }
    }

    private fun setupSampleDsps() {
        val realToken = "ds5QZO9WQselmyGTyZ5G8A:APA91bEs-Y6fGa26v87KeLNH_57eR_4rlS3-3L6ixDjm0tcbm4bL2RtOx8ZbM5_q8fokKUw4aFFOZieaOEAGqh_8gvPTpD_jftWXuV9p00J_6"

        val dsps = listOf(
            mapOf(
                "dspName" to "Raju Drone Services",
                "ownerName" to "Raju Kumar",
                "rating" to 4.8,
                "jobsCompleted" to 120,
                "droneModel" to "DJI Agras T30",
                "ratePerAcre" to 400.0,
                "fcmToken" to realToken
            ),
            mapOf(
                "dspName" to "Telangana AgroFlyers",
                "ownerName" to "Suresh Reddy",
                "rating" to 4.5,
                "jobsCompleted" to 85,
                "droneModel" to "DJI Agras T10",
                "ratePerAcre" to 350.0,
                "fcmToken" to realToken
            ),
            mapOf(
                "dspName" to "Green Field Drones",
                "ownerName" to "Venkat Rao",
                "rating" to 4.2,
                "jobsCompleted" to 60,
                "droneModel" to "Assembled 10L",
                "ratePerAcre" to 300.0,
                "fcmToken" to realToken
            ),
            mapOf(
                "dspName" to "AgroWings Hyderabad",
                "ownerName" to "Ramesh Naik",
                "rating" to 4.0,
                "jobsCompleted" to 45,
                "droneModel" to "Assembled 16L",
                "ratePerAcre" to 320.0,
                "fcmToken" to realToken
            )
        )

        for ((index, dspData) in dsps.withIndex()) {
            db.collection("dsps")
                .document("dsp_$index")
                .set(dspData, com.google.firebase.firestore.SetOptions.merge())
        }
    }

    private fun loadDspsFromFirestore() {
        android.util.Log.d("DSP_LOAD", "loadDspsFromFirestore started")

        binding.progressDsps.visibility = View.VISIBLE
        binding.rvDsps.visibility       = View.GONE

        db.collection("dsps")
            .get()
            .addOnSuccessListener { documents ->
                android.util.Log.d("DSP_LOAD",
                    "Got ${documents.size()} documents from Firestore")

                binding.progressDsps.visibility = View.GONE
                allDspList.clear()

                for (doc in documents) {
                    val dspId = doc.id
                    val dspName = doc.getString("dspName") ?: "Unknown"
                    val ownerName = doc.getString("ownerName") ?: "Unknown"
                    val rating = (doc.getDouble("rating") ?: 4.0).toFloat()
                    val jobsDone = doc.getLong("jobsCompleted")?.toInt() ?: 0
                    val droneModel = doc.getString("droneModel") ?: "Standard"
                    val ratePerAcre = doc.getDouble("ratePerAcre") ?: 300.0

                    allDspList.add(
                        DspItem(
                            id = dspId,
                            name = dspName,
                            ownerName = ownerName,
                            rating = rating,
                            jobsCompleted = jobsDone,
                            droneModel = droneModel,
                            ratePerAcre = ratePerAcre
                        )
                    )
                }

                android.util.Log.d("DSP_LOAD",
                    "allDspList now has ${allDspList.size} items")

                setupAdapter()
                filterDsps("")
            }
            .addOnFailureListener { e ->
                android.util.Log.e("DSP_LOAD", "Error: ${e.message}")
                binding.progressDsps.visibility = View.GONE
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}