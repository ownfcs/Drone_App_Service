package com.agrispray.farmer


import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityFarmDetailBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class FarmDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityFarmDetailBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private var farmId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFarmDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        // Get farm data passed from adapter
        farmId                   = intent.getStringExtra("farmId")       ?: ""
        val farmName             = intent.getStringExtra("farmName")     ?: ""
        val acres                = intent.getStringExtra("acres")        ?: ""
        val village              = intent.getStringExtra("village")      ?: ""
        val surveyNumber         = intent.getStringExtra("surveyNumber") ?: ""
        val cropType             = intent.getStringExtra("cropType")     ?: ""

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

        // Pre-fill all fields with existing data
        binding.etFarmName.setText(farmName)
        binding.etAcres.setText(acres)
        binding.etVillage.setText(village)
        binding.etSurveyNumber.setText(surveyNumber)

        // Set crop spinner to current crop
        val cropIndex = crops.indexOf(cropType)
        if (cropIndex >= 0) {
            binding.spinnerCrop.setSelection(cropIndex)
        }

        // Update farm button
        binding.btnUpdateFarm.setOnClickListener {
            updateFarm()
        }

        // Delete farm button
        binding.btnDeleteFarm.setOnClickListener {
            deleteFarm()
        }
    }

    private fun updateFarm() {
        val farmName = binding.etFarmName.text.toString().trim()
        val acres    = binding.etAcres.text.toString().trim()
        val village  = binding.etVillage.text.toString().trim()
        val survey   = binding.etSurveyNumber.text.toString().trim()
        val crop     = binding.spinnerCrop.selectedItem.toString()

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

        val uid = auth.currentUser?.uid ?: return

        binding.btnUpdateFarm.isEnabled = false
        binding.btnUpdateFarm.text      = "Updating..."

        val updates = hashMapOf<String, Any>(
            "farmName"     to farmName,
            "acres"        to acres,
            "village"      to village,
            "surveyNumber" to survey,
            "cropType"     to crop
        )

        db.collection("users")
            .document(uid)
            .collection("farms")
            .document(farmId)
            .update(updates)
            .addOnSuccessListener {
                binding.btnUpdateFarm.isEnabled = true
                binding.btnUpdateFarm.text      = "Update Farm"
                Toast.makeText(this,
                    "✅ Farm updated!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnUpdateFarm.isEnabled = true
                binding.btnUpdateFarm.text      = "Update Farm"
                Toast.makeText(this,
                    "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun deleteFarm() {
        val uid = auth.currentUser?.uid ?: return

        android.app.AlertDialog.Builder(this)
            .setTitle("Delete Farm")
            .setMessage("Are you sure you want to delete this farm?")
            .setPositiveButton("Delete") { _, _ ->
                db.collection("users")
                    .document(uid)
                    .collection("farms")
                    .document(farmId)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(this,
                            "Farm deleted", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this,
                            "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}