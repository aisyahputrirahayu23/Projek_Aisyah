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
import com.example.projek_aisyah.R
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.databinding.FragmentRiwayatBinding
import com.example.projek_aisyah.databinding.HeaderRiwayatBinding
import com.example.projek_aisyah.databinding.ItemBarRiwayatBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

class RiwayatFragment : Fragment() {

    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!

    private val dosisPerHari = listOf(4, 4, 3, 4, 3, 4, 2)
    private val targetPerHari = 4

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
        val header = HeaderRiwayatBinding.inflate(
            LayoutInflater.from(requireContext()), binding.listViewRiwayat, false
        )
        isiHeader(header)
        binding.listViewRiwayat.addHeaderView(header.root, null, false)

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
        header.chipGroupFilter.setOnCheckedStateChangeListener { group, checkedIds ->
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

    // GET /riwayat
    private fun loadRiwayat() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val data = RetrofitClient.service.getRiwayat(RetrofitClient.API_KEY)
                if (_binding == null) return@launch
                semuaRiwayat.clear()
                semuaRiwayat.addAll(data.map {
                    RiwayatModel(it.namaObat, it.jam, it.catatan ?: "-", it.status)
                })
                tampilkan()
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

    private fun isiHeader(header: HeaderRiwayatBinding) {
        val localeId = Locale("id", "ID")

        // Persentase kepatuhan
        val totalDiminum = dosisPerHari.sum()
        val totalTarget = dosisPerHari.size * targetPerHari
        val persen = (totalDiminum * 100f / totalTarget).roundToInt()
        header.tvPersen.text = "$persen%"
        header.tvKeteranganPersen.text = "$totalDiminum dari $totalTarget dosis diminum"

        // Grafik batang 7 hari, hari terakhir (hari ini) berwarna koral
        val formatHari = SimpleDateFormat("EEE", localeId)
        val kalender = Calendar.getInstance()
        kalender.add(Calendar.DAY_OF_MONTH, -(dosisPerHari.size - 1))

        dosisPerHari.forEachIndexed { index, diminum ->
            val bar = ItemBarRiwayatBinding.inflate(
                LayoutInflater.from(requireContext()), header.layoutBar, false
            )
            val hariIni = index == dosisPerHari.lastIndex

            bar.tvHariBar.text = formatHari.format(kalender.time)

            val tinggiDp = (diminum * 80f / targetPerHari).roundToInt().coerceAtLeast(8)
            val params = bar.cardBar.layoutParams
            params.height = dp(tinggiDp)
            bar.cardBar.layoutParams = params

            bar.cardBar.setCardBackgroundColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (hariIni) R.color.mr_coral else R.color.mr_teal
                )
            )
            if (hariIni) {
                bar.tvHariBar.setTextColor(ContextCompat.getColor(requireContext(), R.color.mr_coral_text))
                bar.tvHariBar.setTypeface(null, Typeface.BOLD)
            }

            header.layoutBar.addView(bar.root)
            kalender.add(Calendar.DAY_OF_MONTH, 1)
        }
        header.tvJudulKemarin.text = "Riwayat terbaru"
    }

    private fun dp(nilai: Int): Int = (nilai * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}