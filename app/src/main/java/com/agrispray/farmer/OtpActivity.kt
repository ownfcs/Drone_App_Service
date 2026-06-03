package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.agrispray.farmer.databinding.ActivityOtpBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider

class OtpActivity : BaseActivity() {

    private lateinit var binding: ActivityOtpBinding
    private lateinit var auth: FirebaseAuth
    private var verificationId = ""
    private var phone = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth           = FirebaseAuth.getInstance()
        phone          = intent.getStringExtra("phone")          ?: ""
        verificationId = intent.getStringExtra("verificationId") ?: ""

        // If verificationId is empty something went wrong
        if (verificationId.isEmpty()) {
            Toast.makeText(this,
                getString(R.string.session_expired),
                Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.tvPhone.text = getString(R.string.otp_sent_to, phone)

        startCountdown()

        binding.btnVerify.setOnClickListener {
            val otp = binding.etOtp.text.toString().trim()

            if (otp.length != 6) {
                binding.etOtp.error = getString(R.string.enter_otp)
                return@setOnClickListener
            }

            // Disable button to prevent double click
            binding.btnVerify.isEnabled = false
            binding.btnVerify.text      = getString(R.string.verifying_dots)

            verifyOtp(otp)
        }

        binding.tvResend.setOnClickListener {
            finish() // Go back to Login to resend
        }
    }

    private fun verifyOtp(otp: String) {
        try {
            // Create credential with verificationId + otp entered by user
            val credential: PhoneAuthCredential = PhoneAuthProvider.getCredential(
                verificationId, otp
            )
            signInWithCredential(credential)
        } catch (e: Exception) {
            binding.btnVerify.isEnabled = true
            binding.btnVerify.text      = getString(R.string.verify_otp)
            Toast.makeText(this,
                getString(R.string.invalid_otp_format), Toast.LENGTH_SHORT).show()
        }
    }

    private fun signInWithCredential(credential: PhoneAuthCredential) {
        auth.signInWithCredential(credential)
            .addOnSuccessListener {
                // ✅ Correct OTP
                Toast.makeText(this,
                    getString(R.string.login_success), Toast.LENGTH_SHORT).show()

                // Save FCM token after login
                saveFcmToken()

                startActivity(Intent(this, HomeActivity::class.java))
                finishAffinity()
            }
            .addOnFailureListener { exception ->
                // ❌ Wrong OTP
                binding.btnVerify.isEnabled = true
                binding.btnVerify.text      = getString(R.string.verify_otp)

                when (exception) {
                    is FirebaseAuthInvalidCredentialsException -> {
                        // This fires when OTP is wrong
                        binding.etOtp.error = getString(R.string.wrong_otp)
                        binding.etOtp.text?.clear()
                        Toast.makeText(this,
                            "❌ ${getString(R.string.wrong_otp)}",
                            Toast.LENGTH_LONG).show()
                    }
                    else -> {
                        Toast.makeText(this,
                            "Error: ${exception.message}",
                            Toast.LENGTH_LONG).show()
                    }
                }
            }
    }
    private fun saveFcmToken() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return

        com.google.firebase.messaging.FirebaseMessaging
            .getInstance().token
            .addOnSuccessListener { token ->
                lifecycleScope.launchWhenStarted {
                    try {
                        RetrofitClient.api.updateFcmToken(uid, token)
                        android.util.Log.d("FCM_TOKEN", "✅ Token saved to Postgres!")
                    } catch (e: Exception) {
                        android.util.Log.e("FCM_TOKEN", "❌ Error saving token: ${e.message}")
                    }
                }
            }
    }
    private fun startCountdown() {
        binding.tvResend.isEnabled = false
        binding.tvResend.alpha     = 0.5f
        object : CountDownTimer(60000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                binding.tvResend.text =
                    getString(R.string.resend_in, (millisUntilFinished / 1000).toString())
            }
            override fun onFinish() {
                binding.tvResend.text      = getString(R.string.go_back_resend)
                binding.tvResend.isEnabled = true
                binding.tvResend.alpha     = 1.0f
            }
        }.start()
    }
}