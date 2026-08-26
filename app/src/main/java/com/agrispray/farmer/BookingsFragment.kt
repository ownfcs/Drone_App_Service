package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.farmer.databinding.FragmentBookingsBinding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REFRESH_INTERVAL_MS = 6000L

class BookingsFragment : Fragment() {

    private var _binding: FragmentBookingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var auth: FirebaseAuth
    private lateinit var bookingAdapter: BookingAdapter
    private val bookingList = mutableListOf<Booking>()
    private var currentFilter = "ALL"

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

        auth = FirebaseAuth.getInstance()

        setupAdapter()
        setupFilterTabs()

        // Polls while this tab is actually visible, so a status change made
        // from the DSP side shows up without switching tabs and back.
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    loadBookings()
                    delay(REFRESH_INTERVAL_MS)
                }
            }
        }
    }

    private fun setupAdapter() {
        bookingAdapter = BookingAdapter(
            bookings    = bookingList,
            onItemClick = { booking ->
                val intent = Intent(
                    requireContext(),
                    TrackingActivity::class.java
                )
                intent.putExtra("bookingId", booking.bookingId)
                intent.putExtra("dspName",   booking.dspName)
                intent.putExtra("crop",      booking.cropType)
                intent.putExtra("acres",     booking.acres)
                intent.putExtra("date",      booking.bookingDate)
                intent.putExtra("estimate",  booking.estimate)
                startActivity(intent)
            },
            onDeleteClick = { booking ->
                showDeleteDialog(booking)
            },
            onRebookClick = { booking ->
                rebookFarm(booking)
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

        binding.rvBookings.layoutManager =
            LinearLayoutManager(requireContext())
        binding.rvBookings.adapter = bookingAdapter
    }

    private fun setupFilterTabs() {
        updateTabUI("ALL")

        binding.btnAll.setOnClickListener {
            currentFilter = "ALL"
            updateTabUI("ALL")
            loadBookings()
        }
        binding.btnActive.setOnClickListener {
            currentFilter = "ACTIVE"
            updateTabUI("ACTIVE")
            loadBookings()
        }
        binding.btnCompleted.setOnClickListener {
            currentFilter = "COMPLETED"
            updateTabUI("COMPLETED")
            loadBookings()
        }
        binding.btnCancelled.setOnClickListener {
            currentFilter = "CANCELLED"
            updateTabUI("CANCELLED")
            loadBookings()
        }
    }

    private fun updateTabUI(selected: String) {
        val selectedBg = R.drawable.bg_tab_selected
        val normalBg   = R.drawable.bg_tab_normal

        binding.btnAll.setBackgroundResource(
            if (selected == "ALL") selectedBg else normalBg)
        binding.btnActive.setBackgroundResource(
            if (selected == "ACTIVE") selectedBg else normalBg)
        binding.btnCompleted.setBackgroundResource(
            if (selected == "COMPLETED") selectedBg else normalBg)
        binding.btnCancelled.setBackgroundResource(
            if (selected == "CANCELLED") selectedBg else normalBg)

        val selectedColor = resources.getColor(
            R.color.superbee_black, null)
        val normalColor   = resources.getColor(
            R.color.text_secondary, null)

        binding.btnAll.setTextColor(
            if (selected == "ALL") selectedColor else normalColor)
        binding.btnActive.setTextColor(
            if (selected == "ACTIVE") selectedColor else normalColor)
        binding.btnCompleted.setTextColor(
            if (selected == "COMPLETED") selectedColor else normalColor)
        binding.btnCancelled.setTextColor(
            if (selected == "CANCELLED") selectedColor else normalColor)
    }

    private var hasLoadedOnce = false

    private fun loadBookings() {
        val uid = auth.currentUser?.uid ?: return

        // Only show the loading state (and hide the list) on the very first
        // load — subsequent polling refreshes should update quietly instead
        // of flashing a spinner over whatever the user is looking at.
        if (!hasLoadedOnce) {
            binding.progressBookings.visibility = View.VISIBLE
            binding.containerEmpty.visibility   = View.GONE
            binding.rvBookings.visibility       = View.GONE
        }

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getMyBookings(uid)
                binding.progressBookings.visibility = View.GONE
                hasLoadedOnce = true

                if (response.isSuccessful) {
                    val allBookings = response.body() ?: emptyList()
                    
                    // Filter locally
                    val filteredList = when (currentFilter) {
                        "ACTIVE" -> allBookings.filter { 
                            it.status in listOf("REQUESTED", "CONFIRMED", "ON THE WAY", "IN PROGRESS") 
                        }
                        "COMPLETED" -> allBookings.filter { it.status == "COMPLETED" }
                        "CANCELLED" -> allBookings.filter { it.status == "CANCELLED" }
                        else -> allBookings
                    }

                    bookingList.clear()
                    bookingList.addAll(filteredList)
                    bookingAdapter.notifyDataSetChanged()

                    if (filteredList.isEmpty()) {
                        binding.containerEmpty.visibility = View.VISIBLE
                        binding.rvBookings.visibility     = View.GONE
                        binding.tvEmpty.text = when (currentFilter) {
                            "ACTIVE"    -> getString(R.string.no_active_bookings)
                            "COMPLETED" -> getString(R.string.no_completed_bookings)
                            "CANCELLED" -> getString(R.string.no_cancelled_bookings)
                            else        -> getString(R.string.no_bookings)
                        }
                    } else {
                        binding.containerEmpty.visibility = View.GONE
                        binding.rvBookings.visibility     = View.VISIBLE
                    }
                }
            } catch (e: Exception) {
                binding.progressBookings.visibility = View.GONE
                Toast.makeText(requireContext(), getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showDeleteDialog(booking: Booking) {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.delete_booking_title))
            .setMessage(getString(R.string.remove_booking_confirm))
            .setPositiveButton(getString(R.string.delete_action)) { _, _ ->
                deleteBooking(booking)
            }
            .setNegativeButton(getString(R.string.cancel_action), null)
            .show()
    }

    private fun deleteBooking(booking: Booking) {
        val bookingId = booking.bookingId ?: return
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.deleteBooking(bookingId)
                if (response.isSuccessful) {
                    Toast.makeText(requireContext(), getString(R.string.booking_deleted_msg), Toast.LENGTH_SHORT).show()
                    loadBookings() // Reload to update list and empty state
                } else {
                    Toast.makeText(requireContext(), getString(R.string.failed_to_delete), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun cancelBooking(booking: Booking) {
        val bookingId = booking.bookingId ?: return
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.updateBookingStatus(bookingId, "CANCELLED")
                if (response.isSuccessful) {
                    Toast.makeText(requireContext(), getString(R.string.order_cancelled_msg), Toast.LENGTH_SHORT).show()
                    loadBookings()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun rebookFarm(booking: Booking) {
        val intent = Intent(
            requireContext(),
            DspListActivity::class.java
        )
        intent.putExtra("farmId",   booking.farmId)
        intent.putExtra("farmName", booking.farmName)
        intent.putExtra("acres",    booking.acres)
        intent.putExtra("cropType", booking.cropType)
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}