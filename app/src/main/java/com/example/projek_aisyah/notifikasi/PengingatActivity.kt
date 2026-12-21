package com.example.projek_aisyah.notifikasi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.data.Pengaturan
import com.example.projek_aisyah.databinding.ActivityPengingatBinding
import com.example.projek_aisyah.databinding.ItemPengingatObatBinding
import kotlinx.coroutines.launch

class PengingatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPengingatBinding
    private var slot: SlotPengingat? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityPengingatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Ikon status bar putih (latar teal gelap)
        WindowCompat.getInsetsController(window, binding.root).isAppearanceLightStatusBars = false

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, bars.top, v.paddingRight, bars.bottom)
            insets
        }

        binding.btnSudahMinum.setOnClickListener {
            jalankan("Tercatat sudah diminum") { AksiPengingat.sudahMinum(applicationContext, it) }
        }
        val menitTunda = Pengaturan.lamaTunda(this)
        binding.btnTunda.text = "Tunda $menitTunda menit"
        binding.btnTunda.setOnClickListener {
            jalankan("Diingatkan lagi $menitTunda menit lagi") { AksiPengingat.tunda(applicationContext, it) }
        }
        binding.btnLewati.setOnClickListener {
            jalankan("Dosis dilewati") { AksiPengingat.lewati(applicationContext, it) }
        }

        tampilkan(intent)
    }

    // Kalau layar sudah terbuka lalu notifikasi lain diketuk
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tampilkan(intent)
    }

    private fun tampilkan(intent: Intent) {
        val s = SlotPengingat.dari(intent) ?: run { finish(); return }
        slot = s

        binding.tvJamPengingat.text = s.jam
        binding.tvJudulPengingat.text =
            if (s.tundaKe == 0) "Waktunya minum obat" else "Pengingat ke-${s.tundaKe + 1}"
        binding.btnTunda.visibility = if (s.tundaKe < 3) View.VISIBLE else View.GONE
        isiDaftarObat(s)

        // Perbarui dari Supabase: buang yang sudah diminum + hitung dosis hari ini
        lifecycleScope.launch {
            val sisa = AksiPengingat.saringBelumDiminum(applicationContext, s)
            if (sisa == null) {
                Toast.makeText(this@PengingatActivity,
                    "Semua obat di jam ini sudah diminum", Toast.LENGTH_SHORT).show()
                NotifPengingat.tutup(applicationContext, s)
                finish()
                return@launch
            }
            slot = sisa
            isiDaftarObat(sisa)

            binding.tvDosisHariIni.text = try {
                val (diminum, total) = PenjadwalAlarm.ringkasanHariIni(applicationContext)
                "Dosis hari ini: $diminum dari $total"
            } catch (e: Exception) {
                "Dosis hari ini: -"
            }
        }
    }

    private fun isiDaftarObat(s: SlotPengingat) {
        binding.layoutObat.removeAllViews()
        s.nama.forEachIndexed { i, nama ->
            val item = ItemPengingatObatBinding.inflate(layoutInflater, binding.layoutObat, false)
            item.tvNamaObat.text = nama
            item.tvInfoObat.text = s.info.getOrElse(i) { "" }
            binding.layoutObat.addView(item.root)
        }
    }

    // Jalankan aksi tombol, lalu tutup layar kalau berhasil
    private fun jalankan(pesanSukses: String, aksi: suspend (SlotPengingat) -> Boolean) {
        val s = slot ?: return
        aturTombol(false)
        lifecycleScope.launch {
            if (aksi(s)) {
                NotifPengingat.tutup(applicationContext, s)
                Toast.makeText(this@PengingatActivity, pesanSukses, Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this@PengingatActivity,
                    "Gagal menyimpan, cek koneksi internet", Toast.LENGTH_SHORT).show()
                aturTombol(true)
            }
        }
    }

    private fun aturTombol(aktif: Boolean) {
        binding.btnSudahMinum.isEnabled = aktif
        binding.btnTunda.isEnabled = aktif
        binding.btnLewati.isEnabled = aktif
    }
}