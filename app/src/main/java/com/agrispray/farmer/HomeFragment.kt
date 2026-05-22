package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.farmer.databinding.FragmentHomeBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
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
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        setupGreeting()
        setupCards()
        setupRecentBookings()

        // Check profile
        val uid = auth.currentUser?.uid ?: return
        ProfileCheckUtil.isProfileComplete(uid) { isComplete ->
            activity?.runOnUiThread {
                if (!isComplete) {
                    binding.cardBookSpray.isEnabled  = false
                    binding.cardBookSpray.alpha      = 0.4f
                    binding.cardMyFarms.isEnabled    = false
                    binding.cardMyFarms.alpha        = 0.4f
                    binding.tvProfileWarning.visibility = View.VISIBLE
                } else {
                    binding.cardBookSpray.isEnabled  = true
                    binding.cardBookSpray.alpha      = 1.0f
                    binding.cardMyFarms.isEnabled    = true
                    binding.cardMyFarms.alpha        = 1.0f
                    binding.tvProfileWarning.visibility = View.GONE
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadRecentBookings()
    }

    private fun setupGreeting() {
        val hour = java.util.Calendar.getInstance()
            .get(java.util.Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 12 -> getString(R.string.good_morning)
            hour < 17 -> getString(R.string.good_afternoon)
            else      -> getString(R.string.good_evening)
        }
        binding.tvGreeting.text =
            "${getString(R.string.hello_farmer)}\n$greeting"
    }

    private fun setupCards() {
        // Book a Spray
        binding.cardBookSpray.setOnClickListener {
            startActivity(
                Intent(requireContext(), DspListActivity::class.java)
            )
        }

        // My Farms
        binding.cardMyFarms.setOnClickListener {
            startActivity(
                Intent(requireContext(), FarmSetupActivity::class.java)
            )
        }
    }

    private fun setupRecentBookings() {
        bookingAdapter = BookingAdapter(
            bookings      = bookingList,
            onItemClick   = { booking ->
                val intent = Intent(requireContext(),
                    TrackingActivity::class.java)
                intent.putExtra("bookingId", booking.bookingId)
                intent.putExtra("dspName",   booking.dspName)
                intent.putExtra("crop",      booking.cropType)
                intent.putExtra("acres",     booking.acres)
                intent.putExtra("date",      booking.date)
                intent.putExtra("estimate",  booking.estimate)
                startActivity(intent)
            },
            onDeleteClick = { booking ->
                android.app.AlertDialog.Builder(requireContext())
                    .setTitle("Delete Booking")
                    .setMessage("Remove from history?")
                    .setPositiveButton("Delete") { _, _ ->
                        db.collection("bookings")
                            .document(booking.bookingId)
                            .delete()
                            .addOnSuccessListener {
                                bookingAdapter.removeBooking(booking)
                                Toast.makeText(requireContext(),
                                    "🗑 Deleted",
                                    Toast.LENGTH_SHORT).show()
                                loadRecentBookings()
                            }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            },
            onRebookClick = { booking ->
                android.util.Log.d("REBOOK",
                    "Rebooking farm: ${booking.farmName}")

                val intent = Intent(requireContext(),
                    DspListActivity::class.java)
                intent.putExtra("farmId",   booking.farmId)
                intent.putExtra("farmName", booking.farmName)
                intent.putExtra("acres",    booking.acres)
                intent.putExtra("cropType", booking.cropType)
                startActivity(intent)
            },
            onCancelClick = { booking ->
                android.app.AlertDialog.Builder(requireContext())
                    .setTitle("Cancel Booking")
                    .setMessage("Are you sure you want to cancel this order?\nYou can rebook anytime.")
                    .setPositiveButton("Cancel Order") { _, _ ->
                        cancelBooking(booking)
                    }
                    .setNegativeButton("Keep It", null)
                    .show()
            }
        )

        binding.rvRecentBookings.layoutManager =
            LinearLayoutManager(requireContext())
        binding.rvRecentBookings.adapter = bookingAdapter
    }

    private fun cancelBooking(booking: Booking) {
        db.collection("bookings")
            .document(booking.bookingId)
            .update("status", "CANCELLED")
            .addOnSuccessListener {
                bookingAdapter.notifyDataSetChanged()
                Toast.makeText(requireContext(),
                    "❌ Order cancelled",
                    Toast.LENGTH_SHORT).show()
                loadRecentBookings()
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(),
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadRecentBookings() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("bookings")
            .whereEqualTo("farmerId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(5)  // Show only last 5 on home
            .get()
            .addOnSuccessListener { documents ->
                val newList = mutableListOf<Booking>()
                for (doc in documents) {
                    try {
                        val booking = Booking.fromSnapshot(doc)
                        newList.add(booking)
                    } catch (e: Exception) {
                        android.util.Log.e("HOME_FRAGMENT", "Error parsing booking: ${e.message}")
                    }
                }

                bookingAdapter.setBookings(newList)

                if (newList.isEmpty()) {
                    binding.tvNoBookings.visibility = View.VISIBLE
                    binding.rvRecentBookings.visibility = View.GONE
                } else {
                    binding.tvNoBookings.visibility = View.GONE
                    binding.rvRecentBookings.visibility = View.VISIBLE
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(),
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}