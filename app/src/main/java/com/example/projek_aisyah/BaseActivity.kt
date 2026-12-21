package com.example.projek_aisyah

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.projek_aisyah.Beranda.BerandaFragment
import com.example.projek_aisyah.Jadwal.JadwalFragment
import com.example.projek_aisyah.Jadwal.JadwalHarianFragment
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.projek_aisyah.notifikasi.NotifHelper
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.notifikasi.PenjadwalAlarm
import kotlinx.coroutines.launch
import androidx.core.view.WindowCompat
import com.example.projek_aisyah.Profil.ProfilFragment
import com.example.projek_aisyah.Riwayat.RiwayatFragment
import com.example.projek_aisyah.data.MediRepository
import com.example.projek_aisyah.databinding.ActivityBaseBinding

class BaseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBaseBinding

    // Popup minta izin notifikasi (Android 13 ke atas)
    private val mintaIzinNotif = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diizinkan ->
        if (!diizinkan) {
            Toast.makeText(
                this,
                "Izin notifikasi ditolak, pengingat obat tidak akan muncul",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityBaseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        if (savedInstanceState == null) {
            // Pertama kali dibuka: tampilkan Beranda
            replaceFragment(BerandaFragment())
        } else {
            // Dibuat ulang (misalnya ganti tema): fragment yang lama dipulihkan otomatis
            val aktif = supportFragmentManager.findFragmentById(binding.fragmentContainer.id)
            aturStatusBar(aktif is BerandaFragment)
        }

        // Siapkan notifikasi
        NotifHelper.buatChannel(this)
        cekIzinNotifikasi()

        binding.bottomNavView.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.beranda -> { replaceFragment(BerandaFragment()); true }
                R.id.obat -> { replaceFragment(JadwalFragment()); true }        // daftar obat (4 tab)
                R.id.jadwal -> { replaceFragment(JadwalHarianFragment()); true } // jadwal per tanggal
                R.id.riwayat -> { replaceFragment(RiwayatFragment()); true }
                R.id.profil -> { replaceFragment(ProfilFragment()); true }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Pasang ulang alarm (obat bisa saja baru ditambah/diedit)
        lifecycleScope.launch {
            // Kirim catatan offline yang tertunda (kalau sudah online)
            MediRepository.kirimAntrian(applicationContext)
            // Pasang ulang alarm (obat bisa saja baru ditambah/diedit)
            PenjadwalAlarm.jadwalkanSemua(applicationContext)
        }
    }

    // Warna area status bar (jam, sinyal, baterai) mengikuti halaman yang dibuka
    private fun aturStatusBar(beranda: Boolean) {
        binding.main.setBackgroundColor(
            ContextCompat.getColor(this, if (beranda) R.color.mr_teal else R.color.mr_bg)
        )
        val modeGelap = (resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES

        // Ikon status bar gelap hanya kalau latarnya terang
        WindowCompat.getInsetsController(window, binding.main)
            .isAppearanceLightStatusBars = !beranda && !modeGelap
    }

    private fun replaceFragment(fragment: Fragment) {
        aturStatusBar(fragment is BerandaFragment)
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentContainer.id, fragment)
            .commit()
    }

    private fun cekIzinNotifikasi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            mintaIzinNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}