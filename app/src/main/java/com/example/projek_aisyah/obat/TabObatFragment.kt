package com.example.projek_aisyah.obat

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.projek_aisyah.R
import com.example.projek_aisyah.TambahObatActivity
import com.example.projek_aisyah.data.AppDatabase
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.entity.ObatEntity
import com.example.projek_aisyah.data.model.Obat
import com.example.projek_aisyah.data.model.Riwayat
import com.example.projek_aisyah.databinding.FragmentTabObatBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale
import java.text.SimpleDateFormat

class TabObatFragment : Fragment() {

    private var _binding: FragmentTabObatBinding? = null
    private val binding get() = _binding!!

    private lateinit var obatAdapter: ObatAdapter
    private val obatList = mutableListOf<Obat>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentTabObatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        obatAdapter = ObatAdapter(
            obatList,
            onItemClick = { selected -> catatMinum(selected) },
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
        // Muat ulang agar obat baru langsung tampil setelah kembali dari form
        if (_binding != null) fetchObat()
    }

    // GET /obat
    private fun fetchObat() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = RetrofitClient.service.getObat(RetrofitClient.API_KEY)
                if (_binding == null) return@launch
                obatList.clear()
                obatList.addAll(result)
                obatAdapter.notifyDataSetChanged()
                binding.tvKosong.visibility = if (obatList.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                if (_binding != null)
                    Toast.makeText(requireContext(), "Gagal memuat data obat", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // DELETE /obat?id=eq.N
    private fun deleteObat(obat: Obat) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = RetrofitClient.service.deleteObat(RetrofitClient.API_KEY, "eq.${obat.id}")
                if (res.isSuccessful) fetchObat()
                else Toast.makeText(requireContext(), "Gagal: ${res.code()}", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                if (_binding != null)
                    Toast.makeText(requireContext(), "Koneksi gagal", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Buka form dengan membawa data lama
    private fun bukaFormEdit(obat: Obat) {
        val intent = Intent(requireContext(), TambahObatActivity::class.java).apply {
            putExtra("id", obat.id ?: -1L)
            putExtra("nama", obat.nama)
            putExtra("dosis", obat.dosis)
            putExtra("bentuk", obat.bentuk)
            putExtra("aturan", obat.aturan)
            putExtra("frekuensi", obat.frekuensi)
            putExtra("jam", obat.jam)
            putExtra("stok", obat.stok)
        }
        startActivity(intent)
    }

    // Ketuk kartu obat -> catat ke tabel riwayat
    private fun catatMinum(obat: Obat) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(obat.nama)
            .setMessage("${obat.dosis} · ${obat.aturan} · ${obat.frekuensi}x sehari · ${obat.jam}\n\nCatat ke riwayat?")
            .setPositiveButton("Sudah diminum") { _, _ -> simpanRiwayat(obat, "Diminum") }
            .setNeutralButton("Tunda") { _, _ -> simpanRiwayat(obat, "Tertunda") }
            .setNegativeButton("Batal", null)
            .show()
    }

    // POST /riwayat
    private fun simpanRiwayat(obat: Obat, status: String) {
        val tanggal = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val jamSekarang = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val riwayat = Riwayat(
            obatId = obat.id,
            namaObat = "${obat.nama} ${obat.dosis}",
            tanggal = tanggal,
            jam = jamSekarang,
            status = status,
            catatan = obat.aturan
        )
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = RetrofitClient.service.addRiwayat(RetrofitClient.API_KEY, riwayat)
                val pesan = if (res.isSuccessful) "Riwayat tersimpan: $status" else "Gagal: ${res.code()}"
                if (_binding != null) Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                if (_binding != null)
                    Toast.makeText(requireContext(), "Koneksi gagal", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        binding.rvObat.adapter = null
        _binding = null
        super.onDestroyView()
    }
}