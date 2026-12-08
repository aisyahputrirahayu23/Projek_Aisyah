package com.example.projek_aisyah.Jadwal

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter

class JadwalTabsAdapter(fragment: Fragment) :
    FragmentStateAdapter(fragment) {

    // Jumlah total tab
    override fun getItemCount(): Int = 4

    // Fragment yang ditampilkan berdasarkan posisi tab
    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> SemuaFragment()
            1 -> TabletFragment()
            2 -> KapsulFragment()
            3 -> SirupFragment()
            else -> throw IllegalStateException("Posisi tidak valid")
        }
    }
}