package com.agrispray.farmer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.agrispray.farmer.databinding.ItemDspBinding

class DspAdapter(
    private val items: List<DspItem>,
    private val onBookClick: (DspItem) -> Unit
) : RecyclerView.Adapter<DspAdapter.ViewHolder>() {

    inner class ViewHolder(private val binding: ItemDspBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(dsp: DspItem) {
            binding.tvDspName.text    = dsp.name
            binding.tvOwner.text      = "Owner: ${dsp.ownerName}"
            binding.tvDrone.text      = "Drone: ${dsp.droneModel}"
            binding.tvJobs.text = "${dsp.jobsCompleted} ${binding.root.context.getString(R.string.jobs_completed)}"
            binding.tvRating.text     = "⭐ ${dsp.rating}"
            binding.tvRate.text       = "₹${dsp.ratePerAcre}/acre"

            binding.btnBook.setOnClickListener { onBookClick(dsp) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDspBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size
}