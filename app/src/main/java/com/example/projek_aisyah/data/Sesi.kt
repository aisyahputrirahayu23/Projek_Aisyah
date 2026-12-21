package com.example.projek_aisyah.data

import android.content.Context
import com.example.projek_aisyah.data.model.Pengguna

// Menyimpan data pengguna yang sedang login di SharedPreferences "user_pref"
object Sesi {

    private const val PREF = "user_pref"
    private const val KEY_ID = "pengguna_id"
    private const val KEY_USERNAME = "username"
    private const val KEY_EMAIL = "email"

    private fun pref(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun simpan(context: Context, pengguna: Pengguna) {
        pref(context).edit()
            .putLong(KEY_ID, pengguna.id ?: -1L)
            .putString(KEY_USERNAME, pengguna.username)
            .putString(KEY_EMAIL, pengguna.email)
            .apply()
    }

    // Setelah username berhasil diganti di Supabase
    fun ubahUsername(context: Context, baru: String) {
        pref(context).edit().putString(KEY_USERNAME, baru).apply()
    }

    // -1 artinya belum ada yang login
    fun penggunaId(context: Context): Long = pref(context).getLong(KEY_ID, -1L)

    // Filter Supabase: hanya data milik pengguna yang login, contoh "eq.3"
    fun filter(context: Context): String = "eq.${penggunaId(context)}"

    fun username(context: Context): String =
        pref(context).getString(KEY_USERNAME, null) ?: "Pengguna"

    fun email(context: Context): String =
        pref(context).getString(KEY_EMAIL, null) ?: ""

    fun sudahLogin(context: Context): Boolean = penggunaId(context) != -1L

    // Dipanggil saat logout
    fun hapus(context: Context) {
        pref(context).edit().clear().apply()
    }
}