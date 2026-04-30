package com.agrispray.farmer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.agrispray.farmer.databinding.ItemFarmBinding

class FarmAdapter(
    private val farms: MutableList<Farm>,
    private val onDeleteClick: (Farm) -> Unit
) : RecyclerView.Adapter<FarmAdapter.ViewHolder>() {

    inner class ViewHolder(private val binding: ItemFarmBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(farm: Farm) {
            val context     = binding.root.context
            val acresShort  = context.getString(R.string.acres_short)
            val surveyLabel = context.getString(R.string.survey_label)

            binding.tvFarmName.text    = farm.farmName
            binding.tvFarmDetails.text = "${farm.acres} $acresShort • ${farm.cropType}"
            binding.tvVillage.text     = "📍 ${farm.village}"
            binding.tvSurvey.text      = if (farm.surveyNumber.isNotEmpty())
                "$surveyLabel ${farm.surveyNumber}" else ""

            binding.btnDelete.setOnClickListener {
                onDeleteClick(farm)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFarmBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(farms[position])
    }

    override fun getItemCount() = farms.size

    // Add new farm to list
    fun addFarm(farm: Farm) {
        farms.add(0, farm)
        notifyItemInserted(0)
    }

    // Remove farm from list
    fun removeFarm(farm: Farm) {
        val index = farms.indexOfFirst { it.farmId == farm.farmId }
        if (index != -1) {
            farms.removeAt(index)
            notifyItemRemoved(index)
        }
    }

    // Replace full list
    fun setFarms(newFarms: List<Farm>) {
        farms.clear()
        farms.addAll(newFarms)
        notifyDataSetChanged()
        println("Adapter updated with ${farms.size} farms")
    }
}