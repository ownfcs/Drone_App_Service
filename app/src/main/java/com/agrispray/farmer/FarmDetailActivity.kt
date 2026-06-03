package com.agrispray.farmer


import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.agrispray.farmer.databinding.ActivityFarmDetailBinding
import com.google.firebase.auth.FirebaseAuth

class FarmDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityFarmDetailBinding
    private lateinit var auth: FirebaseAuth
    private var farmId = ""
    private var createdAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFarmDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // Get farm data passed from adapter
        farmId       = intent.getStringExtra("farmId")   ?: ""
        val farmName = intent.getStringExtra("farmName") ?: ""
        val acres    = intent.getStringExtra("acres")    ?: ""
        val cropType = intent.getStringExtra("cropType") ?: ""
        createdAt    = intent.getLongExtra("createdAt", System.currentTimeMillis())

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
            deleteFarmConfirm()
        }
    }

    private fun updateFarm() {
        val farmName = binding.etFarmName.text.toString().trim()
        val acres    = binding.etAcres.text.toString().trim()
        val crop     = binding.spinnerCrop.selectedItem.toString()

        if (farmName.isEmpty()) {
            binding.etFarmName.error = "Enter farm name"; return
        }
        if (acres.isEmpty()) {
            binding.etAcres.error = "Enter acres"; return
        }
        if (crop == getString(R.string.crop_select)) {
            Toast.makeText(this, "Please select a crop", Toast.LENGTH_SHORT).show()
            return
        }

        val uid = auth.currentUser?.uid ?: return

        binding.btnUpdateFarm.isEnabled = false
        binding.btnUpdateFarm.text      = getString(R.string.saving_dots)

        val farm = Farm(
            farmId    = farmId,
            farmName  = farmName,
            acres     = acres,
            cropType  = crop,
            userId    = uid,
            createdAt = createdAt
        )

        lifecycleScope.launchWhenStarted {
            try {
                val response = RetrofitClient.api.updateFarm(farmId, farm)
                binding.btnUpdateFarm.isEnabled = true
                binding.btnUpdateFarm.text      = "Update Farm"

                if (response.isSuccessful) {
                    Toast.makeText(this@FarmDetailActivity, "✅ Farm updated!", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@FarmDetailActivity, "Update failed: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                binding.btnUpdateFarm.isEnabled = true
                binding.btnUpdateFarm.text      = "Update Farm"
                Toast.makeText(this@FarmDetailActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteFarmConfirm() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Delete Farm")
            .setMessage("Are you sure you want to delete this farm?")
            .setPositiveButton("Delete") { _, _ ->
                deleteFarm()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteFarm() {
        lifecycleScope.launchWhenStarted {
            try {
                val response = RetrofitClient.api.deleteFarm(farmId)
                if (response.isSuccessful) {
                    Toast.makeText(this@FarmDetailActivity, "Farm deleted", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@FarmDetailActivity, "Delete failed: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@FarmDetailActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}