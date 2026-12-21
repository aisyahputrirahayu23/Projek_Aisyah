package com.example.projek_aisyah.Riwayat

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.InfoOffline
import com.example.projek_aisyah.R
import com.example.projek_aisyah.data.MediRepository
import com.example.projek_aisyah.data.Sesi
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Obat
import com.example.projek_aisyah.data.model.Riwayat
import com.example.projek_aisyah.databinding.FragmentRiwayatBinding
import com.example.projek_aisyah.databinding.HeaderRiwayatBinding
import com.example.projek_aisyah.databinding.ItemBarRiwayatBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class RiwayatFragment : Fragment() {

    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!

    // Header disimpan supaya bisa diisi ulang setelah data dari Supabase datang
    private var header: HeaderRiwayatBinding? = null

    private val semuaRiwayat = mutableListOf<RiwayatModel>()
    private var filterStatus: String? = null   // null = semua

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRiwayatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Header (judul, kartu kepatuhan, grafik) harus dipasang sebelum setAdapter
        val h = HeaderRiwayatBinding.inflate(
            LayoutInflater.from(requireContext()), binding.listViewRiwayat, false
        )
        header = h
        h.tvPersen.text = "-"
        h.tvKeteranganPersen.text = "Memuat..."
        h.tvJudulKemarin.text = "Riwayat terbaru"
        binding.listViewRiwayat.addHeaderView(h.root, null, false)

        binding.listViewRiwayat.adapter = RiwayatAdapter(requireContext(), semuaRiwayat)

        // Aksi saat item diklik
        binding.listViewRiwayat.setOnItemClickListener { parent, _, position, _ ->
            val item = parent.getItemAtPosition(position) as? RiwayatModel
                ?: return@setOnItemClickListener
            Toast.makeText(
                requireContext(),
                "Kamu memilih: ${item.namaObat} (${item.jam} - ${item.status})",
                Toast.LENGTH_SHORT
            ).show()
        }

        // CHIP GROUP: filter riwayat berdasarkan status
        h.chipGroupFilter.setOnCheckedStateChangeListener { group, checkedIds ->
            val selectedChipId = checkedIds.firstOrNull()
            if (selectedChipId != null) {
                val chip = group.findViewById<Chip>(selectedChipId)
                filterStatus = if (selectedChipId == R.id.chipSemua) null else chip.text.toString()
                tampilkan()
                Toast.makeText(requireContext(), "Filter: ${chip.text}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) loadRiwayat()
    }

    // GET /obat + GET /riwayat
    private fun loadRiwayat() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val obatList = MediRepository.ambilObat(requireContext())
                val riwayatList = MediRepository.ambilRiwayat(requireContext())
                if (_binding == null) return@launch

                semuaRiwayat.clear()
                // Riwayat yang tersimpan di Supabase (Diminum)
                semuaRiwayat.addAll(riwayatList.map {
                    RiwayatModel(it.namaObat, it.jam.take(5), it.catatan ?: "-", it.status, it.tanggal)
                })
                // Dosis terlewat (dihitung, tidak disimpan)
                semuaRiwayat.addAll(hitungTerlewat(obatList, riwayatList))
                // Urutkan dari yang terbaru
                semuaRiwayat.sortWith(
                    compareByDescending<RiwayatModel> { it.tanggal }.thenByDescending { it.jam }
                )
                tampilkan()
                isiHeader(obatList, riwayatList)
                InfoOffline.tampilkan(binding.root)
            } catch (e: Exception) {
                if (_binding != null)
                    Toast.makeText(requireContext(), "Gagal memuat riwayat", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun tampilkan() {
        val hasil = filterStatus?.let { s -> semuaRiwayat.filter { it.status == s } } ?: semuaRiwayat.toList()
        binding.listViewRiwayat.adapter = RiwayatAdapter(requireContext(), hasil)
    }

    // Hitung kepatuhan 7 hari terakhir + gambar grafik batang
    private fun isiHeader(obatList: List<Obat>, riwayatList: List<Riwayat>) {
        val h = header ?: return
        val localeId = Locale("id", "ID")
        val fmtHari = SimpleDateFormat("EEE", localeId)
        val fmtYmd = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = fmtYmd.format(Date())
        val now = Calendar.getInstance()
        val menitSekarang = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        // Kumpulan dosis yang sudah diminum, bentuknya "tanggal|obatId|jam"
        val sudahDiminum = riwayatList
            .filter { it.status == "Diminum" }
            .map { "${it.tanggal}|${it.obatId}|${it.jam.take(5)}" }
            .toSet()

        h.layoutBar.removeAllViews()
        var totalTarget = 0
        var totalDiminum = 0

        // Mulai dari 6 hari lalu sampai hari ini
        val kalender = Calendar.getInstance()
        kalender.add(Calendar.DAY_OF_MONTH, -6)

        for (i in 0 until 7) {
            val tglStr = fmtYmd.format(kalender.time)
            val hariIni = tglStr == todayStr

            // Hitung target dan yang diminum di tanggal ini
            var target = 0
            var diminum = 0
            for (o in obatList) {
                if (!jadwalDiTanggal(o.frekuensiHari, o.createdAt, tglStr)) continue
                val awal = parseJam(o.jamMulai) ?: continue
                for (j in hitungJadwal(awal.first, awal.second, o.kaliPerHari)) {
                    val sudah = "$tglStr|${o.id}|$j" in sudahDiminum
                    val (jj, mm) = parseHHmm(j)
                    // Hari ini: dosis yang belum waktunya dan belum diminum tidak dihitung
                    if (hariIni && !sudah && jj * 60 + mm >= menitSekarang) continue
                    target++
                    if (sudah) diminum++
                }
            }
            totalTarget += target
            totalDiminum += diminum

            // Batang grafik
            val bar = ItemBarRiwayatBinding.inflate(
                LayoutInflater.from(requireContext()), h.layoutBar, false
            )
            bar.tvHariBar.text = fmtHari.format(kalender.time)

            val rasio = if (target == 0) 0f else diminum.toFloat() / target
            val params = bar.cardBar.layoutParams
            params.height = dp((rasio * 80).roundToInt().coerceAtLeast(8))
            bar.cardBar.layoutParams = params

            val warna = when {
                target == 0 -> R.color.mr_stroke   // tidak ada jadwal
                hariIni -> R.color.mr_coral
                else -> R.color.mr_teal
            }
            bar.cardBar.setCardBackgroundColor(ContextCompat.getColor(requireContext(), warna))
            if (hariIni) {
                bar.tvHariBar.setTextColor(ContextCompat.getColor(requireContext(), R.color.mr_coral_text))
                bar.tvHariBar.setTypeface(null, Typeface.BOLD)
            }

            h.layoutBar.addView(bar.root)
            kalender.add(Calendar.DAY_OF_MONTH, 1)
        }

        // Persentase kepatuhan
        if (totalTarget == 0) {
            h.tvPersen.text = "0%"
            h.tvKeteranganPersen.text = "Belum ada jadwal 7 hari terakhir"
        } else {
            val persen = (totalDiminum * 100f / totalTarget).roundToInt()
            h.tvPersen.text = "$persen%"
            h.tvKeteranganPersen.text = "$totalDiminum dari $totalTarget dosis diminum"
        }
    }

    // Dosis yang jamnya sudah lewat tapi belum ada catatan "Diminum" (7 hari terakhir)
    private fun hitungTerlewat(obatList: List<Obat>, riwayatList: List<Riwayat>): List<RiwayatModel> {
        val fmtYmd = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = fmtYmd.format(Date())
        val now = Calendar.getInstance()
        val menitSekarang = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val sudahDiminum = kunciTercatat(riwayatList)

        val hasil = mutableListOf<RiwayatModel>()
        val kalender = Calendar.getInstance()
        kalender.add(Calendar.DAY_OF_MONTH, -6)

        for (i in 0 until 7) {
            val tglStr = fmtYmd.format(kalender.time)
            val hariIni = tglStr == todayStr
            for (o in obatList) {
                if (!jadwalDiTanggal(o.frekuensiHari, o.createdAt, tglStr)) continue
                val awal = parseJam(o.jamMulai) ?: continue
                for (j in hitungJadwal(awal.first, awal.second, o.kaliPerHari)) {
                    if ("$tglStr|${o.id}|$j" in sudahDiminum) continue      // sudah diminum
                    val (jj, mm) = parseHHmm(j)
                    if (hariIni && jj * 60 + mm >= menitSekarang) continue  // belum waktunya
                    hasil.add(
                        RiwayatModel(o.nama, j, o.infoDosis, "Terlewat", tglStr)
                    )
                }
            }
            kalender.add(Calendar.DAY_OF_MONTH, 1)
        }
        return hasil
    }

    // Kumpulan dosis yang sudah diminum, bentuknya "tanggal|obatId|jam"
    // Dosis yang sudah punya catatan apa pun (Diminum, Tertunda, Terlewat),
    // bentuknya "tanggal|obatId|jam"
    private fun kunciTercatat(riwayatList: List<Riwayat>): Set<String> =
        riwayatList.map { "${it.tanggal}|${it.obatId}|${it.jam.take(5)}" }.toSet()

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

    private fun dp(nilai: Int): Int = (nilai * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        header = null
        _binding = null
    }
}