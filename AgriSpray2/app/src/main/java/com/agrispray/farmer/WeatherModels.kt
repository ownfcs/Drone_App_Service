package com.agrispray.farmer

// Response from OpenWeatherMap API
data class WeatherResponse(
    val list: List<WeatherItem>,
    val city: City
)

data class City(
    val name: String = ""
)

data class WeatherItem(
    val dt: Long = 0L,
    val main: MainWeather,
    val weather: List<WeatherDesc>,
    val wind: Wind,
    val dt_txt: String = ""
)

data class MainWeather(
    val temp: Double    = 0.0,
    val humidity: Int   = 0,
    val feels_like: Double = 0.0,
    val temp_min: Double = 0.0,
    val temp_max: Double = 0.0
)

data class WeatherDesc(
    val main: String        = "",
    val description: String = "",
    val icon: String        = ""
)

data class Wind(
    val speed: Double = 0.0
)

// Simplified model for display
data class DayForecast(
    val date       : String = "",
    val dayName    : String = "",
    val tempMax    : Double = 0.0,
    val tempMin    : Double = 0.0,
    val description: String = "",
    val icon       : String = "",
    val humidity   : Int    = 0,
    val windSpeed  : Double = 0.0,
    val isGoodForSpray: Boolean = false
)
// Current weather response
data class CurrentWeatherResponse(
    val main   : MainWeather,
    val weather: List<WeatherDesc>,
    val wind   : Wind,
    val name   : String = ""   // city name
)