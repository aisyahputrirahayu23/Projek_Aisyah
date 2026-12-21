package com.example.projek_aisyah.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.projek_aisyah.data.entity.ObatEntity

@Dao
interface ObatDao {

    @Query("SELECT * FROM obat WHERE penggunaId = :penggunaId ORDER BY id DESC")
    suspend fun getByPengguna(penggunaId: Long): List<ObatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(daftar: List<ObatEntity>)

    @Query("DELETE FROM obat WHERE penggunaId = :penggunaId")
    suspend fun hapusPengguna(penggunaId: Long)

    // Dipakai saat logout
    @Query("DELETE FROM obat")
    suspend fun hapusSemua()
}