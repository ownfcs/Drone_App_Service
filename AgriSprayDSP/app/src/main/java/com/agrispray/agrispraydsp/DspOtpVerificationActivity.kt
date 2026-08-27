package com.agrispray.dsp

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.agrispray.dsp.databinding.ActivityDspOtpVerificationBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.launch

class DspOtpVerificationActivity : BaseActivity() {

    private lateinit var binding: ActivityDspOtpVerificationBinding
    private lateinit var auth: FirebaseAuth

    private var phone          = ""
    private var verificationId = ""
    private var dspName        = ""
    private var ownerName      = ""
    private var droneModel     = ""
    private var rate           = 0.0
    private var lat            = 0.0
    private var lng            = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDspOtpVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        phone           = intent.getStringExtra("phone") ?: ""
        verificationId  = intent.getStringExtra("verificationId") ?: ""
        dspName         = intent.getStringExtra("dspName") ?: ""
        ownerName       = intent.getStringExtra("ownerName") ?: ""
        droneModel      = intent.getStringExtra("droneModel") ?: ""
        rate            = intent.getDoubleExtra("rate", 0.0)
        lat             = intent.getDoubleExtra("lat", 0.0)
        lng             = intent.getDoubleExtra("lng", 0.0)

        binding.tvPhone.text = "+91 $phone"

        binding.btnVerify.setOnClickListener {
            val otp = binding.etOtp.text.toString().trim()
            if (otp.isEmpty() || otp.length != 6) {
                Toast.makeText(this,
                    "Enter 6-digit OTP",
                    Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            verifyOtp(otp)
        }

        startResendTimer()
    }

    private fun verifyOtp(otp: String) {
        binding.btnVerify.isEnabled = false
        binding.btnVerify.text      = getString(R.string.verifying)

        val credential = PhoneAuthProvider.getCredential(
            verificationId, otp
        )

        auth.signInWithCredential(credential)
            .addOnSuccessListener {
                saveDspDetails()
            }
            .addOnFailureListener { e ->
                binding.btnVerify.isEnabled = true
                binding.btnVerify.text      = "Verify OTP"
                Toast.makeText(this,
                    "Invalid OTP",
                    Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveDspDetails() {
        val uid = auth.currentUser?.uid ?: return

        com.google.firebase.messaging.FirebaseMessaging
            .getInstance().token
            .addOnSuccessListener { token ->
                val request = DspRequest(
                    id = uid,
                    dspName = dspName,
                    ownerName = ownerName,
                    phone = phone,
                    droneModel = droneModel,
                    ratePerAcre = rate,
                    latitude = lat,
                    longitude = lng,
                    fcmToken = token
                )

                lifecycleScope.launch {
                    try {
                        val response = RetrofitClient.api.saveDspProfile(request)
                        if (response.isSuccessful) {
                            Toast.makeText(this@DspOtpVerificationActivity,
                                "✅ Registration successful!",
                                Toast.LENGTH_SHORT).show()
                            startActivityWithFade(
                                Intent(this@DspOtpVerificationActivity,
                                    HomeActivity::class.java), true
                            )
                            finishAffinity()
                        } else {
                            throw Exception("API Error: ${response.code()}")
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@DspOtpVerificationActivity,
                            "Error saving to PostgreSQL: ${e.message}",
                            Toast.LENGTH_SHORT).show()
                    }
                }
            }
    }

    private fun startResendTimer() {
        object : CountDownTimer(60000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                binding.tvResend.text =
                    getString(R.string.resend_in) + "${millisUntilFinished / 1000}s"
                binding.tvResend.isEnabled = false
            }

            override fun onFinish() {
                binding.tvResend.text = getString(R.string.resend_otp)
                binding.tvResend.isEnabled = true
            }
        }.start()
    }
}