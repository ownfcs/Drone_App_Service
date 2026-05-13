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
    private val onRebookClick : (Booking) -> Unit = {}
) : RecyclerView.Adapter<BookingAdapter.ViewHolder>() {

    inner class ViewHolder(
        private val binding: ItemBookingBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(booking: Booking) {

            // DSP name
            binding.tvDspName.text  = "🚁 ${booking.dspName}"

            // Farm + crop
            binding.tvFarmCrop.text =
                "${booking.farmName.ifEmpty { "Farm" }} • ${booking.cropType}"

            // Acres + amount
            binding.tvAcres.text    = "${booking.acres} acres"
            binding.tvAmount.text   = "₹${"%.0f".format(booking.estimate)}"

            // Date
            binding.tvDate.text     = booking.date

            // Status badge
            val (statusText, statusColor, statusBg) =
                getStatusStyle(booking.status)
            binding.tvStatus.text = statusText
            binding.tvStatus.setTextColor(Color.parseColor(statusColor))
            binding.tvStatus.setBackgroundColor(
                Color.parseColor(statusBg)
            )

            // Show rebook button only for completed/cancelled
            if (booking.status == "COMPLETED" ||
                booking.status == "CANCELLED") {
                binding.btnRebook.visibility  = View.VISIBLE
                binding.btnDelete.visibility  = View.VISIBLE
            } else {
                binding.btnRebook.visibility  = View.GONE
                binding.btnDelete.visibility  = View.GONE
            }

            // Tap row → tracking
            binding.root.setOnClickListener {
                onItemClick(booking)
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
            return when (status) {
                "REQUESTED"   -> Triple(
                    "⏳ Requested",   "#1565C0", "#E3F2FD"
                )
                "CONFIRMED"   -> Triple(
                    "✅ Confirmed",   "#2E7D32", "#E8F5E9"
                )
                "ON THE WAY"  -> Triple(
                    "🚗 On The Way",  "#6A1B9A", "#F3E5F5"
                )
                "IN PROGRESS" -> Triple(
                    "🚁 In Progress", "#E65100", "#FFF3E0"
                )
                "COMPLETED"   -> Triple(
                    "🎉 Completed",   "#1B5E20", "#F1F8E9"
                )
                "CANCELLED"   -> Triple(
                    "❌ Cancelled",   "#B71C1C", "#FFEBEE"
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