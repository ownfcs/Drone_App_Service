package com.agrispray.farmer

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.farmer.databinding.ActivityPaymentHistoryBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaymentHistoryActivity : BaseActivity() {

    private lateinit var binding: ActivityPaymentHistoryBinding
    private lateinit var adapter: PaymentHistoryAdapter

    private var allPayments = listOf<Payment>()
    private var selectedMonthKey = "ALL" // "ALL" or "yyyy-MM"

    private val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    private val monthLabelFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = PaymentHistoryAdapter(mutableListOf())
        binding.rvPayments.layoutManager = LinearLayoutManager(this)
        binding.rvPayments.adapter = adapter

        loadPayments()
    }

    private fun loadPayments() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        binding.progressPayments.visibility = View.VISIBLE
        binding.rvPayments.visibility = View.GONE
        binding.tvEmpty.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getMyPayments(uid)
                binding.progressPayments.visibility = View.GONE

                if (response.isSuccessful) {
                    allPayments = response.body() ?: emptyList()
                    buildMonthFilters()
                    applyFilter()
                } else {
                    Toast.makeText(this@PaymentHistoryActivity, getString(R.string.failed_load_payment_history), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                binding.progressPayments.visibility = View.GONE
                Toast.makeText(this@PaymentHistoryActivity, getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ── Month filter chips ──────────────────────────────────────

    private fun buildMonthFilters() {
        // Distinct "yyyy-MM" keys present in the data, newest first
        val monthKeys = allPayments
            .filter { it.createdAt > 0 }
            .map { monthKeyFormat.format(Date(it.createdAt)) }
            .distinct()
            .sortedDescending()

        binding.monthFilterContainer.removeAllViews()
        addChip("All", "ALL")
        for (key in monthKeys) {
            val label = monthLabelFormat.format(monthKeyFormat.parse(key)!!)
            addChip(label, key)
        }
    }

    private fun addChip(label: String, key: String) {
        val chip = TextView(this).apply {
            text = label
            tag = key
            textSize = 13f
            setPadding(32, 16, 32, 16)
            val params = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.marginEnd = 16
            layoutParams = params
            setOnClickListener {
                selectedMonthKey = key
                applyFilter()
            }
        }
        binding.monthFilterContainer.addView(chip)
        styleChip(chip, key)
    }

    private fun styleChip(chip: TextView, key: String) {
        val isSelected = key == selectedMonthKey
        chip.setBackgroundResource(if (isSelected) R.drawable.bg_chip_selected else R.drawable.bg_chip_unselected)
        chip.setTextColor(Color.parseColor(if (isSelected) "#FFFFFF" else "#455A64"))
    }

    // ── Filtering ────────────────────────────────────────────────

    private fun applyFilter() {
        // Re-style all chips based on current selection
        for (i in 0 until binding.monthFilterContainer.childCount) {
            val chip = binding.monthFilterContainer.getChildAt(i) as? TextView ?: continue
            val key = chip.tag as? String ?: continue
            styleChip(chip, key)
        }

        val filtered = if (selectedMonthKey == "ALL") {
            allPayments
        } else {
            allPayments.filter {
                it.createdAt > 0 && monthKeyFormat.format(Date(it.createdAt)) == selectedMonthKey
            }
        }

        adapter.setPayments(filtered)
        binding.tvPaymentCount.text = filtered.size.toString()
        binding.tvTotalPaid.text = "₹${"%.0f".format(filtered.sumOf { it.amount })}"

        if (filtered.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.rvPayments.visibility = View.GONE
        } else {
            binding.tvEmpty.visibility = View.GONE
            binding.rvPayments.visibility = View.VISIBLE
        }
    }
}
