package com.example.projek_aisyah.Jadwal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.R
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Obat
import com.example.projek_aisyah.data.model.Riwayat
import com.example.projek_aisyah.databinding.FragmentJadwalHarianBinding
import com.example.projek_aisyah.databinding.ItemHariBinding
import com.example.projek_aisyah.databinding.ItemJadwalBerandaBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class JadwalHarianFragment : Fragment() {

    private var _binding: FragmentJadwalHarianBinding? = null
    private val binding get() = _binding!!

    private var obatList: List<Obat> = emptyList()
    private var riwayatList: List<Riwayat> = emptyList()

    private var offsetAwal = 0                        // geser blok 7 hari
    private var tanggalTerpilih: Calendar = Calendar.getInstance()

    // 1 dosis obat pada tanggal yang dipilih
    data class Dosis(
        val obatId: Long?,
        val nama: String,
        val info: String,      // contoh "1 tablet · setelah makan"
        val jam: String,       // "HH:mm"
        val menit: Int,        // jam dalam menit
        val status: String,    // "Diminum", "Tertunda", "Terlewat", atau "" (belum ada catatan)
        val riwayatId: Long?   // id baris riwayat kalau sudah ada
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJadwalHarianBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnPrev.setOnClickListener {
            offsetAwal -= 7
            buildStrip()
        }
        binding.btnNext.setOnClickListener {
            offsetAwal += 7
            buildStrip()
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) muatData()
    }

    private fun muatData() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                obatList = RetrofitClient.service.getObat(RetrofitClient.API_KEY)
                riwayatList = RetrofitClient.service.getRiwayat(RetrofitClient.API_KEY)
                if (_binding == null) return@launch
                buildStrip()
                tampilkanJadwal()
            } catch (e: Exception) {
                if (_binding != null)
                    Toast.makeText(requireContext(), "Gagal memuat data", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Bikin strip 7 hari
    private fun buildStrip() {
        if (_binding == null) return
        binding.layoutHari.removeAllViews()

        val localeId = Locale("id", "ID")
        val fmtHari = SimpleDateFormat("EEE", localeId)
        val fmtTgl = SimpleDateFormat("d", localeId)
        val fmtYmd = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val tglTerpilihStr = fmtYmd.format(tanggalTerpilih.time)
        val kartuList = mutableListOf<Pair<ItemHariBinding, String>>()

        val kal = Calendar.getInstance()
        kal.add(Calendar.DAY_OF_MONTH, offsetAwal)

        for (i in 0 until 7) {
            val item = ItemHariBinding.inflate(LayoutInflater.from(requireContext()), binding.layoutHari, false)
            item.tvNamaHari.text = fmtHari.format(kal.time)
            item.tvTanggalHari.text = fmtTgl.format(kal.time)
            val ymd = fmtYmd.format(kal.time)
            val tglIni = kal.clone() as Calendar

            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            if (i < 6) params.marginEnd = dp(6)
            item.root.layoutParams = params

            item.root.setOnClickListener {
                tanggalTerpilih = tglIni
                buildStrip()
                tampilkanJadwal()
            }

            binding.layoutHari.addView(item.root)
            kartuList.add(Pair(item, ymd))
            kal.add(Calendar.DAY_OF_MONTH, 1)
        }

        // Highlight yang terpilih
        for ((item, ymd) in kartuList) {
            val aktif = ymd == tglTerpilihStr
            item.root.setCardBackgroundColor(
                ContextCompat.getColor(requireContext(), if (aktif) R.color.mr_teal else android.R.color.white)
            )
            item.tvNamaHari.setTextColor(
                ContextCompat.getColor(requireContext(), if (aktif) R.color.mr_mint else R.color.mr_ink_soft)
            )
            item.tvTanggalHari.setTextColor(
                ContextCompat.getColor(requireContext(), if (aktif) android.R.color.white else R.color.mr_ink)
            )
        }

        binding.tvLabelTanggal.text = labelTanggal(tanggalTerpilih)
    }

    private fun tampilkanJadwal() {
        if (_binding == null) return
        val fmtYmd = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val tglStr = fmtYmd.format(tanggalTerpilih.time)
        val todayStr = fmtYmd.format(Date())
        val menitSekarang = menitSekarang()

        val list = mutableListOf<Dosis>()
        for (o in obatList) {
            if (!jadwalDiTanggal(o.frekuensiHari, o.createdAt, tglStr)) continue
            val awal = parseJam(o.jamMulai) ?: continue
            for (j in hitungJadwal(awal.first, awal.second, o.kaliPerHari)) {
                val (h, m) = parseHHmm(j)
                val catatan = cariRiwayat(o.id, tglStr, j)
                list.add(
                    Dosis(o.id, o.nama, o.infoDosis, j, h * 60 + m,
                        catatan?.status ?: "", catatan?.id)
                )
            }
        }
        list.sortBy { it.menit }

        binding.layoutJadwal.removeAllViews()
        binding.tvKosong.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE

        for (d in list) {
            val row = ItemJadwalBerandaBinding.inflate(LayoutInflater.from(requireContext()), binding.layoutJadwal, false)
            row.tvJamRow.text = d.jam
            row.tvNamaRow.text = d.nama
            row.tvInfoRow.text = d.info

            val terlewat = d.status == "Terlewat" ||
                    (d.status == "" && (tglStr < todayStr || (tglStr == todayStr && d.menit < menitSekarang)))

            val (teks, bg, tx) = when {
                d.status == "Diminum" -> Triple("Diminum", R.color.mr_green_soft, R.color.mr_green_text)
                d.status == "Tertunda" -> Triple("Tertunda", R.color.mr_yellow_soft, R.color.mr_yellow_text)
                terlewat -> Triple("Terlewat", R.color.mr_coral_soft, R.color.mr_coral_text)
                else -> Triple("Terjadwal", R.color.mr_gray_soft, R.color.mr_gray_text)
            }
            row.tvStatusRow.text = teks
            row.cardStatusRow.setCardBackgroundColor(ContextCompat.getColor(requireContext(), bg))
            row.tvStatusRow.setTextColor(ContextCompat.getColor(requireContext(), tx))

            row.root.setOnClickListener { klikDosis(d, tglStr, todayStr, menitSekarang) }
            binding.layoutJadwal.addView(row.root)
        }
    }

    // Cari catatan riwayat 1 dosis. Kalau ada yang Diminum, itu yang dipakai.
    private fun cariRiwayat(obatId: Long?, tglStr: String, jam: String): Riwayat? {
        val cocok = riwayatList.filter { it.obatId == obatId && it.tanggal == tglStr && it.jam.take(5) == jam }
        return cocok.firstOrNull { it.status == "Diminum" } ?: cocok.firstOrNull()
    }

    // Saat obat diketuk
    private fun klikDosis(d: Dosis, tglStr: String, todayStr: String, menitSekarang: Int) {
        if (d.status == "Diminum") {
            Toast.makeText(requireContext(), "${d.nama} jam ${d.jam} sudah ditandai diminum", Toast.LENGTH_SHORT).show()
            return
        }
        if (tglStr > todayStr) {
            Toast.makeText(requireContext(), "Belum bisa menandai jadwal hari berikutnya", Toast.LENGTH_SHORT).show()
            return
        }

        val lebihAwal = tglStr == todayStr && d.menit > menitSekarang
        val pesan = when (d.status) {
            "Tertunda" -> "Obat ini sebelumnya ditunda. Sudah diminum sekarang?"
            "Terlewat" -> "Obat ini sebelumnya dilewati. Sudah diminum sekarang?"
            else -> "Apakah obat ini sudah diminum?"
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(d.nama)
            .setMessage("$pesan\n${d.info} · jadwal jam ${d.jam}")
            .setPositiveButton("Ya") { _, _ ->
                if (lebihAwal) tanyaLebihAwal(d, tglStr) else simpanDiminum(d, tglStr, false)
            }
            .setNegativeButton("Tidak", null)
            .show()
    }

    // Dialog kedua kalau diminum sebelum jam jadwal
    private fun tanyaLebihAwal(d: Dosis, tglStr: String) {
        val jamSekarang = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Minum lebih awal?")
            .setMessage("Jadwal ${d.nama} jam ${d.jam}, sekarang masih jam $jamSekarang.\nYakin sudah diminum lebih awal?")
            .setPositiveButton("Ya, sudah") { _, _ -> simpanDiminum(d, tglStr, true) }
            .setNegativeButton("Tidak", null)
            .show()
    }

    // Simpan sebagai Diminum (kalau sudah ada barisnya, barisnya diubah)
    private fun simpanDiminum(d: Dosis, tglStr: String, lebihAwal: Boolean) {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val jamSekarang = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val catatan = when {
            tglStr != todayStr -> "${d.info} · ditandai belakangan"
            lebihAwal -> "${d.info} · diminum lebih awal ($jamSekarang)"
            d.status == "Tertunda" -> "${d.info} · ditunda, diminum jam $jamSekarang"
            d.status == "Terlewat" -> "${d.info} · dilewati, diminum jam $jamSekarang"
            else -> "${d.info} · diminum jam $jamSekarang"
        }
        val riwayat = Riwayat(
            obatId = d.obatId, namaObat = d.nama, tanggal = tglStr,
            jam = d.jam, status = "Diminum", catatan = catatan
        )

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = RetrofitClient.service
                val res = if (d.riwayatId != null) {
                    api.editRiwayat(RetrofitClient.API_KEY, "eq.${d.riwayatId}", riwayat)
                } else {
                    api.addRiwayat(RetrofitClient.API_KEY, riwayat)
                }
                if (_binding == null) return@launch
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "${d.nama} ditandai sudah diminum", Toast.LENGTH_SHORT).show()
                    muatData()
                } else {
                    Toast.makeText(requireContext(), "Gagal: ${res.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                if (_binding != null)
                    Toast.makeText(requireContext(), "Koneksi gagal", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ---------- Helper ----------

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
            String.format(Locale.getDefault(), "%02d:%02d", h, menitMulai)
        }
    }

    private fun parseJam(raw: String?): Pair<Int, Int>? {
        if (raw.isNullOrBlank()) return null
        val b = raw.split(":")
        val h = b.getOrNull(0)?.toIntOrNull() ?: return null
        val m = b.getOrNull(1)?.toIntOrNull() ?: 0
        return Pair(h, m)
    }

    private fun parseHHmm(s: String): Pair<Int, Int> {
        val b = s.split(":")
        return Pair(b.getOrNull(0)?.toIntOrNull() ?: 0, b.getOrNull(1)?.toIntOrNull() ?: 0)
    }

    private fun menitSekarang(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    private fun labelTanggal(cal: Calendar): String {
        val localeId = Locale("id", "ID")
        val fmtTgl = SimpleDateFormat("d MMM", localeId)
        val fmtHari = SimpleDateFormat("EEEE", localeId)
        val fmtYmd = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = fmtYmd.format(Date())
        val calStr = fmtYmd.format(cal.time)
        return if (calStr == todayStr) "Hari ini, ${fmtTgl.format(cal.time)}"
        else "${fmtHari.format(cal.time)}, ${fmtTgl.format(cal.time)}"
    }

    private fun dp(nilai: Int): Int = (nilai * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}