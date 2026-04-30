package com.agrispray.farmer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.agrispray.farmer.databinding.ItemBookingBinding

class BookingAdapter(
    private val bookings: MutableList<Booking>,
    private val onItemClick: (Booking) -> Unit,
    private val onDeleteClick: (Booking) -> Unit
) : RecyclerView.Adapter<BookingAdapter.ViewHolder>() {

    inner class ViewHolder(private val binding: ItemBookingBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(booking: Booking) {
            binding.tvDspName.text  = booking.dspName
            binding.tvCrop.text     = "${binding.root.context.getString(R.string.crop_label)}${booking.cropType}"
            binding.tvDate.text     = "${binding.root.context.getString(R.string.date_label)}${booking.date}"
            binding.tvAcres.text    = "${booking.acres} ${binding.root.context.getString(R.string.acres_short)}"
            binding.tvStatus.text   = booking.status
            binding.tvEstimate.text = "₹${"%.0f".format(booking.estimate)}"

            // Status color
            val color = when (booking.status) {
                "REQUESTED"   -> "#1565C0"
                "CONFIRMED"   -> "#2E7D32"
                "ON THE WAY"  -> "#6A1B9A"
                "IN PROGRESS" -> "#00838F"
                "COMPLETED"   -> "#1B5E20"
                "CANCELLED"   -> "#B71C1C"
                else          -> "#757575"
            }
            binding.tvStatus.setTextColor(
                android.graphics.Color.parseColor(color)
            )

            // Tap to track
            binding.root.setOnClickListener {
                onItemClick(booking)
            }

            // Delete button
            binding.btnDeleteBooking.setOnClickListener {
                onDeleteClick(booking)
            }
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

    fun setBookings(newBookings: List<Booking>) {
        bookings.clear()
        bookings.addAll(newBookings)
        notifyDataSetChanged()
    }
}