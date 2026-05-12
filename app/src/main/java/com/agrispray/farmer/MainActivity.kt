package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth

class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Animate logo
        val fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in)
        binding.ivLogo.startAnimation(fadeIn)
        binding.tvAppName.startAnimation(fadeIn)

        Handler(Looper.getMainLooper()).postDelayed({
            val prefs = getSharedPreferences(
                "agrispray_prefs", MODE_PRIVATE
            )
            val onboardingDone = prefs.getBoolean("onboarding_done", false)
            val isLoggedIn     = FirebaseAuth.getInstance().currentUser != null

            when {
                isLoggedIn      -> startActivity(
                    Intent(this, HomeActivity::class.java)
                )
                !onboardingDone -> startActivity(
                    Intent(this, OnboardingActivity::class.java)
                )
                else            -> startActivity(
                    Intent(this, LoginActivity::class.java)
                )
            }
            finish()
        }, 2500)
    }
}