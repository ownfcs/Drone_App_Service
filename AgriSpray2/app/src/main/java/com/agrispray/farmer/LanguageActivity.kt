package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.agrispray.farmer.databinding.ActivityLanguageBinding

class LanguageActivity : BaseActivity() {

    private lateinit var binding: ActivityLanguageBinding
    private var selectedLanguageCode = "en"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLanguageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Get current saved language
        selectedLanguageCode = LanguageUtils.getSavedLanguage(this)

        // Setup language buttons
        setupLanguageButtons()

        // Apply button
        binding.btnApplyLanguage.setOnClickListener {
            applyLanguage()
        }
    }

    private fun setupLanguageButtons() {
        val buttons = listOf(
            Pair(binding.btnEnglish, "en"),
            Pair(binding.btnHindi,   "hi"),
            Pair(binding.btnTelugu,  "te"),
            Pair(binding.btnTamil,   "ta"),
            Pair(binding.btnOdia,    "or")
        )

        buttons.forEach { (button, code) ->
            // Highlight current selected language
            if (code == selectedLanguageCode) {
                button.setBackgroundResource(R.drawable.bg_button_green)
                button.setTextColor(
                    resources.getColor(android.R.color.white, null)
                )
            }

            button.setOnClickListener {
                // Update selected code
                selectedLanguageCode = code

                // Reset ALL buttons to white
                buttons.forEach { (btn, _) ->
                    btn.setBackgroundResource(R.drawable.bg_card_white)
                    btn.setTextColor(
                        resources.getColor(android.R.color.black, null)
                    )
                }

                // Highlight only clicked button
                button.setBackgroundResource(R.drawable.bg_button_green)
                button.setTextColor(
                    resources.getColor(android.R.color.white, null)
                )

                // Show which language is selected
                val langName = when (code) {
                    "en" -> "English"
                    "hi" -> "Hindi"
                    "te" -> "Telugu"
                    "ta" -> "Tamil"
                    "or" -> "Odia"
                    else -> "English"
                }
                Toast.makeText(
                    this,
                    "Selected: $langName",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun applyLanguage() {
        // Save language
        LanguageUtils.saveLanguage(this, selectedLanguageCode)

        Toast.makeText(
            this,
            getString(R.string.language_changed),
            Toast.LENGTH_SHORT
        ).show()

        // Restart app to apply language
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }
}