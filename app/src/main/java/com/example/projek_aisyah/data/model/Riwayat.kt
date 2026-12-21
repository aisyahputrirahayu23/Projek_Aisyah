package com.example.projek_aisyah.data.model

import com.google.gson.annotations.SerializedName

data class Riwayat(
    val id: Long? = null,
    @SerializedName("pengguna_id") val penggunaId: Long? = null,
    @SerializedName("obat_id") val obatId: Long? = null,
    @SerializedName("nama_obat") val namaObat: String,
    val tanggal: String,
    val jam: String,
    val status: String,
    val catatan: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)