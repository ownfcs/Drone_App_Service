package com.agrispray.dsp

import kotlin.text.toInt

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.agrispray.dsp.databinding.FragmentWeatherBinding
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WeatherFragment : Fragment() {

    private var _binding: FragmentWeatherBinding? = null
    private val binding get() = _binding!!

    // ⚠️ Replace with your OpenWeatherMap API key
    private val API_KEY = "be89c8e43b270e1e1313cf785bdd4e07"

    private val locationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) loadWeatherFromGPS()
        else loadWeatherFromProfile()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWeatherBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnRefresh.setOnClickListener {
            loadWeather()
        }

        binding.btnBookSpray.setOnClickListener {
            findNavController().navigate(R.id.jobsFragment)
        }

        loadWeather()
    }

    private fun loadWeather() {
        binding.progressWeather.visibility = View.VISIBLE
        binding.layoutContent.visibility   = View.GONE
        binding.tvError.visibility         = View.GONE

        // Check location permission
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> loadWeatherFromGPS()

            else -> locationPermLauncher.launch(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    private fun loadWeatherFromGPS() {
        try {
            val fusedLocation = LocationServices
                .getFusedLocationProviderClient(requireActivity())

            fusedLocation.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        fetchWeather(
                            lat      = location.latitude,
                            lng      = location.longitude,
                            cityName = null
                        )
                    } else {
                        // No GPS — use profile location
                        loadWeatherFromProfile()
                    }
                }
                .addOnFailureListener {
                    loadWeatherFromProfile()
                }
        } catch (e: SecurityException) {
            loadWeatherFromProfile()
        }
    }

    private fun loadWeatherFromProfile() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid == null) {
            // Not logged in — use device locale
            fetchWeather(0.0, 0.0, getDefaultCityFromLocale())
            return
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                val lat      = doc?.getDouble("latitude")  ?: 0.0
                val lng      = doc?.getDouble("longitude") ?: 0.0
                val district = doc?.getString("district")  ?: ""
                val state    = doc?.getString("state")     ?: ""
                val mandal   = doc?.getString("mandal")    ?: ""
                val village  = doc?.getString("village")   ?: ""

                when {
                    // Best → saved GPS coordinates
                    lat != 0.0 && lng != 0.0 -> {
                        fetchWeather(lat, lng, null)
                    }

                    // Good → district + state name
                    district.isNotEmpty() &&
                            district != "Select District" -> {
                        val location = "$district,$state,IN"
                        fetchWeather(0.0, 0.0, location)
                    }

                    // OK → state name only
                    state.isNotEmpty() &&
                            state != "Select State" -> {
                        val capital = getStateCapital(state)
                        fetchWeather(0.0, 0.0, capital)
                    }

                    // Last resort → detect from phone
                    else -> {
                        fetchWeather(0.0, 0.0,
                            getDefaultCityFromLocale())
                    }
                }
            }
            .addOnFailureListener {
                fetchWeather(0.0, 0.0, "Hyderabad,IN")
            }
    }

    // Get capital city for each state
    private fun getStateCapital(state: String): String {
        return when (state) {
            "Telangana"       -> "Hyderabad,IN"
            "Andhra Pradesh"  -> "Amaravati,IN"
            "Karnataka"       -> "Bengaluru,IN"
            "Tamil Nadu"      -> "Chennai,IN"
            "Maharashtra"     -> "Mumbai,IN"
            "Odisha"          -> "Bhubaneswar,IN"
            "Chhattisgarh"    -> "Raipur,IN"
            "Madhya Pradesh"  -> "Bhopal,IN"
            "Gujarat"         -> "Gandhinagar,IN"
            "Rajasthan"       -> "Jaipur,IN"
            "Uttar Pradesh"   -> "Lucknow,IN"
            "Punjab"          -> "Chandigarh,IN"
            "Haryana"         -> "Chandigarh,IN"
            "Bihar"           -> "Patna,IN"
            "West Bengal"     -> "Kolkata,IN"
            else              -> "Delhi,IN"
        }
    }

    // Get city based on phone's locale/timezone
    private fun getDefaultCityFromLocale(): String {
        val timezone = java.util.TimeZone.getDefault().id
        return when {
            timezone.contains("Kolkata") ||
                    timezone.contains("India")   -> "Hyderabad,IN"
            else                          -> "New Delhi,IN"
        }
    }

    private fun getOWMLanguageCode(): String {
        val current = LanguageUtils.getSavedLanguage(requireContext())
        return when (current) {
            "hi", "te", "ta" -> current
            else -> "en"
        }
    }

    private fun fetchWeather(
        lat: Double,
        lng: Double,
        cityName: String?
    ) {
        val langCode = getOWMLanguageCode()
        
        lifecycleScope.launch {
            try {
                // Fetch BOTH current weather AND 5 day forecast
                val currentResponse = if (cityName != null) {
                    WeatherApi.service.getCurrentWeatherByCity(
                        city   = cityName,
                        apiKey = API_KEY,
                        lang   = langCode
                    )
                } else {
                    WeatherApi.service.getCurrentWeather(
                        lat    = lat,
                        lon    = lng,
                        apiKey = API_KEY,
                        lang   = langCode
                    )
                }

                val forecastResponse = if (cityName != null) {
                    WeatherApi.service.getForecastByCity(
                        city   = cityName,
                        apiKey = API_KEY,
                        lang   = langCode
                    )
                } else {
                    WeatherApi.service.get5DayForecast(
                        lat    = lat,
                        lon    = lng,
                        apiKey = API_KEY,
                        lang   = langCode
                    )
                }
                // ... (rest remains same)

                if (currentResponse.isSuccessful &&
                    forecastResponse.isSuccessful) {

                    val current  = currentResponse.body()
                    val forecast = forecastResponse.body()

                    if (current != null && forecast != null) {
                        val forecasts = processForecast(forecast)
                        displayWeather(
                            cityName  = current.name,
                            current   = current,
                            forecasts = forecasts
                        )
                    }
                } else {
                    showError("Weather data not available")
                }
            } catch (e: Exception) {
                showError("Check internet connection")
            }
        }
    }

    private fun processForecast(data: WeatherResponse): List<DayForecast> {
        // Group by date and get daily summary
        val grouped = data.list.groupBy { item ->
            item.dt_txt.substring(0, 10) // "2024-06-15"
        }

        val forecasts = mutableListOf<DayForecast>()

        grouped.entries.take(5).forEach { (date, items) ->
            val maxTemp    = items.maxOf { it.main.temp_max }
            val minTemp    = items.minOf { it.main.temp_min }
            val avgHumidity = items.map { it.main.humidity }.average().toInt()
            val avgWind    = items.map { it.wind.speed }.average()
            val noonItem   = items.find { it.dt_txt.contains("12:00") }
                ?: items.first()
            val desc       = noonItem.weather.firstOrNull()?.description
                ?.replaceFirstChar { it.uppercase() } ?: ""
            val icon       = noonItem.weather.firstOrNull()?.main ?: ""

            // Check if good for spraying
            val isGoodForSpray = isGoodSprayWeather(
                tempMax   = maxTemp,
                humidity  = avgHumidity,
                windSpeed = avgWind,
                condition = icon
            )

            // Format date
            val sdf     = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val dateObj = sdf.parse(date)
            val dayName = SimpleDateFormat("EEEE", Locale.getDefault())
                .format(dateObj ?: Date())
            val displayDate = SimpleDateFormat("dd MMM", Locale.getDefault())
                .format(dateObj ?: Date())

            forecasts.add(
                DayForecast(
                    date          = displayDate,
                    dayName       = dayName,
                    tempMax       = maxTemp,
                    tempMin       = minTemp,
                    description   = desc,
                    icon          = icon,
                    humidity      = avgHumidity,
                    windSpeed     = avgWind,
                    isGoodForSpray = isGoodForSpray
                )
            )
        }

        return forecasts
    }

    private fun isGoodSprayWeather(
        tempMax   : Double,
        humidity  : Int,
        windSpeed : Double,
        condition : String
    ): Boolean {
        // Good spray conditions:
        // Temperature 15-35°C
        // Humidity 40-80%
        // Wind speed < 15 km/h (4.2 m/s)
        // No rain or storm
        val badConditions = listOf(
            "Rain", "Drizzle", "Thunderstorm",
            "Snow", "Tornado", "Squall"
        )
        val isRaining   = badConditions.any {
            condition.contains(it, ignoreCase = true)
        }
        val goodTemp    = tempMax in 15.0..35.0
        val goodHumidity = humidity in 40..80
        val goodWind    = windSpeed < 4.2

        return !isRaining && goodTemp && goodHumidity && goodWind
    }

    private fun displayWeather(
        cityName : String,
        current  : CurrentWeatherResponse,
        forecasts: List<DayForecast>
    ) {
        activity?.runOnUiThread {
            if (!isAdded) return@runOnUiThread
            
            binding.progressWeather.visibility = View.GONE
            binding.layoutContent.visibility   = View.VISIBLE
            binding.tvError.visibility         = View.GONE

            binding.tvCityName.text = "📍 $cityName"

            // ✅ Current temperature — RIGHT NOW
            binding.tvCurrentTemp.text  =
                "${"%.0f".format(current.main.temp)}°C"
            binding.tvFeelsLike.text    =
                getString(R.string.feels_like_label) + "${"%.0f".format(current.main.feels_like)}°C"

            // Today forecast
            val today = forecasts.firstOrNull()
            if (today != null) {
                // Max / Min
                binding.tvTodayTemp.text =
                    "${"%.0f".format(today.tempMax)}°C  " +
                            getString(R.string.low_label) + "${"%.0f".format(today.tempMin)}°C"

                binding.tvTodayDesc.text     = today.description
                binding.tvTodayHumidity.text =
                    getString(R.string.humidity_label_text) + "${current.main.humidity}%"
                binding.tvTodayWind.text     =
                    getString(R.string.wind_label_text) + "${"%.1f".format(current.wind.speed)} m/s"

                // Spray advice using CURRENT values
                val isGood = isGoodSprayWeather(
                    tempMax   = current.main.temp,
                    humidity  = current.main.humidity,
                    windSpeed = current.wind.speed,
                    condition = current.weather
                        .firstOrNull()?.main ?: ""
                )

                if (isGood) {
                    binding.tvSprayAdvice.text = getString(R.string.good_spray_now)
                    binding.tvSprayAdvice.setBackgroundColor(
                        android.graphics.Color.parseColor("#E8F5E9"))
                    binding.tvSprayAdvice.setTextColor(
                        android.graphics.Color.parseColor("#2E7D32"))
                    binding.btnBookSpray.isEnabled = true
                    binding.btnBookSpray.alpha     = 1.0f
                } else {
                    binding.tvSprayAdvice.text = getString(R.string.not_ideal_spray)
                    binding.tvSprayAdvice.setBackgroundColor(
                        android.graphics.Color.parseColor("#FFF3E0"))
                    binding.tvSprayAdvice.setTextColor(
                        android.graphics.Color.parseColor("#E65100"))
                    binding.btnBookSpray.isEnabled = false
                    binding.btnBookSpray.alpha     = 0.6f
                }
            }

            // 5 day forecast
            val adapter = WeatherAdapter(forecasts)
            binding.rvForecast.layoutManager =
                LinearLayoutManager(requireContext())
            binding.rvForecast.adapter = adapter
        }
    }

    private fun showError(message: String) {
        activity?.runOnUiThread {
            if (!isAdded) return@runOnUiThread
            binding.progressWeather.visibility = View.GONE
            binding.layoutContent.visibility   = View.GONE
            binding.tvError.visibility         = View.VISIBLE
            
            val displayMessage = when {
                message.contains("available", true) -> getString(R.string.weather_not_available)
                message.contains("internet", true) -> getString(R.string.check_internet)
                else -> message
            }
            binding.tvError.text = "❌ $displayMessage"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}