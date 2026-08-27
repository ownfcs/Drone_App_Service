package com.agrispray.dsp

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.agrispray.dsp.databinding.ItemBookingBinding

class DspBookingAdapter(
    private val bookings: MutableList<Booking>,
    private val onItemClick   : (Booking) -> Unit,
    private val onDeleteClick : (Booking) -> Unit = {}
) : RecyclerView.Adapter<DspBookingAdapter.ViewHolder>() {

    // Track if delete buttons should show
    var showDeleteButton = false

    inner class ViewHolder(private val binding: ItemBookingBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(booking: Booking) {
            val context = binding.root.context
            
            val fName = booking.farmerName ?: ""
            binding.tvFarmerInfo.text =
                "👤 ${fName.ifEmpty { context.getString(R.string.not_provided) }}"
            
            // Show Order Received Time
            val rawCreatedAt = booking.createdAt ?: ""
            // Extract just the time if it's a full timestamp (YYYY-MM-DD HH:MM:SS)
            val displayTime = if (rawCreatedAt.contains(" ")) {
                try {
                    val timePart = rawCreatedAt.split(" ")[1] // HH:MM:SS
                    if (timePart.length >= 5) timePart.substring(0, 5) else timePart // HH:MM
                } catch (e: Exception) { "--:--" }
            } else if (rawCreatedAt.isNotEmpty()) {
                rawCreatedAt
            } else {
                "Just Now"
            }
            binding.tvOrderTime.text = "Order Time: $displayTime"

            binding.tvCrop.text     = booking.cropType ?: "N/A"
            binding.tvAcres.text    = booking.getAcresDisplay()
            
            // Show Service/Spray Date
            val displayDate = booking.bookingDate ?: booking.date
            binding.tvDate.text = if (displayDate.isNullOrEmpty()) "Today" else displayDate

            binding.tvTime.text     = context.getString(R.string.time_label) + (booking.timeSlot ?: "N/A")
            binding.tvChemical.text = context.getString(R.string.chemical_label) + (booking.chemical ?: "N/A")
            binding.tvEstimate.text = "₹${"%.0f".format(booking.estimate ?: 0.0)}"

            // Status with color + emoji
            val bStatus = booking.status ?: "REQUESTED"
            val statusEmoji = when (bStatus) {
                "REQUESTED"   -> "⏳ " + context.getString(R.string.status_requested)
                "CONFIRMED"   -> "✅ " + context.getString(R.string.status_confirmed)
                "ON THE WAY"  -> "🚗 " + context.getString(R.string.status_on_way)
                "IN PROGRESS" -> "🚁 " + context.getString(R.string.status_in_progress)
                "COMPLETED"   -> "🎉 " + context.getString(R.string.status_completed)
                "CANCELLED"   -> "❌ " + context.getString(R.string.status_cancelled)
                else          -> bStatus
            }
            binding.tvStatus.text = statusEmoji

            val statusColor = when (bStatus) {
                "REQUESTED"   -> "#E3F2FD" // Light Blue
                "CONFIRMED"   -> "#E8F5E9" // Light Green
                "ON THE WAY"  -> "#F3E5F5" // Light Purple
                "IN PROGRESS" -> "#FFF3E0" // Light Orange
                "COMPLETED"   -> "#C8E6C9" // Green
                "CANCELLED"   -> "#FFEBEE" // Light Red
                else          -> "#F5F5F5"
            }
            val textCol = when (bStatus) {
                "REQUESTED"   -> "#1565C0"
                "CONFIRMED"   -> "#2E7D32"
                "ON THE WAY"  -> "#7B1FA2"
                "IN PROGRESS" -> "#E65100"
                "COMPLETED"   -> "#1B5E20"
                "CANCELLED"   -> "#C62828"
                else          -> "#757575"
            }
            binding.tvStatus.background.setTint(Color.parseColor(statusColor))
            binding.tvStatus.setTextColor(Color.parseColor(textCol))
            binding.viewStripe.setBackgroundColor(Color.parseColor(textCol))

            // Show delete only in History tab
            if (showDeleteButton &&
                (bStatus == "COMPLETED" ||
                        bStatus == "CANCELLED")) {
                binding.btnDeleteHistory.visibility = View.VISIBLE
                binding.btnDeleteHistory.setOnClickListener {
                    onDeleteClick(booking)
                }
            } else {
                binding.btnDeleteHistory.visibility = View.GONE
            }

            binding.root.setOnClickListener { onItemClick(booking) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemBookingBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(bookings[position])
    }

    override fun getItemCount() = bookings.size

    fun setBookings(newList: List<Booking>) {
        bookings.clear()
        bookings.addAll(newList)
        notifyDataSetChanged()
    }

    fun removeBooking(booking: Booking) {
        val index = bookings.indexOfFirst {
            it.bookingId == booking.bookingId
        }
        if (index != -1) {
            bookings.removeAt(index)
            notifyItemRemoved(index)
        }
    }
}
