package com.agrispray.dsp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.agrispray.dsp.R
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class ProfileActivityDSP : BaseActivity() {

    private lateinit var auth: FirebaseAuth
    private var dspId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile_dsp)

        auth = FirebaseAuth.getInstance()
        dspId = auth.currentUser?.uid ?: ""

        setupClickListeners()
        loadProfileData()
    }

    private fun setupClickListeners() {
        findViewById<android.widget.ImageButton>(R.id.btn_back_profile)?.setOnClickListener {
            finish()
        }
        findViewById<Button>(R.id.btn_edit_profile_dsp)?.setOnClickListener {
            showEditForm()
        }
        findViewById<Button>(R.id.btn_cancel_edit_dsp)?.setOnClickListener {
            hideEditForm()
        }
        findViewById<Button>(R.id.btn_save_profile_dsp)?.setOnClickListener {
            saveProfile()
        }
        findViewById<Button>(R.id.btn_language_dsp)?.setOnClickListener {
            openLanguageSettings()
        }
        findViewById<Button>(R.id.btn_logout_dsp)?.setOnClickListener {
            logout()
        }
    }

    private fun loadProfileData() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getDspDetails(dspId)
                if (response.isSuccessful) {
                    val dsp = response.body()
                    if (dsp != null) {
                        val dspName = dsp.dspName ?: "Operator"
                        val ownerName = dsp.ownerName ?: "N/A"
                        val phone = dsp.phone ?: ""
                        val droneModel = dsp.droneModel ?: "N/A"
                        val ratePerAcre = dsp.ratePerAcre ?: 0.0

                        // Display in header
                        findViewById<TextView>(R.id.tv_operator_name_header)?.text = dspName
                        findViewById<TextView>(R.id.tv_mobile_header)?.text = "+91 $phone"

                        // Fill edit form
                        findViewById<EditText>(R.id.et_operator_name)?.setText(dspName)
                        findViewById<EditText>(R.id.et_owner_name)?.setText(ownerName)
                        findViewById<EditText>(R.id.et_mobile_number)?.setText(phone)
                        findViewById<EditText>(R.id.et_drone_model)?.setText(droneModel)
                        findViewById<EditText>(R.id.et_rate_per_acre)?.setText("$ratePerAcre")

                        android.util.Log.d("DSP_PROFILE", "Profile loaded: $dspName")
                    }
                } else {
                    throw Exception("API Error: ${response.code()}")
                }
            } catch (e: Exception) {
                android.util.Log.e("DSP_PROFILE", "Error loading: ${e.message}")
                Toast.makeText(this@ProfileActivityDSP, "Error loading profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showEditForm() {
        findViewById<LinearLayout>(R.id.layout_profile_info_dsp)?.visibility = View.GONE
        findViewById<LinearLayout>(R.id.layout_edit_form_dsp)?.visibility = View.VISIBLE
        android.util.Log.d("DSP_EDIT", "Edit form shown")
    }

    private fun hideEditForm() {
        findViewById<LinearLayout>(R.id.layout_profile_info_dsp)?.visibility = View.VISIBLE
        findViewById<LinearLayout>(R.id.layout_edit_form_dsp)?.visibility = View.GONE
        android.util.Log.d("DSP_EDIT", "Edit form hidden")
    }

    private fun saveProfile() {
        val dspName = findViewById<EditText>(R.id.et_operator_name)?.text.toString().trim()
        val ownerName = findViewById<EditText>(R.id.et_owner_name)?.text.toString().trim()
        val phone = findViewById<EditText>(R.id.et_mobile_number)?.text.toString().trim()
        val droneModel = findViewById<EditText>(R.id.et_drone_model)?.text.toString().trim()
        val ratePerAcre = findViewById<EditText>(R.id.et_rate_per_acre)?.text.toString().trim()

        // Validation
        if (dspName.isEmpty() || ownerName.isEmpty() || phone.isEmpty() ||
            droneModel.isEmpty() || ratePerAcre.isEmpty()) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        val rate = ratePerAcre.toDoubleOrNull() ?: 0.0

        // Show progress
        val btnSave = findViewById<Button>(R.id.btn_save_profile_dsp)
        btnSave?.text = "Saving..."
        btnSave?.isEnabled = false

        lifecycleScope.launch {
            try {
                // First get existing details to preserve rating, etc.
                val dspResponse = RetrofitClient.api.getDspDetails(dspId)
                val existingDsp = dspResponse.body()

                val request = DspRequest(
                    id = dspId,
                    dspName = dspName,
                    ownerName = ownerName,
                    phone = phone,
                    droneModel = droneModel,
                    ratePerAcre = rate,
                    latitude = existingDsp?.latitude ?: 0.0,
                    longitude = existingDsp?.longitude ?: 0.0,
                    fcmToken = existingDsp?.fcmToken,
                    rating = existingDsp?.rating ?: 0.0f,
                    jobsCompleted = existingDsp?.jobsCompleted ?: 0
                )

                val response = RetrofitClient.api.saveDspProfile(request)
                if (response.isSuccessful) {
                    Toast.makeText(this@ProfileActivityDSP, "✅ Profile updated successfully!", Toast.LENGTH_SHORT).show()
                    loadProfileData()
                    hideEditForm()
                } else {
                    throw Exception("API Error: ${response.code()}")
                }
            } catch (e: Exception) {
                android.util.Log.e("DSP_SAVE", "Error: ${e.message}")
                Toast.makeText(this@ProfileActivityDSP, "Error saving profile: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                btnSave?.text = "✅ SAVE CHANGES"
                btnSave?.isEnabled = true
            }
        }
    }

    private fun openLanguageSettings() {
        try {
            val intent = Intent(this, LanguageActivity::class.java)
            startActivity(intent)
            android.util.Log.d("DSP_LANG", "Opening language settings")
        } catch (e: Exception) {
            Toast.makeText(this,
                "Language activity not found",
                Toast.LENGTH_SHORT).show()
            android.util.Log.e("DSP_LANG", "Error: ${e.message}")
        }
    }

    private fun logout() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes") { _, _ ->
                auth.signOut()

                Toast.makeText(this,
                    "Logged out successfully",
                    Toast.LENGTH_SHORT).show()

                android.util.Log.d("DSP_LOGOUT", "User logged out")

                try {
                    val intent = Intent(this, SplashActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                } catch (e: Exception) {
                    try {
                        val intent = Intent(this, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                    } catch (e2: Exception) {
                        finish()
                        android.util.Log.e("DSP_LOGOUT", "Both activities not found")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}