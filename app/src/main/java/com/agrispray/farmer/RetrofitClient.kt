package com.agrispray.farmer

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private var retrofit: Retrofit? = null

    val api: AgriSprayApi by lazy {
        Retrofit.Builder()
            .baseUrl(AgriSprayApi.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AgriSprayApi::class.java)
    }
}
