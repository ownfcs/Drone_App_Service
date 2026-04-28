package com.agrispray.farmer

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityFarmSetupBinding

class FarmSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFarmSetupBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFarmSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Back button
        binding.btnBack.setOnClickListener {
            finish()
        }

        // Setup crop spinner
        val crops = listOf(
            "Select Crop", "Rice", "Cotton", "Wheat",
            "Sugarcane", "Maize", "Soybean",
            "Groundnut", "Chilli", "Onion", "Other"
        )
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            crops
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerCrop.adapter = adapter

        // Save farm button
        binding.btnSaveFarm.setOnClickListener {
            val farmName = binding.etFarmName.text.toString().trim()
            val acres    = binding.etAcres.text.toString().trim()
            val village  = binding.etVillage.text.toString().trim()
            val survey   = binding.etSurveyNumber.text.toString().trim()
            val crop     = binding.spinnerCrop.selectedItem.toString()

            // Validation
            if (farmName.isEmpty()) {
                binding.etFarmName.error = "Enter farm name"
                return@setOnClickListener
            }
            if (acres.isEmpty()) {
                binding.etAcres.error = "Enter acres"
                return@setOnClickListener
            }
            if (village.isEmpty()) {
                binding.etVillage.error = "Enter village"
                return@setOnClickListener
            }
            if (crop == "Select Crop") {
                Toast.makeText(this, "Please select a crop", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Show success
            // Firebase save comes in Step 9
            Toast.makeText(
                this,
                "Farm '$farmName' saved!\n$acres acres • $crop • $village",
                Toast.LENGTH_LONG
            ).show()

            clearForm()
        }
    }

    private fun clearForm() {
        binding.etFarmName.text?.clear()
        binding.etAcres.text?.clear()
        binding.etVillage.text?.clear()
        binding.etSurveyNumber.text?.clear()
        binding.spinnerCrop.setSelection(0)
    }
}