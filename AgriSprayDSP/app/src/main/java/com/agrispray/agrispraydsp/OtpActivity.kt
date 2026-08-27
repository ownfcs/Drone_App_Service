package com.agrispray.dsp


import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.dsp.databinding.ActivityOtpBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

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

        binding.tvPhone.text = getString(R.string.otp_sent_to_number, phone)
        startCountdown()

        binding.btnVerify.setOnClickListener {
            val otp = binding.etOtp.text.toString().trim()
            if (otp.length != 6) {
                binding.etOtp.error = getString(R.string.enter_6_digit_error)
                return@setOnClickListener
            }
            binding.btnVerify.isEnabled = false
            binding.btnVerify.text      = getString(R.string.verifying)
            verifyOtp(otp)
        }

        binding.tvResend.setOnClickListener { finish() }
    }

    private fun verifyOtp(otp: String) {
        val credential = PhoneAuthProvider.getCredential(verificationId, otp)
        auth.signInWithCredential(credential)
            .addOnSuccessListener {
                Toast.makeText(this,
                    getString(R.string.login_success), Toast.LENGTH_SHORT).show()

                // Save FCM token after login
                saveDspFcmToken()

                startActivityWithFade(Intent(this, HomeActivity::class.java))
                finishAffinity()
            }
            .addOnFailureListener { e ->
                binding.btnVerify.isEnabled = true
                binding.btnVerify.text      = getString(R.string.verify_otp)
                when (e) {
                    is FirebaseAuthInvalidCredentialsException -> {
                        binding.etOtp.error = getString(R.string.wrong_otp_error)
                        Toast.makeText(this,
                            getString(R.string.wrong_otp_error), Toast.LENGTH_SHORT).show()
                    }
                    else -> Toast.makeText(this,
                        "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun startCountdown() {
        binding.tvResend.isEnabled = false
        object : CountDownTimer(60000, 1000) {
            override fun onTick(ms: Long) {
                binding.tvResend.text = getString(R.string.resend_in_secs, (ms / 1000).toInt())
            }
            override fun onFinish() {
                binding.tvResend.text      = getString(R.string.go_back_resend)
                binding.tvResend.isEnabled = true
            }
        }.start()
    }
    private fun saveDspFcmToken() {
        val uid = com.google.firebase.auth.FirebaseAuth
            .getInstance().currentUser?.uid ?: return

        // ← DELETE old token to force new one
        com.google.firebase.messaging.FirebaseMessaging
            .getInstance().deleteToken()
            .addOnSuccessListener {
                // Get fresh token
                com.google.firebase.messaging.FirebaseMessaging
                    .getInstance().token
                    .addOnSuccessListener { token ->
                        android.util.Log.d("FCM_TOKEN",
                            "New token after delete: ${token.take(30)}...")

                        com.google.firebase.firestore.FirebaseFirestore
                            .getInstance()
                            .collection("dsps")
                            .document(uid)
                            .set(
                                mapOf("fcmToken" to token),
                                com.google.firebase.firestore.SetOptions.merge()
                            )
                            .addOnSuccessListener {
                                android.util.Log.d("FCM_TOKEN",
                                    "✅ DSP Token saved!")
                            }
                    }
            }
    }
}