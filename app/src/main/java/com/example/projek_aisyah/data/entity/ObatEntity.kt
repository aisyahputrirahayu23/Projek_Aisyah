package com.example.projek_aisyah.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.projek_aisyah.data.model.Obat

// Salinan tabel obat Supabase di dalam HP
@Entity(tableName = "obat")
data class ObatEntity(
    @PrimaryKey val id: Long,          // pakai id dari Supabase
    val penggunaId: Long,
    val nama: String,
    val bentuk: String,
    val kaliPerHari: Int,
    val frekuensiHari: Int,
    val jumlahPerMinum: Int,
    val satuan: String,
    val aturan: String?,
    val jamMulai: String?,
    val createdAt: String?
)

// Room -> model yang dipakai aplikasi
fun ObatEntity.keObat() = Obat(
    id = id,
    penggunaId = penggunaId,
    nama = nama,
    bentuk = bentuk,
    kaliPerHari = kaliPerHari,
    frekuensiHari = frekuensiHari,
    jumlahPerMinum = jumlahPerMinum,
    satuan = satuan,
    aturan = aturan,
    jamMulai = jamMulai,
    createdAt = createdAt
)

// Model dari Supabase -> Room
fun Obat.keEntity() = ObatEntity(
    id = id ?: 0,
    penggunaId = penggunaId ?: -1,
    nama = nama,
    bentuk = bentuk,
    kaliPerHari = kaliPerHari,
    frekuensiHari = frekuensiHari,
    jumlahPerMinum = jumlahPerMinum,
    satuan = satuan,
    aturan = aturan,
    jamMulai = jamMulai,
    createdAt = createdAt
)