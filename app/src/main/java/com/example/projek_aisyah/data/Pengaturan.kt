package com.example.projek_aisyah.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

// Pengaturan aplikasi di SharedPreferences "pengaturan_pref" (sama yang dipakai Profil)
object Pengaturan {

    private const val PREF = "pengaturan_pref"

    private fun pref(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun notifikasiAktif(context: Context): Boolean =
        pref(context).getBoolean("notifikasi", true)

    fun suaraAktif(context: Context): Boolean =
        pref(context).getBoolean("suara", true)

    // Dipakai untuk tombol Tunda dan batas Terlewat otomatis
    fun lamaTunda(context: Context): Int =
        pref(context).getInt("lama_tunda", 10)
    // Mode gelap, default terang
    fun modeGelap(context: Context): Boolean =
        pref(context).getBoolean("mode_gelap", false)

    fun simpanModeGelap(context: Context, aktif: Boolean) {
        pref(context).edit().putBoolean("mode_gelap", aktif).apply()
    }

    // Pasang tema sesuai pilihan. Setelan dark mode HP tidak dipakai.
    fun terapkanTema(context: Context) {
        AppCompatDelegate.setDefaultNightMode(
            if (modeGelap(context)) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }
}