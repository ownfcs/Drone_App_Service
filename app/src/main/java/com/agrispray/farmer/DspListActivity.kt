package com.agrispray.farmer

import android.content.Intent
import android.location.Location
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch

class DspListActivity : BaseActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var farmId = ""
    private var farmName = ""
    private var acres = ""
    private var cropType = ""

    private var farmerLatitude = 0.0
    private var farmerLongitude = 0.0

    private val allDspList = mutableListOf<DspItem>()
    private val filteredDspList = mutableListOf<DspItem>()
    private var dspAdapter: DspAdapter? = null

    private var currentSearchQuery = ""
    private var currentDistanceFilter = "Nearest"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dsp_list)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        farmId = intent.getStringExtra("farmId") ?: ""
        farmName = intent.getStringExtra("farmName") ?: ""
        acres = intent.getStringExtra("acres") ?: ""
        cropType = intent.getStringExtra("cropType") ?: ""

        findViewById<View>(R.id.btn_back)?.setOnClickListener { finish() }

        setupDistanceFilter()
        setupSearch()
        setupAdapter()

        // Get location first, then load DSPs
        getFarmerLocationAndLoadDsps()
    }

    private fun getFarmerLocationAndLoadDsps() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    loadDspsFromPostgres()
                    return
                }
            }

            fusedLocationClient.lastLocation
                .addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        farmerLatitude = location.latitude
                        farmerLongitude = location.longitude
                    }
                    loadDspsFromPostgres()
                }
                .addOnFailureListener {
                    loadDspsFromPostgres()
                }
        } catch (e: Exception) {
            loadDspsFromPostgres()
        }
    }

    private fun setupDistanceFilter() {
        val options = arrayOf(
            "> " + getString(R.string.filter_nearest),
            getString(R.string.filter_km_5),
            getString(R.string.filter_km_10),
            getString(R.string.filter_km_15),
            getString(R.string.filter_km_20),
            getString(R.string.filter_km_100)
        )
        val spinner = findViewById<Spinner>(R.id.spinner_distance_filter)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                currentDistanceFilter = options[position]
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun setupSearch() {
        findViewById<EditText>(R.id.et_search)?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s.toString()
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupAdapter() {
        dspAdapter = DspAdapter(filteredDspList, { dsp ->
            val intent = Intent(this, BookingActivity::class.java)
            intent.putExtra("dspId", dsp.id)
            intent.putExtra("dspName", dsp.name)
            intent.putExtra("rate", dsp.ratePerAcre)
            intent.putExtra("farmId", farmId)
            intent.putExtra("farmName", farmName)
            intent.putExtra("acres", acres)
            intent.putExtra("cropType", cropType)
            startActivity(intent)
        }, this)

        val rv = findViewById<RecyclerView>(R.id.rv_dsps)
        rv?.layoutManager = LinearLayoutManager(this)
        rv?.adapter = dspAdapter
    }

    private fun applyFilters() {
        val searchLower = currentSearchQuery.toLowerCase()
        val distanceLimit = when (currentDistanceFilter) {
            "< 5 km" -> 5.0
            "< 10 km" -> 10.0
            "< 15 km" -> 15.0
            "< 20 km" -> 20.0
            "< 100 km" -> 100.0
            else -> Double.MAX_VALUE
        }

        val resultList = allDspList.filter { dsp ->
            // Match Search
            val matchesSearch = dsp.name.toLowerCase().contains(searchLower) ||
                    dsp.ownerName.toLowerCase().contains(searchLower) ||
                    dsp.droneModel.toLowerCase().contains(searchLower)

            // Match Distance
            val dspDist = dsp.distance.split(" ")[0].toDoubleOrNull() ?: Double.MAX_VALUE
            val matchesDistance = dspDist <= distanceLimit || currentDistanceFilter == "All"

            matchesSearch && matchesDistance
        }

        filteredDspList.clear()
        filteredDspList.addAll(resultList)
        dspAdapter?.notifyDataSetChanged()

        updateVisibility()
    }

    private fun updateVisibility() {
        val rv = findViewById<RecyclerView>(R.id.rv_dsps)
        val emptyState = findViewById<View>(R.id.tv_no_dsps)
        
        if (filteredDspList.isEmpty()) {
            rv?.visibility = View.GONE
            emptyState?.visibility = View.VISIBLE
        } else {
            rv?.visibility = View.VISIBLE
            emptyState?.visibility = View.GONE
        }
    }

    private fun loadDspsFromPostgres() {
        findViewById<ProgressBar>(R.id.progress_dsps)?.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getNearbyDsps()
                findViewById<ProgressBar>(R.id.progress_dsps)?.visibility = View.GONE
                
                if (response.isSuccessful) {
                    val dsps = response.body() ?: emptyList()
                    allDspList.clear()
                    
                    for (dsp in dsps) {
                        val lat = dsp.latitude ?: 0.0
                        val lng = dsp.longitude ?: 0.0
                        
                        val distStr = if (farmerLatitude != 0.0 && lat != 0.0) {
                            val results = FloatArray(1)
                            Location.distanceBetween(farmerLatitude, farmerLongitude, lat, lng, results)
                            getString(R.string.km_away, "%.1f".format(results[0] / 1000))
                        } else {
                            "N/A"
                        }

                        allDspList.add(DspItem(
                            id = dsp.id,
                            name = dsp.dspName ?: "Unknown",
                            ownerName = dsp.ownerName ?: "",
                            phone = dsp.phone ?: "",
                            rating = dsp.rating ?: 0.0f,
                            jobsCompleted = dsp.jobsCompleted ?: 0,
                            droneModel = dsp.droneModel ?: "",
                            ratePerAcre = dsp.ratePerAcre ?: 0.0,
                            latitude = lat,
                            longitude = lng,
                            distance = distStr
                        ))
                    }
                    
                    // Sort by distance
                    allDspList.sortBy { it.distance.split(" ")[0].toDoubleOrNull() ?: Double.MAX_VALUE }
                    applyFilters()
                }
            } catch (e: Exception) {
                findViewById<ProgressBar>(R.id.progress_dsps)?.visibility = View.GONE
                Toast.makeText(this@DspListActivity, getString(R.string.failed_load_operators, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }
}
