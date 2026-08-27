package com.agrispray.dsp

import android.content.Intent
import android.location.Location
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.agrispray.dsp.R
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import java.util.concurrent.TimeUnit

class DspRegistrationActivity : BaseActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    
    private var operatorLatitude = 0.0
    private var operatorLongitude = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dsp_registration)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Set click listeners
        findViewById<Button>(R.id.btn_back)?.setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btn_pick_operator_location)?.setOnClickListener {
            captureOperatorLocation()
        }
        
        findViewById<Button>(R.id.btn_submit_registration)?.setOnClickListener {
            registerDsp()
        }
    }

    private fun captureOperatorLocation() {
        android.util.Log.d("LOCATION_CAPTURE", "Capturing operator location...")

        // Check permissions
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) 
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION),
                    LOCATION_PERMISSION_CODE
                )
                return
            }
        }

        // Get current location
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    operatorLatitude = location.latitude
                    operatorLongitude = location.longitude

                    Toast.makeText(this,
                        getString(R.string.location_captured_success_msg),
                        Toast.LENGTH_SHORT).show()

                    // Show success message
                    findViewById<TextView>(R.id.tv_location_captured)?.visibility = android.view.View.VISIBLE

                    android.util.Log.d("LOCATION_CAPTURE",
                        "Location: $operatorLatitude, $operatorLongitude")
                } else {
                    Toast.makeText(this,
                        getString(R.string.unable_get_location_enable),
                        Toast.LENGTH_SHORT).show()

                    android.util.Log.e("LOCATION_CAPTURE", "Location is null")
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this,
                    getString(R.string.error_prefix, e.message),
                    Toast.LENGTH_SHORT).show()

                android.util.Log.e("LOCATION_CAPTURE", "Error: ${e.message}")
            }
    }

    private fun registerDsp() {
        val phone = findViewById<EditText>(R.id.et_phone)?.text.toString().trim()
        val businessName = findViewById<EditText>(R.id.et_business_name)?.text.toString().trim()
        val ownerName = findViewById<EditText>(R.id.et_owner_name)?.text.toString().trim()
        val droneModel = findViewById<EditText>(R.id.et_drone_model)?.text.toString().trim()
        val rateStr = findViewById<EditText>(R.id.et_rate_per_acre)?.text.toString().trim()

        // Validation
        if (phone.isEmpty() || phone.length != 10) {
            Toast.makeText(this, getString(R.string.enter_mobile), Toast.LENGTH_SHORT).show()
            return
        }

        if (businessName.isEmpty() || ownerName.isEmpty() || 
            droneModel.isEmpty() || rateStr.isEmpty()) {
            Toast.makeText(this, getString(R.string.error), Toast.LENGTH_SHORT).show()
            return
        }

        if (operatorLatitude == 0.0 || operatorLongitude == 0.0) {
            Toast.makeText(this, getString(R.string.please_capture_location_first), Toast.LENGTH_SHORT).show()
            return
        }

        val rate = rateStr.toDoubleOrNull() ?: 0.0

        findViewById<Button>(R.id.btn_submit_registration)?.isEnabled = false
        findViewById<Button>(R.id.btn_submit_registration)?.text = getString(R.string.sending)

        // Send OTP
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber("+91$phone")
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    // Auto verification handled in verification activity
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    findViewById<Button>(R.id.btn_submit_registration)?.isEnabled = true
                    findViewById<Button>(R.id.btn_submit_registration)?.text = getString(R.string.register_as_dsp_btn)
                    Toast.makeText(this@DspRegistrationActivity, getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
                }

                override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                    android.util.Log.d("DSP_REG", "OTP Sent! Navigating to verification...")
                    val intent = Intent(this@DspRegistrationActivity, DspOtpVerificationActivity::class.java)
                    intent.putExtra("phone", phone)
                    intent.putExtra("verificationId", verificationId)
                    intent.putExtra("dspName", businessName)
                    intent.putExtra("ownerName", ownerName)
                    intent.putExtra("droneModel", droneModel)
                    intent.putExtra("rate", rate)
                    intent.putExtra("lat", operatorLatitude)
                    intent.putExtra("lng", operatorLongitude)
                    startActivity(intent)
                    finish()
                }
            })
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && 
                grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                captureOperatorLocation()
            } else {
                Toast.makeText(this,
                    getString(R.string.location_permission_required),
                    Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val LOCATION_PERMISSION_CODE = 101
    }
}
