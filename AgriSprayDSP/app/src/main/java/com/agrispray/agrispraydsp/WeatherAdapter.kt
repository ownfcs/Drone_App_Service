package com.agrispray.dsp

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.agrispray.dsp.databinding.ItemWeatherDayBinding

class WeatherAdapter(
    private val forecasts: List<DayForecast>
) : RecyclerView.Adapter<WeatherAdapter.ViewHolder>() {

    inner class ViewHolder(private val binding: ItemWeatherDayBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(day: DayForecast) {
            val context = binding.root.context
            
            binding.tvDayName.text  = day.dayName
            binding.tvDate.text     = day.date
            binding.tvTemp.text     =
                "${"%.0f".format(day.tempMax)}° / ${"%.0f".format(day.tempMin)}°"
            binding.tvDesc.text     = day.description
            binding.tvHumidity.text = "💧 ${day.humidity}%"
            binding.tvWind.text     = "🌬️ ${"%.1f".format(day.windSpeed)}m/s"

            // Weather emoji
            binding.tvWeatherIcon.text = getWeatherEmoji(day.icon)

            // Spray indicator
            if (day.isGoodForSpray) {
                binding.tvSprayStatus.text = context.getString(R.string.good_for_spray)
                binding.tvSprayStatus.setTextColor(
                    Color.parseColor("#2E7D32"))
                binding.root.setBackgroundColor(
                    Color.parseColor("#F1F8E9"))
            } else {
                binding.tvSprayStatus.text = context.getString(R.string.not_ideal)
                binding.tvSprayStatus.setTextColor(
                    Color.parseColor("#E65100"))
                binding.root.setBackgroundColor(
                    Color.parseColor("#FFFFFF"))
            }
        }

        private fun getWeatherEmoji(condition: String): String {
            return when {
                condition.contains("Clear",
                    ignoreCase = true)       -> "☀️"
                condition.contains("Cloud",
                    ignoreCase = true)       -> "⛅"
                condition.contains("Rain",
                    ignoreCase = true)       -> "🌧️"
                condition.contains("Drizzle",
                    ignoreCase = true)       -> "🌦️"
                condition.contains("Thunder",
                    ignoreCase = true)       -> "⛈️"
                condition.contains("Snow",
                    ignoreCase = true)       -> "❄️"
                condition.contains("Mist",
                    ignoreCase = true) ||
                        condition.contains("Fog",
                            ignoreCase = true)       -> "🌫️"
                condition.contains("Haze",
                    ignoreCase = true)       -> "😶‍🌫️"
                else                         -> "🌤️"
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemWeatherDayBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(forecasts[position])
    }

    override fun getItemCount() = forecasts.size
}
