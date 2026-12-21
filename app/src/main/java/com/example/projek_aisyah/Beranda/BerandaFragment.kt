package com.example.projek_aisyah.Beranda

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.DetailActivity
import com.example.projek_aisyah.InfoOffline
import com.example.projek_aisyah.R
import com.example.projek_aisyah.TambahObatActivity
import com.example.projek_aisyah.data.MediRepository
import com.example.projek_aisyah.data.Sesi
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Riwayat
import com.example.projek_aisyah.databinding.FragmentBerandaBinding
import com.example.projek_aisyah.databinding.ItemJadwalBerandaBinding
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class BerandaFragment : Fragment() {

    private var _binding: FragmentBerandaBinding? = null
    private val binding get() = _binding!!

    // 1 dosis obat pada jam tertentu hari ini
    data class Dosis(
        val obatId: Long?,
        val nama: String,
        val info: String,     // contoh "1 tablet"
        val jam: String,      // "HH:mm"
        val menit: Int,       // jam dalam menit (buat urut & bandingin)
        val diminum: Boolean,
        val riwayatId: Long? = null     // id baris riwayat untuk dosis ini (kalau sudah ada)
    )

    private var dosisBerikutnya: Dosis? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBerandaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val nama = Sesi.username(requireContext())
        binding.nama.text = "Halo, $nama"
        binding.tvAvatar.text = nama.take(1).uppercase()
        binding.tvTanggal.text =
            SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID")).format(Date())

        binding.btnTandaiMinum.setOnClickListener { tandaiBerikutnya() }

        // Pindah ke tab Jadwal, sama seperti menekan ikon Jadwal di bawah
        binding.btnLihatDetail.setOnClickListener {
            requireActivity()
                .findViewById<BottomNavigationView>(R.id.bottom_nav_view)
                .selectedItemId = R.id.jadwal
        }

        // Grid bentuk obat -> buka Tambah Obat
        listOf(binding.cardTablet, binding.cardKapsul, binding.cardSirup).forEach { card ->
            card.setOnClickListener {
                startActivity(Intent(requireContext(), TambahObatActivity::class.java))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) muatData()
    }

    private fun muatData() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val obatList = MediRepository.ambilObat(requireContext())
                val riwayatList = MediRepository.ambilRiwayat(requireContext())
                if (_binding == null) return@launch

                val hariIni = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val riwayatHariIni = riwayatList.filter { it.tanggal == hariIni && it.status == "Diminum" }

                // Susun semua dosis hari ini dari tiap obat
                val dosisList = mutableListOf<Dosis>()
                for (o in obatList) {
                    if (!jadwalHariIni(o.frekuensiHari, o.createdAt, hariIni)) continue
                    val awal = parseJam(o.jamMulai) ?: continue
                    val jamList = hitungJadwal(awal.first, awal.second, o.kaliPerHari)
                    for (j in jamList) {
                        val (h, m) = parseHHmm(j)
                        val sudah = riwayatHariIni.any { it.obatId == o.id && it.jam.take(5) == j }
                        // Baris riwayat untuk dosis ini (kalau ada, utamakan yang Diminum)
                        val catatanSlot = riwayatList.filter {
                            it.tanggal == hariIni && it.obatId == o.id && it.jam.take(5) == j
                        }
                        val idBaris = (catatanSlot.firstOrNull { it.status == "Diminum" }
                            ?: catatanSlot.firstOrNull())?.id
                        dosisList.add(
                            Dosis(o.id, o.nama, o.infoDosis, j, h * 60 + m, sudah, riwayatId = idBaris)
                        )
                    }
                }
                dosisList.sortBy { it.menit }

                tampilkanData(dosisList)
                InfoOffline.tampilkan(binding.root)
            } catch (e: Exception) {
                if (_binding != null)
                    Toast.makeText(requireContext(), "Gagal memuat data", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun tampilkanData(dosisList: List<Dosis>) {
        val sekarang = Calendar.getInstance()
        val menitSekarang = sekarang.get(Calendar.HOUR_OF_DAY) * 60 + sekarang.get(Calendar.MINUTE)

        // Progress
        val total = dosisList.size
        val diminum = dosisList.count { it.diminum }
        binding.tvProgresDosis.text = "$diminum/$total"
        binding.tvKeteranganProgres.text =
            if (total == 0) "Belum ada jadwal obat" else "$diminum dari $total dosis sudah diminum"
        binding.progressDosis.setProgressCompat(if (total == 0) 0 else diminum * 100 / total, true)

        // Dosis berikutnya = yang pertama belum diminum
        dosisBerikutnya = dosisList.firstOrNull { !it.diminum }
        val berikut = dosisBerikutnya
        if (berikut != null) {
            binding.tvNamaBerikutnya.text = berikut.nama
            binding.tvInfoBerikutnya.text = berikut.info
            binding.tvJamBerikutnya.text = berikut.jam
            binding.tvSisaBerikutnya.text = sisaWaktu(berikut.menit, menitSekarang)
            binding.btnTandaiMinum.isEnabled = true
        } else {
            binding.tvNamaBerikutnya.text = if (total == 0) "Belum ada obat" else "Semua dosis selesai"
            binding.tvInfoBerikutnya.text = "-"
            binding.tvJamBerikutnya.text = "--:--"
            binding.tvSisaBerikutnya.text = ""
            binding.btnTandaiMinum.isEnabled = false
        }

        // Daftar jadwal hari ini
        binding.layoutJadwal.removeAllViews()
        for (d in dosisList) {
            val row = ItemJadwalBerandaBinding.inflate(
                LayoutInflater.from(requireContext()), binding.layoutJadwal, false
            )
            row.tvJamRow.text = d.jam
            row.tvNamaRow.text = d.nama
            row.tvInfoRow.text = d.info

            val (teks, warnaBg, warnaText) = when {
                d.diminum -> Triple("Diminum", R.color.mr_green_soft, R.color.mr_green_text)
                d.menit < menitSekarang -> Triple("Terlewat", R.color.mr_coral_soft, R.color.mr_coral_text)
                else -> Triple("Terjadwal", R.color.mr_gray_soft, R.color.mr_gray_text)
            }
            row.tvStatusRow.text = teks
            row.cardStatusRow.setCardBackgroundColor(ContextCompat.getColor(requireContext(), warnaBg))
            row.tvStatusRow.setTextColor(ContextCompat.getColor(requireContext(), warnaText))

            binding.layoutJadwal.addView(row.root)
        }
    }

    // Tombol "Tandai sudah minum" di kartu teal
    private fun tandaiBerikutnya() {
        val d = dosisBerikutnya ?: return
        if (d.menit > menitSekarang()) tanyaLebihAwal(d) else simpanDiminum(d, false)
    }

    // Dialog kalau diminum sebelum jam jadwal
    private fun tanyaLebihAwal(d: Dosis) {
        val jamSekarang = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Minum lebih awal?")
            .setMessage("Jadwal ${d.nama} jam ${d.jam}, sekarang masih jam $jamSekarang.\nYakin sudah diminum lebih awal?")
            .setPositiveButton("Ya, sudah") { _, _ -> simpanDiminum(d, true) }
            .setNegativeButton("Tidak", null)
            .show()
    }

    // POST ke tabel riwayat
    // Simpan sebagai Diminum. Online: langsung ke Supabase. Offline: masuk antrian Room.
    private fun simpanDiminum(d: Dosis, lebihAwal: Boolean) {
        binding.btnTandaiMinum.isEnabled = false
        val ctx = requireContext().applicationContext
        val hariIni = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val jamSekarang = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val catatan = if (lebihAwal) "${d.info} · diminum lebih awal ($jamSekarang)"
        else "${d.info} · diminum jam $jamSekarang"

        val riwayat = Riwayat(
            penggunaId = Sesi.penggunaId(ctx),
            obatId = d.obatId,
            namaObat = d.nama,
            tanggal = hariIni,
            jam = d.jam,
            status = "Diminum",
            catatan = catatan
        )

        viewLifecycleOwner.lifecycleScope.launch {
            val berhasil = MediRepository.simpanRiwayat(ctx, riwayat, d.riwayatId)
            if (_binding == null) return@launch
            if (berhasil) {
                Snackbar.make(binding.root, "${d.nama} ditandai sudah diminum", Snackbar.LENGTH_SHORT).show()
                muatData()
            } else {
                Toast.makeText(requireContext(), "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                binding.btnTandaiMinum.isEnabled = true
            }
        }
    }

    // Jam sekarang dalam menit
    private fun menitSekarang(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    // ---------- Helper ----------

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

    private fun sisaWaktu(menitDosis: Int, menitSekarang: Int): String {
        val selisih = menitDosis - menitSekarang
        return when {
            selisih <= 0 -> "sekarang"
            selisih < 60 -> "$selisih menit lagi"
            else -> "${selisih / 60} jam ${selisih % 60} menit lagi"
        }
    }

    // Cek apakah obat ini jadwalnya jatuh di hari ini
    private fun jadwalHariIni(frekuensiHari: Int, createdAt: String?, hariIni: String): Boolean {
        if (frekuensiHari <= 1) return true          // tiap hari
        val mulai = createdAt?.take(10) ?: return true  // "2026-12-06T..." -> "2026-12-06"
        val selisih = selisihHari(mulai, hariIni)
        return selisih >= 0 && selisih % frekuensiHari == 0
    }

    // Selisih hari antara tanggal mulai dan hari ini
    private fun selisihHari(mulaiYmd: String, hariIniYmd: String): Int {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val a = fmt.parse(mulaiYmd) ?: return 0
        val b = fmt.parse(hariIniYmd) ?: return 0
        val diff = b.time - a.time
        return (diff / (1000L * 60 * 60 * 24)).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}