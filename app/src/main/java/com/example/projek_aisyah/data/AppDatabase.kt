package com.example.projek_aisyah.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.projek_aisyah.data.dao.ObatDao
import com.example.projek_aisyah.data.dao.RiwayatDao
import com.example.projek_aisyah.data.entity.ObatEntity
import com.example.projek_aisyah.data.entity.RiwayatEntity

@Database(
    entities = [ObatEntity::class, RiwayatEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun obatDao(): ObatDao
    abstract fun riwayatDao(): RiwayatDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mediremind_db"
                )
                    // Struktur tabel berubah dari versi 1: tabel lama dibuang
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}