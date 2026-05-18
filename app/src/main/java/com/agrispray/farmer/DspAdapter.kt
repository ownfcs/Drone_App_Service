package com.agrispray.farmer

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class DspAdapter(
    private val dsps: MutableList<DspItem>,
    private val onItemClick: (DspItem) -> Unit
) : RecyclerView.Adapter<DspAdapter.ViewHolder>() {

    private val db = FirebaseFirestore.getInstance()

    inner class ViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val tvName: TextView = itemView.findViewById(R.id.tv_name)
        private val tvOwner: TextView = itemView.findViewById(R.id.tv_owner)
        private val tvDrone: TextView = itemView.findViewById(R.id.tv_drone)
        private val tvJobs: TextView = itemView.findViewById(R.id.tv_jobs)
        private val tvRating: TextView = itemView.findViewById(R.id.tv_rating)
        private val tvRate: TextView = itemView.findViewById(R.id.tv_rate)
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

            // Book button
            btnBook.setOnClickListener {
                onItemClick(dsp)
            }

            // Call button
            btnCall.setOnClickListener {
                callOperator(dsp.id, dsp.name)
            }

            // Message button
            btnMessage.setOnClickListener {
                messageOperator(dsp.id, dsp.name)
            }

            // Item click
            itemView.setOnClickListener {
                onItemClick(dsp)
            }
        }

        private fun callOperator(dspId: String, dspName: String) {
            // Fetch phone from Firestore
            db.collection("dsps")
                .document(dspId)
                .get()
                .addOnSuccessListener { doc ->
                    val phone = doc.getString("phone") ?: ""

                    if (phone.isNotEmpty()) {
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:$phone")
                        }
                        itemView.context.startActivity(intent)
                    } else {
                        Toast.makeText(
                            itemView.context,
                            "Phone number not available for $dspName",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(
                        itemView.context,
                        "Error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }

        private fun messageOperator(dspId: String, dspName: String) {
            // Fetch phone from Firestore
            db.collection("dsps")
                .document(dspId)
                .get()
                .addOnSuccessListener { doc ->
                    val phone = doc.getString("phone") ?: ""

                    if (phone.isNotEmpty()) {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            data = Uri.parse("sms:$phone")
                            putExtra("sms_body",
                                "Hi, I'm interested in your drone spray service. Can you provide more details?")
                        }
                        itemView.context.startActivity(intent)
                    } else {
                        Toast.makeText(
                            itemView.context,
                            "Phone number not available for $dspName",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(
                        itemView.context,
                        "Error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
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

    fun removeJob(item: DspItem) {
        val index = dsps.indexOfFirst { it.id == item.id }
        if (index != -1) {
            dsps.removeAt(index)
            notifyItemRemoved(index)
        }
    }
}
