package com.example.projek_aisyah.notifikasi

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Riwayat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AksiPengingat {

    // Jeda tunda dan batas Terlewat otomatis (menit).
    // Buat ngetes boleh diganti 1 dulu biar gak nunggu lama, nanti balikin ke 10.
    private const val JEDA_MENIT = 10

    private const val REQ_TUNDA = 3000
    private const val REQ_BATAS = 5000

    private fun jamSekarang() = SimpleDateFormat("HH:mm", Locale.US).format(Date())

    // Catatan riwayat yang sudah ada untuk slot ini, per obat
    private suspend fun riwayatSlot(slot: SlotPengingat): Map<Long, Riwayat> =
        RetrofitClient.service.getRiwayat(RetrofitClient.API_KEY)
            .filter { it.tanggal == slot.tanggal && it.jam.take(5) == slot.jam && it.obatId != null }
            .groupBy { it.obatId!! }
            .mapValues { (_, daftar) -> daftar.firstOrNull { it.status == "Diminum" } ?: daftar.first() }

    // Simpan status semua obat di slot (PATCH kalau barisnya sudah ada, POST kalau belum).
    // Obat yang sudah Diminum tidak ditimpa.
    private suspend fun simpanStatus(
        slot: SlotPengingat,
        status: String,
        catatan: (String) -> String
    ): Boolean {
        return try {
            val api = RetrofitClient.service
            val ada = riwayatSlot(slot)
            var semuaOk = true
            slot.obatIds.forEachIndexed { i, id ->
                val lama = ada[id]
                if (lama?.status == "Diminum") return@forEachIndexed
                val baru = Riwayat(
                    obatId = id,
                    namaObat = slot.nama[i],
                    tanggal = slot.tanggal,
                    jam = slot.jam,
                    status = status,
                    catatan = catatan(slot.info.getOrElse(i) { "" })
                )
                val res = if (lama?.id != null) {
                    api.editRiwayat(RetrofitClient.API_KEY, "eq.${lama.id}", baru)
                } else {
                    api.addRiwayat(RetrofitClient.API_KEY, baru)
                }
                if (!res.isSuccessful) semuaOk = false
            }
            semuaOk
        } catch (e: Exception) {
            false
        }
    }

    // Tombol "Sudah minum"
    suspend fun sudahMinum(context: Context, slot: SlotPengingat): Boolean {
        batalkanAlarmSlot(context, slot)
        val jam = jamSekarang()
        return simpanStatus(slot, "Diminum") { info ->
            if (slot.tundaKe > 0) "$info · ditunda, diminum jam $jam" else "$info · diminum jam $jam"
        }
    }

    // Tombol "Tunda 10 menit"
    suspend fun tunda(context: Context, slot: SlotPengingat): Boolean {
        pasangAlarm(context, slot.copy(tundaKe = slot.tundaKe + 1), AlarmReceiver.MODE_TUNDA, REQ_TUNDA)
        val jam = jamSekarang()
        return simpanStatus(slot, "Tertunda") { info -> "$info · ditunda ke-${slot.tundaKe + 1} ($jam)" }
    }

    // Tombol "Lewati"
    suspend fun lewati(context: Context, slot: SlotPengingat): Boolean {
        batalkanAlarmSlot(context, slot)
        val jam = jamSekarang()
        return simpanStatus(slot, "Terlewat") { info -> "$info · dilewati jam $jam" }
    }

    // 10 menit setelah pengingat ke-4 tetap tidak direspon
    suspend fun terlewatOtomatis(context: Context, slot: SlotPengingat) {
        NotifPengingat.tutup(context, slot)
        simpanStatus(slot, "Terlewat") { info -> "$info · tidak direspon setelah 3x tunda" }
    }

    // Buang obat yang ternyata sudah Diminum. null = semua sudah diminum.
    suspend fun saringBelumDiminum(slot: SlotPengingat): SlotPengingat? {
        val ada = try {
            riwayatSlot(slot)
        } catch (e: Exception) {
            return slot   // tidak ada internet: tampilkan semua saja
        }
        val sisa = slot.obatIds.indices.filter { ada[slot.obatIds[it]]?.status != "Diminum" }
        if (sisa.isEmpty()) return null
        return slot.copy(
            obatIds = sisa.map { slot.obatIds[it] },
            nama = sisa.map { slot.nama[it] },
            info = sisa.map { slot.info.getOrElse(it) { "" } }
        )
    }

    fun pasangAlarmBatas(context: Context, slot: SlotPengingat) {
        pasangAlarm(context, slot, AlarmReceiver.MODE_BATAS, REQ_BATAS)
    }

    // Alarm JEDA_MENIT dari sekarang
    private fun pasangAlarm(context: Context, slot: SlotPengingat, mode: String, reqDasar: Int) {
        val intent = slot.isiKe(Intent(context, AlarmReceiver::class.java))
            .putExtra(AlarmReceiver.EXTRA_MODE, mode)
        val pi = PendingIntent.getBroadcast(
            context, reqDasar + slot.menit, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val waktu = System.currentTimeMillis() + JEDA_MENIT * 60 * 1000L
        val am = context.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, pi)
        }
    }

    // Batalkan alarm tunda dan batas milik slot ini
    private fun batalkanAlarmSlot(context: Context, slot: SlotPengingat) {
        val am = context.getSystemService(AlarmManager::class.java)
        for (req in listOf(REQ_TUNDA, REQ_BATAS)) {
            val pi = PendingIntent.getBroadcast(
                context, req + slot.menit, Intent(context, AlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) am.cancel(pi)
        }
    }
}