package com.agrispray.dsp

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.dsp.databinding.ActivityLanguageBinding

class LanguageActivity : BaseActivity() {

    private lateinit var binding: ActivityLanguageBinding
    private var selectedLangCode: String = "en"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLanguageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        selectedLangCode = LanguageUtils.getSavedLanguage(this)
        highlightCurrent()
        setupButtons()

        binding.btnApplyLanguage.setOnClickListener {
            applySelectedLanguage()
        }
    }

    private fun highlightCurrent() {
        val buttons = listOf(
            Pair(binding.btnEnglish, "en"),
            Pair(binding.btnHindi,   "hi"),
            Pair(binding.btnTelugu,  "te"),
            Pair(binding.btnTamil,   "ta"),
            Pair(binding.btnOdia,    "or")
        )

        buttons.forEach { (btn, code) ->
            if (code == selectedLangCode) {
                btn.setBackgroundResource(
                    R.drawable.bg_language_selected
                )
            } else {
                btn.setBackgroundResource(
                    R.drawable.bg_language_option
                )
            }
        }
    }

    private fun setupButtons() {
        binding.btnEnglish.setOnClickListener { 
            selectedLangCode = "en"
            highlightCurrent()
        }
        binding.btnHindi.setOnClickListener { 
            selectedLangCode = "hi"
            highlightCurrent()
        }
        binding.btnTelugu.setOnClickListener { 
            selectedLangCode = "te"
            highlightCurrent()
        }
        binding.btnTamil.setOnClickListener { 
            selectedLangCode = "ta"
            highlightCurrent()
        }
        binding.btnOdia.setOnClickListener { 
            selectedLangCode = "or"
            highlightCurrent()
        }
    }

    private fun applySelectedLanguage() {
        // Save language
        LanguageUtils.saveLanguage(this, selectedLangCode)

        // Apply immediately
        LanguageUtils.wrap(this, selectedLangCode)

        // Restart entire app from splash
        val intent = Intent(this, SplashActivity::class.java)
        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
        startActivity(intent)

        // Kill current activity stack
        finishAffinity()
    }
}
