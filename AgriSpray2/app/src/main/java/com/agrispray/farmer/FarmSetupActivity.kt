package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.farmer.databinding.ActivityFarmSetupBinding
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.google.firebase.auth.FirebaseAuth
import java.util.UUID

class FarmSetupActivity : BaseActivity() {

    private lateinit var binding: ActivityFarmSetupBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var farmAdapter: FarmAdapter
    private val farmList = mutableListOf<Farm>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFarmSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.setSoftInputMode(
            android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        )

        auth = FirebaseAuth.getInstance()

        binding.btnBack.setOnClickListener { finish() }

        // Crop spinner
        val crops = listOf(
            getString(R.string.crop_select),
            getString(R.string.crop_rice),
            getString(R.string.crop_wheat),
            getString(R.string.crop_cotton),
            getString(R.string.crop_sugarcane),
            getString(R.string.crop_maize),
            getString(R.string.crop_soybean),
            getString(R.string.crop_groundnut),
            getString(R.string.crop_pulses),
            getString(R.string.crop_chilli),
            getString(R.string.crop_onion),
            getString(R.string.crop_millets),
            getString(R.string.crop_tobacco),
            getString(R.string.crop_turmeric),
            getString(R.string.crop_ginger),
            getString(R.string.crop_potato),
            getString(R.string.crop_vegetables),
            getString(R.string.crop_fruits),
            getString(R.string.crop_spices),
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
            farmList,
            onDeleteClick = { farm -> deleteFarm(farm) },
            onFarmClick   = { farm ->
                val intent = Intent(this, FarmDetailActivity::class.java)
                intent.putExtra("farmId",    farm.farmId)
                intent.putExtra("farmName",  farm.farmName)
                intent.putExtra("acres",     farm.acres)
                intent.putExtra("cropType",  farm.cropType)
                intent.putExtra("createdAt", farm.createdAt)
                startActivity(intent)
            },
            onBookSprayClick = { farm ->
                val intent = Intent(this, DspListActivity::class.java)
                intent.putExtra("farmId",   farm.farmId)
                intent.putExtra("farmName", farm.farmName)
                intent.putExtra("acres",    farm.acres)
                intent.putExtra("cropType", farm.cropType)
                startActivity(intent)
            }
        )

        binding.rvFarms.layoutManager = LinearLayoutManager(this)
        binding.rvFarms.adapter       = farmAdapter
        binding.rvFarms.isNestedScrollingEnabled = false

        binding.btnSaveFarm.setOnClickListener { saveFarm() }
    }

    override fun onResume() {
        super.onResume()
        loadFarms()
    }

    private fun saveFarm() {
        val farmName = binding.etFarmName.text.toString().trim()
        val acres    = binding.etAcres.text.toString().trim()
        val crop     = binding.spinnerCrop.selectedItem.toString()

        if (farmName.isEmpty()) {
            binding.etFarmName.error = getString(R.string.enter_farm_name_error); return
        }
        if (acres.isEmpty()) {
            binding.etAcres.error = getString(R.string.enter_acres_error); return
        }
        if (crop == getString(R.string.crop_select)) {
            Toast.makeText(this,
                getString(R.string.please_select_crop), Toast.LENGTH_SHORT).show()
            return
        }

        val uid = auth.currentUser?.uid ?: return

        binding.btnSaveFarm.isEnabled = false
        binding.btnSaveFarm.text      = getString(R.string.saving_dots)

        val farm = Farm(
            farmId    = UUID.randomUUID().toString(),
            farmName  = farmName,
            acres     = acres,
            cropType  = crop,
            userId    = uid,
            createdAt = System.currentTimeMillis()
        )

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.saveFarm(farm)
                binding.btnSaveFarm.isEnabled = true
                binding.btnSaveFarm.text      = getString(R.string.save_farm)

                if (response.isSuccessful) {
                    clearForm()
                    loadFarms()
                    Toast.makeText(this@FarmSetupActivity, getString(R.string.farm_saved_msg), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                binding.btnSaveFarm.isEnabled = true
                binding.btnSaveFarm.text      = getString(R.string.save_farm)
                Toast.makeText(this@FarmSetupActivity, getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadFarms() {
        val uid = auth.currentUser?.uid ?: return

        binding.progressFarms.visibility = View.VISIBLE
        binding.tvNoFarms.visibility     = View.GONE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getMyFarms(uid)
                binding.progressFarms.visibility = View.GONE
                if (response.isSuccessful) {
                    val newList = response.body() ?: emptyList()
                    farmList.clear()
                    farmList.addAll(newList)
                    farmAdapter.notifyDataSetChanged()

                    if (newList.isEmpty()) {
                        binding.tvNoFarms.visibility = View.VISIBLE
                    } else {
                        binding.tvNoFarms.visibility = View.GONE
                    }
                }
            } catch (e: Exception) {
                binding.progressFarms.visibility = View.GONE
                Toast.makeText(this@FarmSetupActivity, getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteFarm(farm: Farm) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.deleteFarm(farm.farmId)
                if (response.isSuccessful) {
                    Toast.makeText(this@FarmSetupActivity, getString(R.string.farm_deleted_msg), Toast.LENGTH_SHORT).show()
                    loadFarms()
                }
            } catch (e: Exception) {
                Toast.makeText(this@FarmSetupActivity, getString(R.string.delete_failed_msg, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun clearForm() {
        binding.etFarmName.text?.clear()
        binding.etAcres.text?.clear()
        binding.spinnerCrop.setSelection(0)
        binding.etFarmName.error = null
        binding.etAcres.error    = null
    }
}