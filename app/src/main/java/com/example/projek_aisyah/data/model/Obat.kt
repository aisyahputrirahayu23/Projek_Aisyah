package com.example.projek_aisyah.data.model

import com.google.gson.annotations.SerializedName

data class Obat(
    val id: Long? = null,
    val nama: String,
    val dosis: String,
    val bentuk: String,
    val aturan: String? = null,
    val frekuensi: Int,
    val jam: String,
    val stok: Int,
    @SerializedName("created_at") val createdAt: String? = null
)