package com.agrispray.dsp

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.agrispray.dsp.databinding.FragmentJobsBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REFRESH_INTERVAL_MS = 6000L

class JobsFragment : Fragment() {

    private var _binding: FragmentJobsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: DspBookingAdapter
    private val auth = FirebaseAuth.getInstance()

    private var currentFilter = "ACTIVE" // ACTIVE, NEW, COMPLETED

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJobsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupTabs()

        // Polls while this tab is actually visible, so a new/updated booking
        // shows up without switching tabs and back.
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    loadBookings()
                    delay(REFRESH_INTERVAL_MS)
                }
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = DspBookingAdapter(mutableListOf(), 
            onItemClick = { booking ->
                val intent = Intent(requireContext(), BookingDetailActivityDSP::class.java)
                intent.putExtra("bookingId", booking.bookingId)
                startActivity(intent)
            },
            onDeleteClick = { booking ->
                deleteBooking(booking)
            }
        )
        binding.rvJobs.layoutManager = LinearLayoutManager(requireContext())
        binding.rvJobs.adapter = adapter
    }

    private fun setupTabs() {
        binding.btnTabActive.setOnClickListener {
            updateTabs("ACTIVE")
            loadBookings()
        }
        binding.btnTabNew.setOnClickListener {
            updateTabs("NEW")
            loadBookings()
        }
        binding.btnTabCompleted.setOnClickListener {
            updateTabs("COMPLETED")
            loadBookings()
        }
    }

    private fun updateTabs(filter: String) {
        currentFilter = filter
        
        // Reset styles
        val white = android.graphics.Color.WHITE
        val primary = resources.getColor(R.color.green_dark, null)
        val trans = android.graphics.Color.TRANSPARENT

        binding.btnTabActive.setBackgroundColor(if (filter == "ACTIVE") white else trans)
        binding.btnTabActive.setTextColor(if (filter == "ACTIVE") primary else white)

        binding.btnTabNew.setBackgroundColor(if (filter == "NEW") white else trans)
        binding.btnTabNew.setTextColor(if (filter == "NEW") primary else white)

        binding.btnTabCompleted.setBackgroundColor(if (filter == "COMPLETED") white else trans)
        binding.btnTabCompleted.setTextColor(if (filter == "COMPLETED") primary else white)
        
        adapter.showDeleteButton = (filter == "COMPLETED")
    }

    private var hasLoadedOnce = false

    private fun loadBookings() {
        val uid = auth.currentUser?.uid ?: return

        // Only show the loading state (and hide the list) on the very first
        // load — subsequent polling refreshes should update quietly instead
        // of flashing a spinner over whatever the operator is looking at.
        if (!hasLoadedOnce) {
            _binding?.let { b ->
                b.progressJobs.visibility = View.VISIBLE
                b.rvJobs.visibility = View.GONE
                b.emptyStateLayout.visibility = View.GONE
            }
        }

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getDspJobs(uid)

                // SAFETY CHECK: Only update UI if fragment is still attached
                if (!isAdded) return@launch

                _binding?.let { b ->
                    b.progressJobs.visibility = View.GONE
                    hasLoadedOnce = true

                    if (response.isSuccessful) {
                        val allJobs = response.body() ?: emptyList()
                        
                        // Filter locally based on status
                        val filteredJobs = when (currentFilter) {
                            "NEW" -> allJobs.filter { it.status == "REQUESTED" }
                            "COMPLETED" -> allJobs.filter { it.status == "COMPLETED" || it.status == "CANCELLED" }
                            else -> allJobs.filter { it.status in listOf("CONFIRMED", "ON THE WAY", "IN PROGRESS") }
                        }

                        adapter.setBookings(filteredJobs)

                        if (filteredJobs.isEmpty()) {
                            b.tvEmpty.text = when (currentFilter) {
                                "NEW" -> getString(R.string.no_new_bookings)
                                "COMPLETED" -> getString(R.string.no_history)
                                else -> getString(R.string.no_active_jobs)
                            }
                            b.emptyStateLayout.visibility = View.VISIBLE
                            b.rvJobs.visibility = View.GONE
                        } else {
                            b.emptyStateLayout.visibility = View.GONE
                            b.rvJobs.visibility = View.VISIBLE
                        }
                    }
                }
            } catch (e: Exception) {
                if (isAdded) {
                    _binding?.progressJobs?.visibility = View.GONE
                    Toast.makeText(requireContext(), getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun deleteBooking(booking: Booking) {
        val bookingId = booking.bookingId ?: return
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.deleteBooking(bookingId)
                if (response.isSuccessful) {
                    Toast.makeText(requireContext(), getString(R.string.deleted_msg), Toast.LENGTH_SHORT).show()
                    loadBookings()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.error_prefix, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
