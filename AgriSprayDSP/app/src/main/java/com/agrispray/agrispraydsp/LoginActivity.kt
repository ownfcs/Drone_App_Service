package com.agrispray.dsp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.agrispray.dsp.databinding.ActivityLoginBinding
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

class LoginActivity : BaseActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // Existing login button
        binding.btnSendOtp.setOnClickListener {
            val phone = binding.etPhone.text.toString().trim()
            if (phone.isEmpty() || phone.length != 10) {
                Toast.makeText(this,
                    "Enter valid 10-digit number",
                    Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            loginWithOtp(phone)
        }

        // ← NEW: Register button
        binding.btnRegister.setOnClickListener {
            startActivityWithFade(
                Intent(this, DspRegistrationActivity::class.java)
            )
        }
    }

    private fun loginWithOtp(phone: String) {
        binding.btnSendOtp.isEnabled = false
        binding.btnSendOtp.text       = getString(R.string.sending)

        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber("+91$phone")
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(
                    credential: PhoneAuthCredential
                ) {
                    auth.signInWithCredential(credential)
                        .addOnSuccessListener {
                            saveDspFcmToken()
                            startActivity(
                                Intent(this@LoginActivity, HomeActivity::class.java)
                            )
                            finishAffinity()
                        }
                }

                override fun onVerificationFailed(
                    e: FirebaseException
                ) {
                    binding.btnSendOtp.isEnabled = true
                    binding.btnSendOtp.text      =
                        getString(R.string.send_otp)
                    Toast.makeText(this@LoginActivity,
                        "Error: ${e.message}",
                        Toast.LENGTH_SHORT).show()
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    val intent = Intent(this@LoginActivity, OtpActivity::class.java)
                    intent.putExtra("phone",         phone)
                    intent.putExtra("verificationId", verificationId)
                    startActivityWithFade(intent, true)
                }
            })
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    private fun saveDspFcmToken() {
        val uid = auth.currentUser?.uid ?: return

        com.google.firebase.messaging.FirebaseMessaging
            .getInstance().token
            .addOnSuccessListener { token ->
                com.google.firebase.firestore.FirebaseFirestore
                    .getInstance()
                    .collection("dsps")
                    .document(uid)
                    .set(
                        mapOf("fcmToken" to token),
                        com.google.firebase.firestore.SetOptions.merge()
                    )
            }
    }
}