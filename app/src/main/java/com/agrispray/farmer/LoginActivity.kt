package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSendOtp.setOnClickListener {
            val phone = binding.etPhone.text.toString().trim()

            if (phone.length != 10) {
                binding.etPhone.error = "Enter valid 10-digit number"
                return@setOnClickListener
            }

            Toast.makeText(this, "Sending OTP to +91$phone", Toast.LENGTH_SHORT).show()

            // Go to OTP screen
            val intent = Intent(this, OtpActivity::class.java)
            intent.putExtra("phone", "+91$phone")
            startActivity(intent)
        }
    }
}