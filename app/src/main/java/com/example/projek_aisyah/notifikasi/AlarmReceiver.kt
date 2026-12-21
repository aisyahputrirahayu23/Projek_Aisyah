package com.example.projek_aisyah.notifikasi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.projek_aisyah.data.Pengaturan
import com.example.projek_aisyah.data.Sesi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_MODE = "mode"
        const val MODE_UTAMA = "utama"   // jam minum
        const val MODE_TUNDA = "tunda"   // 10 menit setelah ditunda
        const val MODE_BATAS = "batas"   // 10 menit setelah pengingat ke-4
    }

    override fun onReceive(context: Context, intent: Intent) {
        // Sudah logout atau notifikasi dimatikan: jangan tampilkan apa pun
        if (!Sesi.sudahLogin(context) || !Pengaturan.notifikasiAktif(context)) return
        val slot = SlotPengingat.dari(intent) ?: return
        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_UTAMA
        val app = context.applicationContext

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (mode == MODE_BATAS) {
                    AksiPengingat.terlewatOtomatis(app, slot)
                } else {
                    // Jangan ingatkan obat yang ternyata sudah diminum
                    val sisa = AksiPengingat.saringBelumDiminum(app, slot)
                    if (sisa != null) {
                        NotifPengingat.tampilkan(app, sisa)
                        // Pengingat ke-4: siapkan Terlewat otomatis kalau tetap dicuekin
                        if (sisa.tundaKe >= 3) AksiPengingat.pasangAlarmBatas(app, sisa)
                    }
                    // Estafet: pasang alarm jam minum berikutnya
                    if (mode == MODE_UTAMA) PenjadwalAlarm.jadwalkanSemua(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}