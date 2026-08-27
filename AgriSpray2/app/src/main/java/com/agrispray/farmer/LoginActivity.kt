package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityLoginBinding
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

class LoginActivity : BaseActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private var storedVerificationId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // If already logged in go to Home
        if (auth.currentUser != null) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }

        binding.btnSendOtp.setOnClickListener {
            val phone = binding.etPhone.text.toString().trim()
            if (phone.length != 10) {
                binding.etPhone.error = getString(R.string.enter_valid_phone_error)
                return@setOnClickListener
            }
            binding.btnSendOtp.isEnabled = false
            binding.btnSendOtp.text      = "Sending..."
            
            // Safety: Re-enable button after 15 seconds if nothing happens
            binding.btnSendOtp.postDelayed({
                if (binding.btnSendOtp.text == "Sending...") {
                    binding.btnSendOtp.isEnabled = true
                    binding.btnSendOtp.text = "Send OTP"
                    Toast.makeText(this, getString(R.string.request_timed_out), Toast.LENGTH_SHORT).show()
                }
            }, 15000)

            sendOtp("+91$phone")
        }
    }

    private fun sendOtp(phoneNumber: String) {

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.d("OTP", "onVerificationCompleted")
                // Auto verified — sign in directly
                auth.signInWithCredential(credential)
                    .addOnSuccessListener {
                        startActivity(Intent(
                            this@LoginActivity, HomeActivity::class.java))
                        finishAffinity()
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e("OTP", "onVerificationFailed: ${e.message}")
                binding.btnSendOtp.isEnabled = true
                binding.btnSendOtp.text      = "Send OTP"
                Toast.makeText(
                    this@LoginActivity,
                    "Failed: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                Log.d("OTP", "onCodeSent: $verificationId")

                // Save verificationId
                storedVerificationId = verificationId

                binding.btnSendOtp.isEnabled = true
                binding.btnSendOtp.text      = "Send OTP"

                Toast.makeText(
                    this@LoginActivity,
                    "OTP sent successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                // Navigate to OTP screen
                val intent = Intent(
                    this@LoginActivity,
                    OtpActivity::class.java
                )
                intent.putExtra("phone",          phoneNumber)
                intent.putExtra("verificationId", storedVerificationId)
                startActivity(intent)
            }
        }

        // Send OTP
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(callbacks)
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
    }
}