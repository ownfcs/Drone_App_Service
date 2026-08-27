package com.agrispray.dsp

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val content = findViewById<android.view.View>(R.id.splash_content)
        val fadeIn = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.fade_in)
        content.startAnimation(fadeIn)

        Handler(Looper.getMainLooper()).postDelayed({
            if (FirebaseAuth.getInstance().currentUser != null) {
                startActivityWithFade(
                    Intent(this, HomeActivity::class.java), true
                )
            } else {
                startActivityWithFade(
                    Intent(this, LoginActivity::class.java), true
                )
            }
        }, 2000)
    }
}