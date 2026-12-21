package com.example.projek_aisyah.notifikasi

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.projek_aisyah.data.MediRepository
import com.example.projek_aisyah.data.Pengaturan
import com.example.projek_aisyah.data.Sesi
import java.util.Date
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Obat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object PenjadwalAlarm {

    // Kunci data yang dititipkan ke alarm
    const val EXTRA_TANGGAL = "tanggal"
    const val EXTRA_JAM = "jam"
    const val EXTRA_OBAT_ID = "obat_id"
    const val EXTRA_NAMA = "nama"
    const val EXTRA_INFO = "info"

    private const val REQ_ALARM_UTAMA = 1000

    // 1 jadwal alarm berikutnya
    data class JadwalBerikut(
        val waktuMillis: Long,
        val tanggal: String,      // "2026-12-07"
        val jam: String,          // "08:00"
        val obatList: List<Obat>  // obat yang harus diminum di jam itu
    )

    // Ambil obat dari Supabase, lalu pasang alarm untuk jam minum terdekat
    suspend fun jadwalkanSemua(context: Context) {
        if (!Sesi.sudahLogin(context) || !Pengaturan.notifikasiAktif(context)) {
            batalkan(context)
            return
        }
        try {
            val obatList = MediRepository.ambilObat(context)
            val berikut = cariJadwalBerikut(obatList)
            if (berikut == null) {
                batalkan(context)
                Log.d("PenjadwalAlarm", "Tidak ada jadwal, alarm dibatalkan")
            } else {
                pasangAlarm(context, berikut)
                Log.d("PenjadwalAlarm",
                    "Alarm dipasang: ${berikut.tanggal} ${berikut.jam} (${berikut.obatList.size} obat)")
            }
        } catch (e: Exception) {
            Log.e("PenjadwalAlarm", "Gagal menjadwalkan: ${e.message}")
        }
    }

    // Untuk layar Pengingat: Pair(sudah diminum, total) dosis hari ini
    suspend fun ringkasanHariIni(context: Context): Pair<Int, Int> {
        val obatList = MediRepository.ambilObat(context)
        val riwayatList = MediRepository.ambilRiwayat(context)
        val hariIni = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        val sudah = riwayatList
            .filter { it.tanggal == hariIni && it.status == "Diminum" }
            .map { "${it.obatId}|${it.jam.take(5)}" }
            .toSet()

        var total = 0
        var diminum = 0
        for (o in obatList) {
            if (!jadwalDiTanggal(o.frekuensiHari, o.createdAt, hariIni)) continue
            val awal = parseJam(o.jamMulai) ?: continue
            for (j in hitungJadwal(awal.first, awal.second, o.kaliPerHari)) {
                total++
                if ("${o.id}|$j" in sudah) diminum++
            }
        }
        return Pair(diminum, total)
    }

    // Cari jam minum terdekat setelah sekarang (dicek sampai 7 hari ke depan)
    private fun cariJadwalBerikut(obatList: List<Obat>): JadwalBerikut? {
        val fmtYmd = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sekarang = System.currentTimeMillis()

        for (hari in 0..7) {
            val kal = Calendar.getInstance()
            kal.add(Calendar.DAY_OF_MONTH, hari)
            val tglStr = fmtYmd.format(kal.time)

            // Kelompokkan obat per jam, contoh: "08:00" -> [Paracetamol, Vitamin C]
            val perJam = sortedMapOf<String, MutableList<Obat>>()
            for (o in obatList) {
                if (!jadwalDiTanggal(o.frekuensiHari, o.createdAt, tglStr)) continue
                val awal = parseJam(o.jamMulai) ?: continue
                for (j in hitungJadwal(awal.first, awal.second, o.kaliPerHari)) {
                    perJam.getOrPut(j) { mutableListOf() }.add(o)
                }
            }

            // Jam pertama yang masih di depan
            for ((jam, daftar) in perJam) {
                val (h, m) = jam.split(":").map { it.toInt() }
                val waktu = Calendar.getInstance().apply {
                    timeInMillis = kal.timeInMillis
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                if (waktu > sekarang) return JadwalBerikut(waktu, tglStr, jam, daftar)
            }
        }
        return null
    }

    private fun pasangAlarm(context: Context, j: JadwalBerikut) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_TANGGAL, j.tanggal)
            putExtra(EXTRA_JAM, j.jam)
            putExtra(EXTRA_OBAT_ID, j.obatList.map { it.id ?: -1L }.toLongArray())
            putExtra(EXTRA_NAMA, j.obatList.map { it.nama }.toTypedArray())
            putExtra(EXTRA_INFO, j.obatList.map { it.infoDosis }.toTypedArray())
        }
        val pi = PendingIntent.getBroadcast(
            context, REQ_ALARM_UTAMA, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val am = context.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            // Cadangan kalau izin alarm tepat waktu tidak ada (bisa telat beberapa menit)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, j.waktuMillis, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, j.waktuMillis, pi)
        }
    }

    fun batalkan(context: Context) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context, REQ_ALARM_UTAMA, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) context.getSystemService(AlarmManager::class.java).cancel(pi)
    }

    // ---------- Helper (sama kayak di Beranda & Jadwal) ----------

    private fun jadwalDiTanggal(frekuensiHari: Int, createdAt: String?, tglStr: String): Boolean {
        val mulai = createdAt?.take(10) ?: return true
        val selisih = selisihHari(mulai, tglStr)
        if (selisih < 0) return false
        if (frekuensiHari <= 1) return true
        return selisih % frekuensiHari == 0
    }

    private fun selisihHari(mulaiYmd: String, tglYmd: String): Int {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val a = fmt.parse(mulaiYmd) ?: return 0
        val b = fmt.parse(tglYmd) ?: return 0
        return ((b.time - a.time) / (1000L * 60 * 60 * 24)).toInt()
    }

    private fun hitungJadwal(jamMulai: Int, menitMulai: Int, kali: Int): List<String> {
        val offsets = when (kali) {
            2 -> listOf(0, 12)
            3 -> listOf(0, 7, 14)
            else -> listOf(0)
        }
        return offsets.map { off ->
            val h = (jamMulai + off) % 24
            String.format(Locale.US, "%02d:%02d", h, menitMulai)
        }
    }

    private fun parseJam(raw: String?): Pair<Int, Int>? {
        if (raw.isNullOrBlank()) return null
        val b = raw.split(":")
        val h = b.getOrNull(0)?.toIntOrNull() ?: return null
        val m = b.getOrNull(1)?.toIntOrNull() ?: 0
        return Pair(h, m)
    }
}