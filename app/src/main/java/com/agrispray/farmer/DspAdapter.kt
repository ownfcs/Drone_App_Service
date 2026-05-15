package com.agrispray.farmer

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DspAdapter(
    private val dsps: MutableList<DspItem>,
    private val onItemClick: (DspItem) -> Unit
) : RecyclerView.Adapter<DspAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val tvName: TextView = itemView.findViewById(R.id.tv_name)
        private val tvOwner: TextView = itemView.findViewById(R.id.tv_owner)
        private val tvDrone: TextView = itemView.findViewById(R.id.tv_drone)
        private val tvJobs: TextView = itemView.findViewById(R.id.tv_jobs)
        private val tvRating: TextView = itemView.findViewById(R.id.tv_rating)
        private val tvRate: TextView = itemView.findViewById(R.id.tv_rate)
        private val btnBook: Button = itemView.findViewById(R.id.btn_book)

        fun bind(dsp: DspItem) {
            tvName.text    = dsp.name
            tvOwner.text   = "Owner: ${dsp.ownerName}"
            tvDrone.text   = "Drone: ${dsp.droneModel}"
            tvJobs.text    = "${dsp.jobsCompleted} jobs"
            tvRating.text  = "⭐ ${dsp.rating}"
            tvRate.text    = "₹${dsp.ratePerAcre}/acre"

            btnBook.setOnClickListener {
                onItemClick(dsp)
            }

            itemView.setOnClickListener {
                onItemClick(dsp)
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