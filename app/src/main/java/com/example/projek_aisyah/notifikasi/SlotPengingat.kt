package com.example.projek_aisyah.notifikasi

import android.content.Intent

// 1 slot pengingat: tanggal + jam + obat-obat yang harus diminum di jam itu
data class SlotPengingat(
    val tanggal: String,          // "2026-12-07"
    val jam: String,              // "08:00"
    val obatIds: List<Long>,
    val nama: List<String>,
    val info: List<String>,       // "1 tablet · setelah makan"
    val tundaKe: Int = 0          // sudah ditunda berapa kali (0 sampai 3)
) {
    // Jam dalam menit, dipakai sebagai id notifikasi dan kode alarm
    val menit: Int
        get() = jam.split(":").let { it[0].toInt() * 60 + it[1].toInt() }

    // Titipkan data slot ke intent
    fun isiKe(intent: Intent): Intent = intent.apply {
        putExtra(PenjadwalAlarm.EXTRA_TANGGAL, tanggal)
        putExtra(PenjadwalAlarm.EXTRA_JAM, jam)
        putExtra(PenjadwalAlarm.EXTRA_OBAT_ID, obatIds.toLongArray())
        putExtra(PenjadwalAlarm.EXTRA_NAMA, nama.toTypedArray())
        putExtra(PenjadwalAlarm.EXTRA_INFO, info.toTypedArray())
        putExtra(EXTRA_TUNDA_KE, tundaKe)
    }

    companion object {
        const val EXTRA_TUNDA_KE = "tunda_ke"

        // Ambil data slot dari intent
        fun dari(intent: Intent): SlotPengingat? {
            val tanggal = intent.getStringExtra(PenjadwalAlarm.EXTRA_TANGGAL) ?: return null
            val jam = intent.getStringExtra(PenjadwalAlarm.EXTRA_JAM) ?: return null
            val ids = intent.getLongArrayExtra(PenjadwalAlarm.EXTRA_OBAT_ID) ?: return null
            val nama = intent.getStringArrayExtra(PenjadwalAlarm.EXTRA_NAMA) ?: return null
            val info = intent.getStringArrayExtra(PenjadwalAlarm.EXTRA_INFO) ?: arrayOf()
            return SlotPengingat(
                tanggal, jam, ids.toList(), nama.toList(), info.toList(),
                intent.getIntExtra(EXTRA_TUNDA_KE, 0)
            )
        }
    }
}