package com.example.projek_aisyah.notifikasi

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotifHelper {

    const val CHANNEL_ID = "pengingat_obat"

    // Channel wajib dibuat dulu sebelum notifikasi bisa muncul (Android 8 ke atas)
    fun buatChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pengingat minum obat",
            NotificationManager.IMPORTANCE_HIGH   // HIGH = notifikasi nongol dari atas layar
        ).apply {
            description = "Notifikasi saat waktunya minum obat"
            enableVibration(true)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}