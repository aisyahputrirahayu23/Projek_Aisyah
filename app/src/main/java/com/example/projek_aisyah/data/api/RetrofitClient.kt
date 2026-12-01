package com.example.projek_aisyah.data.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // Ganti dengan Project URL dan publishable key sendiri
    const val BASE_URL = "https://uiuwpexyasawpdakyfjm.supabase.co/rest/v1/"
    const val API_KEY = "sb_publishable_nTMRYPIlsahrKd-Kwn4lJg_Eo8jpKf0"

    val service: MediRemindApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MediRemindApiService::class.java)
    }
}