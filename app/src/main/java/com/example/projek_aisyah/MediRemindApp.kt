package com.example.projek_aisyah

import android.app.Application
import com.example.projek_aisyah.data.Pengaturan

// Jalan paling awal, sebelum activity apa pun (termasuk Splash),
// supaya tema terang/gelap sudah benar dari layar pertama
class MediRemindApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Pengaturan.terapkanTema(this)
    }
}