package com.example.projek_aisyah.data.api

import com.example.projek_aisyah.data.model.Obat
import com.example.projek_aisyah.data.model.Riwayat
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface MediRemindApiService {

    // ---------- OBAT ----------
    @Headers("Accept-Profile: mobile")
    @GET("obat")
    suspend fun getObat(
        @Header("apikey") apiKey: String,
        @Query("select") columns: String = "*",
        @Query("order") order: String = "id.desc"
    ): List<Obat>

    @Headers("Content-Profile: mobile")
    @POST("obat")
    suspend fun addObat(
        @Header("apikey") apiKey: String,
        @Body body: Obat
    ): Response<Unit>

    @Headers("Content-Profile: mobile")
    @PATCH("obat")
    suspend fun editObat(
        @Header("apikey") apiKey: String,
        @Query("id") idFilter: String,
        @Body body: Obat
    ): Response<Unit>

    @Headers("Content-Profile: mobile")
    @DELETE("obat")
    suspend fun deleteObat(
        @Header("apikey") apiKey: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    // ---------- RIWAYAT ----------
    @Headers("Accept-Profile: mobile")
    @GET("riwayat")
    suspend fun getRiwayat(
        @Header("apikey") apiKey: String,
        @Query("select") columns: String = "*",
        @Query("order") order: String = "id.desc"
    ): List<Riwayat>

    @Headers("Content-Profile: mobile")
    @POST("riwayat")
    suspend fun addRiwayat(
        @Header("apikey") apiKey: String,
        @Body body: Riwayat
    ): Response<Unit>

    @Headers("Content-Profile: mobile")
    @PATCH("riwayat")
    suspend fun editRiwayat(
        @Header("apikey") apiKey: String,
        @Query("id") idFilter: String,
        @Body body: Riwayat
    ): Response<Unit>

    @Headers("Content-Profile: mobile")
    @DELETE("riwayat")
    suspend fun deleteRiwayat(
        @Header("apikey") apiKey: String,
        @Query("id") idFilter: String
    ): Response<Unit>
}