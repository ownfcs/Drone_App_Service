package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityOtpBinding

class OtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpBinding
    private var phone = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get phone number from LoginActivity
        phone = intent.getStringExtra("phone") ?: ""
        binding.tvPhone.text = "OTP sent to $phone"

        // Start 60 second countdown
        startCountdown()

        // Verify button click
        binding.btnVerify.setOnClickListener {
            val otp = binding.etOtp.text.toString().trim()

            if (otp.length != 6) {
                binding.etOtp.error = "Enter 6-digit OTP"
                return@setOnClickListener
            }

            // For now just show success
            // Firebase OTP verification comes in Step 9
            Toast.makeText(this, "Verifying OTP...", Toast.LENGTH_SHORT).show()

            // Navigate to Home screen (Step 4)
            val intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)
            finishAffinity()
        }

        // Resend OTP click
        binding.tvResend.setOnClickListener {
            Toast.makeText(this, "OTP resent to $phone", Toast.LENGTH_SHORT).show()
            startCountdown()
        }
    }

    private fun startCountdown() {
        binding.tvResend.isEnabled = false
        binding.tvResend.alpha = 0.5f

        object : CountDownTimer(60000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                binding.tvResend.text = "Resend OTP in ${millisUntilFinished / 1000}s"
            }

            override fun onFinish() {
                binding.tvResend.text = "Resend OTP"
                binding.tvResend.isEnabled = true
                binding.tvResend.alpha = 1.0f
            }
        }.start()
    }
}