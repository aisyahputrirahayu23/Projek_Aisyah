package com.example.projek_aisyah.Jadwal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.example.projek_aisyah.databinding.FragmentJadwalBinding
import com.google.android.material.tabs.TabLayoutMediator

class JadwalFragment : Fragment() {

    private var _binding: FragmentJadwalBinding? = null
    private val binding get() = _binding!!

    // Kata kunci pencarian, dibaca juga oleh tab yang baru dibuka
    var kataKunci = ""
        private set

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJadwalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Pasang adapter ke ViewPager2
        binding.viewPager.adapter = JadwalTabsAdapter(this)

        // 2. Hubungkan TabLayout dengan ViewPager2
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Semua"
                1 -> "Tablet"
                2 -> "Kapsul"
                3 -> "Sirup"
                else -> ""
            }
        }.attach()

        // Setiap ketikan berubah, kabari semua tab yang sedang terbuka
        binding.etCari.doAfterTextChanged { teks ->
            kataKunci = teks?.toString()?.trim() ?: ""
            childFragmentManager.fragments.forEach { (it as? PencarianObat)?.cari(kataKunci) }
        }

        // Tombol "cari" di keyboard: tutup keyboard
        binding.etCari.setOnEditorActionListener { v, _, _ ->
            requireContext().getSystemService(InputMethodManager::class.java)
                .hideSoftInputFromWindow(v.windowToken, 0)
            v.clearFocus()
            true
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}