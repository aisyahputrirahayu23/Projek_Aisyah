package com.example.projek_aisyah.Jadwal

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.projek_aisyah.InfoOffline
import com.example.projek_aisyah.TambahObatActivity
import com.example.projek_aisyah.data.MediRepository
import com.example.projek_aisyah.data.Sesi
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Obat
import com.example.projek_aisyah.databinding.FragmentTabObatBinding
import com.example.projek_aisyah.notifikasi.PenjadwalAlarm
import com.example.projek_aisyah.obat.ObatAdapter
import kotlinx.coroutines.launch

class TabletFragment : Fragment(), PencarianObat {

    private var _binding: FragmentTabObatBinding? = null
    private val binding get() = _binding!!

    private lateinit var obatAdapter: ObatAdapter
    private val semuaHasil = mutableListOf<Obat>()   // semua obat di tab ini (sebelum dicari)
    private val obatList = mutableListOf<Obat>()     // yang tampil (sesudah dicari)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabObatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        obatAdapter = ObatAdapter(
            obatList,
            onItemClick = { selected -> bukaFormEdit(selected) },
            onDelete = { selected -> deleteObat(selected) },
            onEdit = { selected -> bukaFormEdit(selected) }
        )

        binding.rvObat.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = obatAdapter
        }

        binding.fabTambahObat.setOnClickListener {
            startActivity(Intent(requireContext(), TambahObatActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) fetchObat()
    }

    // GET /obat lalu ambil obat untuk tab ini
    private fun fetchObat() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = MediRepository.ambilObat(requireContext())
                if (_binding == null) return@launch
                semuaHasil.clear()
                semuaHasil.addAll(result.filter { it.bentuk.equals("Tablet", ignoreCase = true) })                // <- baris yang beda di tiap tab
                terapkanPencarian(ambilKataKunci())
                InfoOffline.tampilkan(binding.root)
            } catch (e: Exception) {
                if (_binding != null)
                    Toast.makeText(requireContext(), "Gagal memuat data obat", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Dipanggil JadwalFragment setiap isi kolom pencarian berubah
    override fun cari(kataKunci: String) {
        if (_binding != null) terapkanPencarian(kataKunci)
    }

    // Kata kunci yang sedang diketik di halaman Obat
    private fun ambilKataKunci(): String = (parentFragment as? JadwalFragment)?.kataKunci ?: ""

    // Saring berdasarkan nama obat (huruf besar/kecil tidak berpengaruh)
    private fun terapkanPencarian(kataKunci: String) {
        obatList.clear()
        obatList.addAll(semuaHasil.filter { it.nama.contains(kataKunci, ignoreCase = true) })
        obatAdapter.notifyDataSetChanged()

        binding.tvKosong.visibility = if (obatList.isEmpty()) View.VISIBLE else View.GONE
        binding.tvKosong.text =
            if (semuaHasil.isEmpty()) "Belum ada obat.\nTekan + untuk menambahkan."
            else "Obat tidak ditemukan"
    }

    private fun deleteObat(obat: Obat) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = RetrofitClient.service.deleteObat(RetrofitClient.API_KEY, "eq.${obat.id}")
                if (res.isSuccessful) {
                    fetchObat()
                    PenjadwalAlarm.jadwalkanSemua(requireContext().applicationContext)
                } else {
                    Toast.makeText(requireContext(), "Gagal: ${res.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                if (_binding != null)
                    Toast.makeText(requireContext(), "Koneksi gagal", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bukaFormEdit(obat: Obat) {
        val intent = Intent(requireContext(), TambahObatActivity::class.java).apply {
            putExtra("id", obat.id ?: -1L)
            putExtra("nama", obat.nama)
            putExtra("bentuk", obat.bentuk)
            putExtra("kali_per_hari", obat.kaliPerHari)
            putExtra("frekuensi_hari", obat.frekuensiHari)
            putExtra("jumlah_per_minum", obat.jumlahPerMinum)
            putExtra("aturan", obat.aturan)
            putExtra("jam_mulai", obat.jamMulai)
        }
        startActivity(intent)
    }

    override fun onDestroyView() {
        binding.rvObat.adapter = null
        _binding = null
        super.onDestroyView()
    }
}