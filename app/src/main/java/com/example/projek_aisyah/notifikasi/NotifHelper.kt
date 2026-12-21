package com.example.projek_aisyah.notifikasi

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.example.projek_aisyah.data.Pengaturan

object NotifHelper {

    // Channel bersuara (id lama, supaya channel yang sudah ada di HP tetap terpakai)
    const val CHANNEL_ID = "pengingat_obat"
    // Channel tanpa suara dan getar
    const val CHANNEL_SENYAP = "pengingat_obat_senyap"

    // Channel wajib dibuat dulu sebelum notifikasi bisa muncul (Android 8 ke atas).
    // Setelan suara/getar channel tidak bisa diubah setelah dibuat, makanya dibuat 2 channel.
    fun buatChannel(context: Context) {
        val bersuara = NotificationChannel(
            CHANNEL_ID,
            "Pengingat minum obat",
            NotificationManager.IMPORTANCE_HIGH   // HIGH = notifikasi nongol dari atas layar
        ).apply {
            description = "Notifikasi saat waktunya minum obat"
            enableVibration(true)
        }

        val senyap = NotificationChannel(
            CHANNEL_SENYAP,
            "Pengingat minum obat (senyap)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi tanpa suara dan getar"
            setSound(null, null)
            enableVibration(false)
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(listOf(bersuara, senyap))
    }

    // Channel yang dipakai sesuai switch "Suara & getar" di Profil
    fun channelAktif(context: Context): String =
        if (Pengaturan.suaraAktif(context)) CHANNEL_ID else CHANNEL_SENYAP
}