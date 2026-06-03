package com.agrispray.farmer

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.agrispray.farmer.databinding.ItemBookingBinding

class BookingAdapter(
    private val bookings      : MutableList<Booking>,
    private val onItemClick   : (Booking) -> Unit,
    private val onDeleteClick : (Booking) -> Unit = {},
    private val onRebookClick : (Booking) -> Unit = {},
    private val onCancelClick : (Booking) -> Unit = {}  // ← NEW
) : RecyclerView.Adapter<BookingAdapter.ViewHolder>() {

    inner class ViewHolder(
        private val binding: ItemBookingBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(booking: Booking) {
            val context = itemView.context
            
            // Transliterate/Localize DSP Name
            val lang = LanguageUtils.getSavedLanguage(context)
            binding.tvDspName.text = "🚁 ${LanguageUtils.localizeDynamicText(booking.dspName ?: "", lang)}"

            // Localize Farm Name if it's the default "Farm" or empty
            val bFarmName = booking.farmName ?: ""
            val localizedFarmName = if (bFarmName.isEmpty() || bFarmName.equals("Farm", ignoreCase = true)) {
                context.getString(R.string.farm_label)
            } else {
                LanguageUtils.localizeDynamicText(bFarmName, lang)
            }

            binding.tvFarmCrop.text = "$localizedFarmName • ${booking.getLocalizedCrop(context)}"
            binding.tvAcres.text    = "${booking.acres ?: 0.0} ${context.getString(R.string.acres_short)}"
            binding.tvAmount.text   = "₹${"%.0f".format(booking.estimate ?: 0.0)}"
            binding.tvDate.text     = booking.bookingDate ?: ""

            val (statusText, statusColor, statusBg) =
                getStatusStyle(booking.status ?: "REQUESTED")
            binding.tvStatus.text = statusText
            binding.tvStatus.setTextColor(Color.parseColor(statusColor))
            binding.tvStatus.setBackgroundColor(
                Color.parseColor(statusBg))

            // Show action buttons based on status
            val bStatus = booking.status ?: "REQUESTED"
            if (bStatus == "REQUESTED") {
                // Show Cancel button for REQUESTED orders
                binding.btnRebook.visibility = View.GONE
                binding.btnDelete.visibility = View.GONE
                binding.btnCancel.visibility = View.VISIBLE  // ← NEW
            } else if (bStatus == "COMPLETED" ||
                bStatus == "CANCELLED") {
                // Show Rebook and Delete for completed/cancelled
                binding.btnRebook.visibility = View.VISIBLE
                binding.btnDelete.visibility = View.VISIBLE
                binding.btnCancel.visibility = View.GONE
            } else {
                // No buttons for CONFIRMED, ON_WAY, IN_PROGRESS
                binding.btnRebook.visibility = View.GONE
                binding.btnDelete.visibility = View.GONE
                binding.btnCancel.visibility = View.GONE
            }

            // Tap row → tracking
            binding.root.setOnClickListener {
                onItemClick(booking)
            }

            // Cancel button
            binding.btnCancel.setOnClickListener {
                onCancelClick(booking)
            }

            // Rebook
            binding.btnRebook.setOnClickListener {
                onRebookClick(booking)
            }

            // Delete
            binding.btnDelete.setOnClickListener {
                onDeleteClick(booking)
            }
        }

        private fun getStatusStyle(
            status: String
        ): Triple<String, String, String> {
            val context = itemView.context
            return when (status) {
                "REQUESTED"   -> Triple(
                    "⏳ ${context.getString(R.string.status_requested)}",   "#1565C0", "#E3F2FD"
                )
                "CONFIRMED"   -> Triple(
                    "✅ ${context.getString(R.string.status_confirmed)}",   "#2E7D32", "#E8F5E9"
                )
                "ON THE WAY"  -> Triple(
                    "🚗 ${context.getString(R.string.status_on_way)}",  "#6A1B9A", "#F3E5F5"
                )
                "IN PROGRESS" -> Triple(
                    "🚁 ${context.getString(R.string.status_in_progress)}", "#E65100", "#FFF3E0"
                )
                "COMPLETED"   -> Triple(
                    "🎉 ${context.getString(R.string.status_completed)}",   "#1B5E20", "#F1F8E9"
                )
                "CANCELLED"   -> Triple(
                    "❌ ${context.getString(R.string.status_cancelled)}",   "#B71C1C", "#FFEBEE"
                )
                else          -> Triple(
                    status,           "#757575", "#F5F5F5"
                )
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {
        val binding = ItemBookingBinding.inflate(
            LayoutInflater.from(parent.context),
            parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) = holder.bind(bookings[position])

    override fun getItemCount() = bookings.size

    fun setBookings(newList: List<Booking>) {
        bookings.clear()
        bookings.addAll(newList)
        notifyDataSetChanged()
    }

    fun removeBooking(booking: Booking) {
        val idx = bookings.indexOfFirst {
            it.bookingId == booking.bookingId
        }
        if (idx != -1) {
            bookings.removeAt(idx)
            notifyItemRemoved(idx)
        }
    }
}