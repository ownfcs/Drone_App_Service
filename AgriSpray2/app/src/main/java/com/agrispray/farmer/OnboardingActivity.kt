package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.agrispray.farmer.databinding.ActivityOnboardingBinding

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding

    data class OnboardingPage(
        val image      : Int,
        val title      : String,
        val description: String,
        val bgColor    : String
    )

    private val pages by lazy {
        listOf(
            OnboardingPage(
                image       = R.drawable.onboard_1,
                title       = getString(R.string.onboard_title_1),
                description = getString(R.string.onboard_desc_1),
                bgColor     = "#0D1B2A"
            ),
            OnboardingPage(
                image       = R.drawable.onboard_2,
                title       = getString(R.string.onboard_title_2),
                description = getString(R.string.onboard_desc_2),
                bgColor     = "#0D1B2A"
            ),
            OnboardingPage(
                image       = R.drawable.onboard_3,
                title       = getString(R.string.onboard_title_3),
                description = getString(R.string.onboard_desc_3),
                bgColor     = "#0D1B2A"
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Check if onboarding already shown
        val prefs = getSharedPreferences("agrispray_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("onboarding_done", false)) {
            goToLogin()
            return
        }

        setupViewPager()
        setupButtons()
    }

    private fun setupViewPager() {
        val adapter = OnboardingAdapter(pages)
        binding.viewPager.adapter = adapter

        // Dot indicators
        updateDots(0)

        binding.viewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    updateDots(position)
                    if (position == pages.size - 1) {
                        binding.btnNext.text     = getString(R.string.get_started)
                        binding.btnSkip.visibility = View.GONE
                    } else {
                        binding.btnNext.text     = getString(R.string.next)
                        binding.btnSkip.visibility = View.VISIBLE
                    }
                }
            }
        )
    }

    private fun setupButtons() {
        binding.btnNext.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < pages.size - 1) {
                binding.viewPager.currentItem = current + 1
            } else {
                finishOnboarding()
            }
        }

        binding.btnSkip.setOnClickListener {
            finishOnboarding()
        }

        binding.btnLogin.setOnClickListener {
            finishOnboarding()
        }
    }

    private fun updateDots(position: Int) {
        binding.dotsLayout.removeAllViews()
        pages.forEachIndexed { index, _ ->
            val dot = View(this)
            val size  = if (index == position) 24 else 8
            val params = LinearLayout.LayoutParams(
                dpToPx(size), dpToPx(8)
            )
            params.setMargins(dpToPx(4), 0, dpToPx(4), 0)
            dot.layoutParams = params
            dot.background  = if (index == position)
                resources.getDrawable(R.drawable.dot_active, null)
            else
                resources.getDrawable(R.drawable.dot_inactive, null)
            binding.dotsLayout.addView(dot)
        }
    }

    private fun finishOnboarding() {
        getSharedPreferences("agrispray_prefs", MODE_PRIVATE)
            .edit()
            .putBoolean("onboarding_done", true)
            .apply()
        goToLogin()
    }

    private fun goToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    // ViewPager Adapter
    inner class OnboardingAdapter(
        private val items: List<OnboardingPage>
    ) : RecyclerView.Adapter<OnboardingAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val image  : ImageView = view.findViewById(R.id.iv_onboard)
            val title  : TextView  = view.findViewById(R.id.tv_title)
            val desc   : TextView  = view.findViewById(R.id.tv_desc)
        }

        override fun onCreateViewHolder(
            parent: ViewGroup, viewType: Int
        ): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_onboarding, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.image.setImageResource(item.image)
            holder.title.text = item.title
            holder.desc.text  = item.description
        }

        override fun getItemCount() = items.size
    }
}