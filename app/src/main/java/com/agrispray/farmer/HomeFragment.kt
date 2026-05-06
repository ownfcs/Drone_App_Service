package com.agrispray.farmer

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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

        // Initialize Firebase
        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        // Setup RecyclerView
        bookingAdapter = BookingAdapter(
            bookingList,
            onItemClick = { booking ->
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
                // No delete on home screen
            }
        )
                    binding.rvRecentBookings.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecentBookings.adapter       = bookingAdapter
        binding.rvRecentBookings.isNestedScrollingEnabled = false

        // Quick action buttons
        binding.cardBookSpray.setOnClickListener {
            startActivity(Intent(requireContext(), DspListActivity::class.java))
        }

        binding.cardMyFarms.setOnClickListener {
            startActivity(Intent(requireContext(), FarmSetupActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        val uid = auth.currentUser?.uid ?: return

        // Check profile every time home is shown
        ProfileCheckUtil.isProfileComplete(uid) { isComplete ->
            activity?.runOnUiThread {
                _binding?.let { b ->
                    if (!isComplete) {
                        // Dim and disable action cards
                        b.cardBookSpray.isEnabled = false
                        b.cardBookSpray.alpha     = 0.4f
                        b.cardMyFarms.isEnabled   = false
                        b.cardMyFarms.alpha       = 0.4f
                        b.tvProfileWarning.visibility = View.VISIBLE
                    } else {
                        // Enable cards
                        b.cardBookSpray.isEnabled = true
                        b.cardBookSpray.alpha     = 1.0f
                        b.cardMyFarms.isEnabled   = true
                        b.cardMyFarms.alpha       = 1.0f
                        b.tvProfileWarning.visibility = View.GONE
                        loadRecentBookings()
                    }
                }
            }
        }
    }

    private fun loadRecentBookings() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("bookings")
            .whereEqualTo("farmerId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(5)
            .get()
            .addOnSuccessListener { documents ->
                _binding?.let { b ->
                    val newList = mutableListOf<Booking>()
                    for (doc in documents) {
                        val booking = doc.toObject(Booking::class.java)
                        newList.add(booking)
                    }
                    bookingAdapter.setBookings(newList)

                    if (newList.isEmpty()) {
                        b.tvNoBookings.visibility      = View.VISIBLE
                        b.rvRecentBookings.visibility  = View.GONE
                    } else {
                        b.tvNoBookings.visibility      = View.GONE
                        b.rvRecentBookings.visibility  = View.VISIBLE
                    }
                }
            }
            .addOnFailureListener { e ->
                _binding?.tvNoBookings?.visibility = View.VISIBLE
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}