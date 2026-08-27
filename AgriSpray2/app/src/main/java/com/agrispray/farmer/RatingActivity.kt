package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.agrispray.farmer.databinding.ActivityRatingBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class RatingActivity : BaseActivity() {

    private lateinit var binding: ActivityRatingBinding
    private var selectedStars = 0
    private var bookingId = ""
    private var dspId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRatingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bookingId = intent.getStringExtra("bookingId") ?: ""
        dspId = intent.getStringExtra("dspId") ?: ""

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
                Toast.makeText(this, getString(R.string.please_select_star_rating), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val feedback = binding.etFeedback.text.toString().trim()
            val farmerId = FirebaseAuth.getInstance().currentUser?.uid ?: return@setOnClickListener

            binding.btnSubmitRating.isEnabled = false
            binding.btnSubmitRating.text = "Submitting..."

            lifecycleScope.launch {
                try {
                    val request = RatingRequest(
                        bookingId = bookingId,
                        dspId = dspId,
                        farmerId = farmerId,
                        stars = selectedStars,
                        feedback = feedback
                    )

                    val response = RetrofitClient.api.submitRating(request)
                    if (response.isSuccessful) {
                        Toast.makeText(this@RatingActivity, "✅ Thank you for your feedback!", Toast.LENGTH_LONG).show()
                        startActivity(Intent(this@RatingActivity, HomeActivity::class.java))
                        finishAffinity()
                    } else {
                        throw Exception("API Error: ${response.code()}")
                    }
                } catch (e: Exception) {
                    binding.btnSubmitRating.isEnabled = true
                    binding.btnSubmitRating.text = "SUBMIT RATING"
                    Toast.makeText(this@RatingActivity, getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateStars(selected: Int, buttons: List<android.widget.Button>) {
        buttons.forEachIndexed { index, button ->
            button.text = if (index < selected) "⭐" else "☆"
        }
    }
}