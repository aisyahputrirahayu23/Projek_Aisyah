package com.example.projek_aisyah.notifikasi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AksiReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MINUM = "com.example.projek_aisyah.MINUM"
        const val ACTION_TUNDA = "com.example.projek_aisyah.TUNDA"
        const val ACTION_LEWATI = "com.example.projek_aisyah.LEWATI"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val slot = SlotPengingat.dari(intent) ?: return
        val app = context.applicationContext

        NotifPengingat.tutup(app, slot)

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val berhasil = when (intent.action) {
                    ACTION_MINUM -> AksiPengingat.sudahMinum(app, slot)
                    ACTION_TUNDA -> AksiPengingat.tunda(app, slot)
                    ACTION_LEWATI -> AksiPengingat.lewati(app, slot)
                    else -> true
                }
                // Gagal (misal tidak ada internet): munculkan lagi biar bisa dicoba ulang
                if (!berhasil && intent.action != ACTION_TUNDA) {
                    NotifPengingat.tampilkan(app, slot)
                }
            } finally {
                pending.finish()
            }
        }
    }
}