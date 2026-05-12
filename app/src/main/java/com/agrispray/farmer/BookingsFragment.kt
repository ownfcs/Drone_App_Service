package com.agrispray.farmer

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.farmer.databinding.FragmentBookingsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class  BookingsFragment : Fragment() {

    private var _binding: FragmentBookingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var bookingAdapter: BookingAdapter
    private val bookingList = mutableListOf<Booking>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        // Setup adapter with delete callback
        bookingAdapter = BookingAdapter(
            bookingList,
            onItemClick = { booking ->
                // Tap → go to tracking
                val intent = Intent(requireContext(), TrackingActivity::class.java)
                intent.putExtra("bookingId", booking.bookingId)
                intent.putExtra("dspName",   booking.dspName)
                intent.putExtra("crop",      booking.cropType)
                intent.putExtra("acres",     booking.acres)
                intent.putExtra("date",      booking.date)
                intent.putExtra("estimate",  booking.estimate)
                startActivity(intent)
            },
            onDeleteClick = { booking ->
                // Show confirmation dialog
                showDeleteDialog(booking)
            }
        )

        binding.rvBookings.layoutManager =
            LinearLayoutManager(requireContext())
        binding.rvBookings.adapter       = bookingAdapter
        binding.rvBookings.isNestedScrollingEnabled = false
    }

    override fun onResume() {
        super.onResume()
        loadBookings()
    }

    private fun loadBookings() {
        val uid = auth.currentUser?.uid ?: return

        binding.progressBookings.visibility = View.VISIBLE
        binding.tvEmpty.visibility          = View.GONE
        binding.rvBookings.visibility       = View.GONE

        db.collection("bookings")
            .whereEqualTo("farmerId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                binding.progressBookings.visibility = View.GONE

                val newList = mutableListOf<Booking>()
                for (doc in documents) {
                    val booking = doc.toObject(Booking::class.java)
                    newList.add(booking)
                }

                bookingAdapter.setBookings(newList)

                if (newList.isEmpty()) {
                    binding.tvEmpty.visibility    = View.VISIBLE
                    binding.rvBookings.visibility = View.GONE
                } else {
                    binding.tvEmpty.visibility    = View.GONE
                    binding.rvBookings.visibility = View.VISIBLE
                }
            }
            .addOnFailureListener { e ->
                binding.progressBookings.visibility = View.GONE
                binding.tvEmpty.visibility          = View.VISIBLE
                Toast.makeText(requireContext(),
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }

    private fun showDeleteDialog(booking: Booking) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Booking")
            .setMessage("Are you sure you want to delete booking with ${booking.dspName}?")
            .setPositiveButton("Delete") { _, _ ->
                deleteBooking(booking)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteBooking(booking: Booking) {
        db.collection("bookings")
            .document(booking.bookingId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(requireContext(),
                    "🗑 Booking deleted", Toast.LENGTH_SHORT).show()
                loadBookings()
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(),
                    "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}