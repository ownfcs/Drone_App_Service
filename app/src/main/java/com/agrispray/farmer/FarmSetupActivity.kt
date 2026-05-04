package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.farmer.databinding.ActivityFarmSetupBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class FarmSetupActivity : BaseActivity() {

    private lateinit var binding: ActivityFarmSetupBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var farmAdapter: FarmAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFarmSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Fix ScrollView + EditText + RecyclerView conflict
        window.setSoftInputMode(
            android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        )

        // Initialize Firebase
        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        binding.btnBack.setOnClickListener { finish() }

        // Setup crop spinner
        val crops = listOf(
            getString(R.string.crop_select),
            getString(R.string.crop_rice),
            getString(R.string.crop_cotton),
            getString(R.string.crop_wheat),
            getString(R.string.crop_sugarcane),
            getString(R.string.crop_maize),
            getString(R.string.crop_soybean),
            getString(R.string.crop_groundnut),
            getString(R.string.crop_chilli),
            getString(R.string.crop_onion),
            getString(R.string.crop_other)
        )
        val adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, crops
        )
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        binding.spinnerCrop.adapter = adapter

        // Setup RecyclerView
        farmAdapter = FarmAdapter(
            mutableListOf(),
            onDeleteClick = { farm ->
                deleteFarm(farm)
            },
            onFarmClick = { farm ->
                val intent = Intent(this, FarmDetailActivity::class.java)
                intent.putExtra("farmId",       farm.farmId)
                intent.putExtra("farmName",     farm.farmName)
                intent.putExtra("acres",        farm.acres)
                intent.putExtra("village",      farm.village)
                intent.putExtra("surveyNumber", farm.surveyNumber)
                intent.putExtra("cropType",     farm.cropType)
                startActivity(intent)
            },
            onBookSprayClick = { farm ->
                val intent = Intent(this, DspListActivity::class.java)
                intent.putExtra("farmId",    farm.farmId)
                intent.putExtra("farmName",  farm.farmName)
                intent.putExtra("acres",     farm.acres)
                intent.putExtra("cropType",  farm.cropType)
                intent.putExtra("village",   farm.village)
                startActivity(intent)
            }
        )

        binding.rvFarms.layoutManager = LinearLayoutManager(this)
        binding.rvFarms.adapter       = farmAdapter
        binding.rvFarms.isNestedScrollingEnabled = false
        // Save button
        binding.btnSaveFarm.setOnClickListener {
            saveFarm()
        }
    }

    // Called every time screen becomes visible
    override fun onResume() {
        super.onResume()
        loadFarms()
    }


    private fun loadFarms() {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            Toast.makeText(this, "UID is null!", Toast.LENGTH_LONG).show()
            return
        }

        // Show UID to confirm login
        Toast.makeText(this, "Loading farms for: $uid", Toast.LENGTH_SHORT).show()

        binding.progressFarms.visibility = View.VISIBLE
        binding.tvNoFarms.visibility     = View.GONE

        db.collection("users")
            .document(uid)
            .collection("farms")
            .get()
            .addOnSuccessListener { documents ->
                binding.progressFarms.visibility = View.GONE

                // Show how many farms found
                Toast.makeText(this,
                    "Found ${documents.size()} farms",
                    Toast.LENGTH_LONG).show()

                val newList = mutableListOf<Farm>()

                for (doc in documents) {
                    val farm = doc.toObject(Farm::class.java)
                    newList.add(farm)
                }

                // Update adapter directly
                farmAdapter.setFarms(newList)

                Toast.makeText(this,
                    "Showing ${newList.size} farms",
                    Toast.LENGTH_SHORT).show()

                if (newList.isEmpty()) {
                    binding.tvNoFarms.visibility = View.VISIBLE
                } else {
                    binding.tvNoFarms.visibility = View.GONE
                }
            }
            .addOnFailureListener { e ->
                binding.progressFarms.visibility = View.GONE
                // Show exact error
                Toast.makeText(this,
                    "FAILED: ${e.message}",
                    Toast.LENGTH_LONG).show()
            }
    }

    private fun saveFarm() {
        val farmName = binding.etFarmName.text.toString().trim()
        val acres    = binding.etAcres.text.toString().trim()
        val village  = binding.etVillage.text.toString().trim()
        val survey   = binding.etSurveyNumber.text.toString().trim()
        val crop     = binding.spinnerCrop.selectedItem.toString()

        // Validation
        if (farmName.isEmpty()) {
            binding.etFarmName.error = "Enter farm name"
            return
        }
        if (acres.isEmpty()) {
            binding.etAcres.error = "Enter acres"
            return
        }
        if (village.isEmpty()) {
            binding.etVillage.error = "Enter village"
            return
        }
        if (crop == "Select Crop") {
            Toast.makeText(this,
                "Please select a crop", Toast.LENGTH_SHORT).show()
            return
        }

        val uid = auth.currentUser?.uid ?: return

        // Disable button
        binding.btnSaveFarm.isEnabled = false
        binding.btnSaveFarm.text      = "Saving..."

        // Create Firestore reference
        val farmRef = db.collection("users")
            .document(uid)
            .collection("farms")
            .document()

        val farm = Farm(
            farmId       = farmRef.id,
            farmName     = farmName,
            acres        = acres,
            village      = village,
            surveyNumber = survey,
            cropType     = crop,
            userId       = uid,
            createdAt    = System.currentTimeMillis()
        )

        farmRef.set(farm)
            .addOnSuccessListener {
                binding.btnSaveFarm.isEnabled = true
                binding.btnSaveFarm.text      = "💾 Save Farm"

                Toast.makeText(this,
                    "✅ '$farmName' saved!", Toast.LENGTH_SHORT).show()

                clearForm()

                // Reload full list from Firestore
                loadFarms()
            }
            .addOnFailureListener { e ->
                binding.btnSaveFarm.isEnabled = true
                binding.btnSaveFarm.text      = "💾 Save Farm"
                Toast.makeText(this,
                    "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun deleteFarm(farm: Farm) {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .collection("farms")
            .document(farm.farmId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this,
                    "🗑 Farm deleted", Toast.LENGTH_SHORT).show()
                // Reload list after delete
                loadFarms()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this,
                    "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun clearForm() {
        binding.etFarmName.text?.clear()
        binding.etAcres.text?.clear()
        binding.etVillage.text?.clear()
        binding.etSurveyNumber.text?.clear()
        binding.spinnerCrop.setSelection(0)
        binding.etFarmName.error = null
        binding.etAcres.error    = null
        binding.etVillage.error  = null
    }
}