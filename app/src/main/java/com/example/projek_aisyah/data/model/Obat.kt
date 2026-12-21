package com.example.projek_aisyah.data.model

import com.google.gson.annotations.SerializedName

data class Obat(
    val id: Long? = null,
    @SerializedName("pengguna_id") val penggunaId: Long? = null,
    val nama: String,
    val bentuk: String,
    @SerializedName("kali_per_hari") val kaliPerHari: Int,
    @SerializedName("frekuensi_hari") val frekuensiHari: Int,
    @SerializedName("jumlah_per_minum") val jumlahPerMinum: Int,
    val satuan: String,
    val aturan: String? = null,   // "Sebelum makan" / "Setelah makan"
    @SerializedName("jam_mulai") val jamMulai: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
) {
    // Teks info dosis, contoh: "1 tablet · setelah makan"
    // (cuma dihitung, tidak ikut dikirim ke Supabase)
    val infoDosis: String
        get() = if (aturan.isNullOrBlank()) "$jumlahPerMinum $satuan"
        else "$jumlahPerMinum $satuan · ${aturan.lowercase()}"
}