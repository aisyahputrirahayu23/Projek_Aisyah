package com.example.projek_aisyah.notifikasi

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.projek_aisyah.R
import com.example.projek_aisyah.data.Pengaturan

object NotifPengingat {

    fun tampilkan(context: Context, slot: SlotPengingat) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        NotifHelper.buatChannel(context)

        val judul = if (slot.tundaKe == 0) "${slot.jam} · Waktunya minum obat"
        else "${slot.jam} · Pengingat ke-${slot.tundaKe + 1}"
        val isi = slot.nama.indices.joinToString("\n") { i ->
            "${slot.nama[i]} · ${slot.info.getOrElse(i) { "" }}"
        }

        // Notifikasi diketuk -> buka layar Pengingat
        val bukaLayar = PendingIntent.getActivity(
            context, slot.menit,
            slot.isiKe(Intent(context, PengingatActivity::class.java))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, NotifHelper.channelAktif(context))
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(judul)
            .setContentText(slot.nama.joinToString(", "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(isi))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(bukaLayar)
            .addAction(0, "Sudah minum", aksi(context, slot, AksiReceiver.ACTION_MINUM, 1))

        // Tombol Tunda hilang setelah ditunda 3x
        if (slot.tundaKe < 3) {
            val menit = Pengaturan.lamaTunda(context)
            builder.addAction(0, "Tunda $menit menit", aksi(context, slot, AksiReceiver.ACTION_TUNDA, 2))
        }
        builder.addAction(0, "Lewati", aksi(context, slot, AksiReceiver.ACTION_LEWATI, 3))

        NotificationManagerCompat.from(context).notify(slot.menit, builder.build())
    }

    fun tutup(context: Context, slot: SlotPengingat) {
        NotificationManagerCompat.from(context).cancel(slot.menit)
    }

    // Tombol di notifikasi -> dikirim ke AksiReceiver
    private fun aksi(context: Context, slot: SlotPengingat, action: String, urutan: Int): PendingIntent {
        val intent = slot.isiKe(Intent(context, AksiReceiver::class.java)).setAction(action)
        return PendingIntent.getBroadcast(
            context, 10000 + slot.menit * 10 + urutan, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}