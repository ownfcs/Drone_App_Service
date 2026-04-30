package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.agrispray.farmer.databinding.ActivityRatingBinding

class RatingActivity : BaseActivity() {

    private lateinit var binding: ActivityRatingBinding
    private var selectedStars = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRatingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Star buttons
        val starButtons = listOf(
            binding.star1,
            binding.star2,
            binding.star3,
            binding.star4,
            binding.star5
        )

        starButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                selectedStars = index + 1
                updateStars(selectedStars, starButtons)
                binding.tvRatingLabel.text = when (selectedStars) {
                    1 -> "😞 Poor"
                    2 -> "😐 Fair"
                    3 -> "🙂 Good"
                    4 -> "😊 Very Good"
                    5 -> "🤩 Excellent!"
                    else -> ""
                }
            }
        }

        // Submit rating
        binding.btnSubmitRating.setOnClickListener {
            if (selectedStars == 0) {
                Toast.makeText(this,
                    "Please select a star rating", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val feedback = binding.etFeedback.text.toString().trim()

            // Firebase save comes in Step 9
            Toast.makeText(this,
                "Thank you for your $selectedStars⭐ rating!", Toast.LENGTH_LONG).show()

            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }
    }

    private fun updateStars(selected: Int, buttons: List<android.widget.Button>) {
        buttons.forEachIndexed { index, button ->
            button.text = if (index < selected) "⭐" else "☆"
        }
    }
}