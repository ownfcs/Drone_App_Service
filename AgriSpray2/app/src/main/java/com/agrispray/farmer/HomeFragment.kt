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
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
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

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupGreeting()
        setupCards()
        setupRecentBookings()

        // Check profile
        val uid = auth.currentUser?.uid ?: return
        ProfileCheckUtil.isProfileComplete(uid) { isComplete ->
            if (!isAdded) return@isProfileComplete
            activity?.runOnUiThread {
                _binding?.let { b ->
                    if (!isComplete) {
                        b.cardBookSpray.isEnabled = false
                        b.cardBookSpray.alpha = 0.4f
                        b.cardMyFarms.isEnabled = false
                        b.cardMyFarms.alpha = 0.4f
                        b.tvProfileWarning.visibility = View.VISIBLE
                    } else {
                        b.cardBookSpray.isEnabled = true
                        b.cardBookSpray.alpha = 1.0f
                        b.cardMyFarms.isEnabled = true
                        b.cardMyFarms.alpha = 1.0f
                        b.tvProfileWarning.visibility = View.GONE
                    }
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
                intent.putExtra("date",      booking.bookingDate)
                intent.putExtra("estimate",  booking.estimate)
                startActivity(intent)
            },
            onDeleteClick = { booking ->
                android.app.AlertDialog.Builder(requireContext())
                    .setTitle(getString(R.string.delete_booking_title))
                    .setMessage(getString(R.string.remove_from_history_confirm))
                    .setPositiveButton(getString(R.string.delete_action)) { _, _ ->
                        val bid = booking.bookingId ?: return@setPositiveButton
                        
                        lifecycleScope.launch {
                            try {
                                val response = RetrofitClient.api.deleteBooking(bid)
                                if (response.isSuccessful) {
                                    Toast.makeText(requireContext(), getString(R.string.deleted_from_history_msg), Toast.LENGTH_SHORT).show()
                                    loadRecentBookings()
                                } else {
                                    Toast.makeText(requireContext(), getString(R.string.failed_to_delete), Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(requireContext(), getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    .setNegativeButton(getString(R.string.cancel_action), null)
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
                    .setTitle(getString(R.string.cancel_booking_title))
                    .setMessage(getString(R.string.cancel_order_confirm))
                    .setPositiveButton(getString(R.string.cancel_order_btn)) { _, _ ->
                        cancelBooking(booking)
                    }
                    .setNegativeButton(getString(R.string.keep_it_btn), null)
                    .show()
            }
        )

        binding.rvRecentBookings.layoutManager =
            LinearLayoutManager(requireContext())
        binding.rvRecentBookings.adapter = bookingAdapter
    }

    private fun cancelBooking(booking: Booking) {
        val bookingId = booking.bookingId ?: return
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.updateBookingStatus(bookingId, "CANCELLED")
                if (response.isSuccessful) {
                    Toast.makeText(requireContext(), getString(R.string.order_cancelled_msg), Toast.LENGTH_SHORT).show()
                    loadRecentBookings()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadRecentBookings() {
        val uid = auth.currentUser?.uid ?: return

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getMyBookings(uid)
                if (response.isSuccessful) {
                    val allBookings = response.body() ?: emptyList()
                    val newList = allBookings.take(5) // Only last 5

                    // SAFETY CHECK: Only update UI if fragment is still attached
                    if (!isAdded) return@launch
                    
                    _binding?.let { b ->
                        bookingAdapter.setBookings(newList)
                        if (newList.isEmpty()) {
                            b.tvNoBookings.visibility = View.VISIBLE
                            b.rvRecentBookings.visibility = View.GONE
                        } else {
                            b.tvNoBookings.visibility = View.GONE
                            b.rvRecentBookings.visibility = View.VISIBLE
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("HOME_FRAGMENT", "Error loading bookings: ${e.message}")
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}