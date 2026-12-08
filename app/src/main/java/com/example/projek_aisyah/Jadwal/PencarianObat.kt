package com.example.projek_aisyah.Jadwal


// Dipasang di tiap fragment tab obat supaya bisa menerima kata kunci pencarian
interface PencarianObat {
    fun cari(kataKunci: String)
}