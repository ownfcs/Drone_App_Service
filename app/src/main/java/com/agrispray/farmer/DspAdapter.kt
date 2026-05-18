package com.agrispray.farmer

import android.content.Intent
import android.location.Location
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.firestore.FirebaseFirestore

class DspAdapter(
    private val dsps: MutableList<DspItem>,
    private val onItemClick: (DspItem) -> Unit,
    private val context: android.content.Context
) : RecyclerView.Adapter<DspAdapter.ViewHolder>() {

    private val db = FirebaseFirestore.getInstance()
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    
    private var farmerLatitude = 0.0
    private var farmerLongitude = 0.0

    init {
        // Get farmer's location
        getFarmerLocation()
    }

    private fun getFarmerLocation() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                if (context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    return
                }
            }

            fusedLocationClient.lastLocation
                .addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        farmerLatitude = location.latitude
                        farmerLongitude = location.longitude
                        notifyDataSetChanged()
                    }
                }
        } catch (e: Exception) {
            android.util.Log.e("DspAdapter", "Error getting farmer location: ${e.message}")
        }
    }

    inner class ViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val tvName: TextView = itemView.findViewById(R.id.tv_name)
        private val tvOwner: TextView = itemView.findViewById(R.id.tv_owner)
        private val tvDrone: TextView = itemView.findViewById(R.id.tv_drone)
        private val tvJobs: TextView = itemView.findViewById(R.id.tv_jobs)
        private val tvRating: TextView = itemView.findViewById(R.id.tv_rating)
        private val tvRate: TextView = itemView.findViewById(R.id.tv_rate)
        private val tvDistance: TextView = itemView.findViewById(R.id.tv_operator_distance)
        private val btnBook: Button = itemView.findViewById(R.id.btn_book)
        private val btnCall: Button = itemView.findViewById(R.id.btn_call)
        private val btnMessage: Button = itemView.findViewById(R.id.btn_message)

        fun bind(dsp: DspItem) {
            tvName.text = dsp.name
            tvOwner.text = "Owner: ${dsp.ownerName}"
            tvDrone.text = "Drone: ${dsp.droneModel}"
            tvJobs.text = "${dsp.jobsCompleted} jobs"
            tvRating.text = "⭐ ${dsp.rating}"
            tvRate.text = "₹${dsp.ratePerAcre}/acre"

            // Calculate and display distance
            if (dsp.latitude != 0.0 && dsp.longitude != 0.0 && 
                farmerLatitude != 0.0 && farmerLongitude != 0.0) {
                
                val distance = calculateDistance(
                    farmerLatitude, farmerLongitude,
                    dsp.latitude, dsp.longitude
                )
                
                tvDistance.text = "$distance km away"
                tvDistance.visibility = View.VISIBLE
            } else {
                tvDistance.visibility = View.GONE
            }

            // Book button
            btnBook.setOnClickListener {
                onItemClick(dsp)
            }

            // Call button
            btnCall.setOnClickListener {
                callOperator(dsp.id)
            }

            // Message button
            btnMessage.setOnClickListener {
                messageOperator(dsp.id)
            }

            itemView.setOnClickListener {
                onItemClick(dsp)
            }
        }

        private fun calculateDistance(
            lat1: Double, lon1: Double,
            lat2: Double, lon2: Double
        ): String {
            val results = FloatArray(1)
            Location.distanceBetween(lat1, lon1, lat2, lon2, results)
            val distanceInMeters = results[0]
            val distanceInKm = distanceInMeters / 1000

            return String.format("%.1f", distanceInKm)
        }

        private fun callOperator(dspId: String) {
            db.collection("dsps")
                .document(dspId)
                .get()
                .addOnSuccessListener { doc ->
                    val phone = doc.getString("phone") ?: ""
                    
                    if (phone.isNotEmpty()) {
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:$phone")
                        }
                        context.startActivity(intent)
                    } else {
                        Toast.makeText(context,
                            "Phone not available",
                            Toast.LENGTH_SHORT).show()
                    }
                }
        }

        private fun messageOperator(dspId: String) {
            db.collection("dsps")
                .document(dspId)
                .get()
                .addOnSuccessListener { doc ->
                    val phone = doc.getString("phone") ?: ""
                    
                    if (phone.isNotEmpty()) {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            data = Uri.parse("sms:$phone")
                            putExtra("sms_body", 
                                "Hi, I'm interested in your spray service")
                        }
                        context.startActivity(intent)
                    } else {
                        Toast.makeText(context,
                            "Phone not available",
                            Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {
        val itemView = LayoutInflater
            .from(parent.context)
            .inflate(R.layout.item_dsp, parent, false)
        return ViewHolder(itemView)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) = holder.bind(dsps[position])

    override fun getItemCount(): Int = dsps.size

    fun setDsps(newList: List<DspItem>) {
        dsps.clear()
        dsps.addAll(newList)
        notifyDataSetChanged()
    }
}
