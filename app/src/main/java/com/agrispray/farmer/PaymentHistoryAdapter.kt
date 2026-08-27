package com.agrispray.farmer

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.agrispray.farmer.databinding.ItemPaymentHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaymentHistoryAdapter(
    private val payments: MutableList<Payment>
) : RecyclerView.Adapter<PaymentHistoryAdapter.ViewHolder>() {

    inner class ViewHolder(
        private val binding: ItemPaymentHistoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(payment: Payment) {
            val context = itemView.context
            val lang = LanguageUtils.getSavedLanguage(context)

            binding.tvDspName.text = "🚁 ${LanguageUtils.localizeDynamicText(payment.dspName, lang)}"
            binding.tvAmount.text = "₹${"%.0f".format(payment.amount)}"

            binding.tvCropAcres.text = if (payment.cropType.isNotEmpty() && payment.acres.isNotEmpty()) {
                "${LanguageUtils.localizeDynamicText(payment.cropType, lang)} • ${payment.acres} ${context.getString(R.string.acres_short)}"
            } else {
                ""
            }

            binding.tvMethod.text = when (payment.method) {
                "Cash" -> "💵 ${context.getString(R.string.cash)}"
                else -> "💳 ${context.getString(R.string.online)}"
            }

            binding.tvDate.text = if (payment.createdAt > 0) {
                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                    .format(Date(payment.createdAt))
            } else {
                ""
            }

            val (statusText, statusColor, statusBg) = getStatusStyle(payment.status, context)
            binding.tvStatus.text = statusText
            binding.tvStatus.setTextColor(Color.parseColor(statusColor))
            binding.tvStatus.setBackgroundColor(Color.parseColor(statusBg))
        }

        private fun getStatusStyle(status: String, context: android.content.Context): Triple<String, String, String> {
            return when (status) {
                "SUCCESS" -> Triple("✅ ${context.getString(R.string.paid)}", "#1B5E20", "#F1F8E9")
                "CASH_PENDING" -> Triple("🕒 ${context.getString(R.string.cash_pending)}", "#E65100", "#FFF3E0")
                else -> Triple(status, "#757575", "#F5F5F5")
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPaymentHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(payments[position])

    override fun getItemCount() = payments.size

    fun setPayments(newList: List<Payment>) {
        payments.clear()
        payments.addAll(newList)
        notifyDataSetChanged()
    }
}
