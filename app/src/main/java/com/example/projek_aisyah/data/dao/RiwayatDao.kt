package com.example.projek_aisyah.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.projek_aisyah.data.entity.RiwayatEntity

@Dao
interface RiwayatDao {

    @Query("SELECT * FROM riwayat WHERE penggunaId = :penggunaId ORDER BY tanggal DESC, jam DESC")
    suspend fun getByPengguna(penggunaId: Long): List<RiwayatEntity>

    // Antrian: catatan offline milik pengguna ini yang belum dikirim
    @Query("SELECT * FROM riwayat WHERE penggunaId = :penggunaId AND terkirim = 0 ORDER BY localId ASC")
    suspend fun getBelumTerkirim(penggunaId: Long): List<RiwayatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(daftar: List<RiwayatEntity>)

    @Insert
    suspend fun insert(riwayat: RiwayatEntity): Long

    @Update
    suspend fun update(riwayat: RiwayatEntity)

    // Hapus salinan yang sudah ada di Supabase (antrian tidak ikut terhapus)
    @Query("DELETE FROM riwayat WHERE penggunaId = :penggunaId AND terkirim = 1")
    suspend fun hapusTerkirim(penggunaId: Long)

    // Dipakai saat logout (pilihan c): antrian semua akun tetap disimpan
    @Query("DELETE FROM riwayat WHERE terkirim = 1")
    suspend fun hapusSemuaTerkirim()
}