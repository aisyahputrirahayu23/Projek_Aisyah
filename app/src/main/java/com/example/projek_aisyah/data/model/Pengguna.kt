package com.example.projek_aisyah.data.model

import com.google.gson.annotations.SerializedName

data class Pengguna(
    val id: Long? = null,
    val email: String? = null,
    val username: String,
    val password: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)