package com.example.projek_aisyah.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.projek_aisyah.data.model.Riwayat

// Salinan tabel riwayat Supabase + antrian catatan yang belum terkirim
@Entity(tableName = "riwayat")
data class RiwayatEntity(
    @PrimaryKey(autoGenerate = true)
    val localId: Long = 0,             // id buatan Room
    val id: Long?,                     // id Supabase, null kalau belum pernah terkirim
    val penggunaId: Long,
    val obatId: Long?,
    val namaObat: String,
    val tanggal: String,
    val jam: String,
    val status: String,
    val catatan: String?,
    val createdAt: String?,
    val terkirim: Boolean              // false = masih menunggu dikirim ke Supabase
)

fun RiwayatEntity.keRiwayat() = Riwayat(
    id = id,
    penggunaId = penggunaId,
    obatId = obatId,
    namaObat = namaObat,
    tanggal = tanggal,
    jam = jam,
    status = status,
    catatan = catatan,
    createdAt = createdAt
)

fun Riwayat.keEntity(terkirim: Boolean) = RiwayatEntity(
    id = id,
    penggunaId = penggunaId ?: -1,
    obatId = obatId,
    namaObat = namaObat,
    tanggal = tanggal,
    jam = jam,
    status = status,
    catatan = catatan,
    createdAt = createdAt,
    terkirim = terkirim
)