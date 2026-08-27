package com.agrispray.dsp

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApiService {

    // Current weather — shows RIGHT NOW temperature
    @GET("weather")
    suspend fun getCurrentWeather(
        @Query("lat")   lat    : Double,
        @Query("lon")   lon    : Double,
        @Query("appid") apiKey : String,
        @Query("lang")  lang   : String = "en",
        @Query("units") units  : String = "metric"
    ): Response<CurrentWeatherResponse>

    @GET("weather")
    suspend fun getCurrentWeatherByCity(
        @Query("q")     city   : String,
        @Query("appid") apiKey : String,
        @Query("lang")  lang   : String = "en",
        @Query("units") units  : String = "metric"
    ): Response<CurrentWeatherResponse>

    // 5 day forecast
    @GET("forecast")
    suspend fun get5DayForecast(
        @Query("lat")   lat    : Double,
        @Query("lon")   lon    : Double,
        @Query("appid") apiKey : String,
        @Query("lang")  lang   : String = "en",
        @Query("units") units  : String = "metric",
        @Query("cnt")   count  : Int    = 40
    ): Response<WeatherResponse>

    @GET("forecast")
    suspend fun getForecastByCity(
        @Query("q")     city   : String,
        @Query("appid") apiKey : String,
        @Query("lang")  lang   : String = "en",
        @Query("units") units  : String = "metric",
        @Query("cnt")   count  : Int    = 40
    ): Response<WeatherResponse>
}

object WeatherApi {
    private const val BASE_URL = "https://api.openweathermap.org/data/2.5/"

    val service: WeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherApiService::class.java)
    }
}
