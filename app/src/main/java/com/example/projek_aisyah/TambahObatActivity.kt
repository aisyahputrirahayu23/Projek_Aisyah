package com.example.projek_aisyah

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.data.Sesi
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Obat
import com.example.projek_aisyah.databinding.ActivityTambahObatBinding
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.launch
import java.util.Locale

class TambahObatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTambahObatBinding

    private var kaliPerHari = 1
    private var jam = 7
    private var menit = 0

    private var editId = -1L
    private val isEdit get() = editId != -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityTambahObatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnBack.setOnClickListener { finish() }

        // Satuan ikut jenis obat
        binding.cgBentuk.setOnCheckedStateChangeListener { _, _ -> updateSatuan() }
        updateSatuan()

        // Stepper berapa kali sehari (1 - 3)
        updateKaliPerHari()
        binding.btnKurang.setOnClickListener {
            if (kaliPerHari > 1) { kaliPerHari--; updateKaliPerHari() }
        }
        binding.btnTambahFrekuensi.setOnClickListener {
            if (kaliPerHari < 3) { kaliPerHari++; updateKaliPerHari() }
        }

        // Jam mulai
        binding.tvJam.text = String.format(Locale.getDefault(), "%02d:%02d", jam, menit)
        binding.cardJam.setOnClickListener { tampilkanTimePicker() }
        updatePreviewJadwal()

        editId = intent.getLongExtra("id", -1L)
        if (isEdit) isiFormEdit()

        binding.btnSimpan.setOnClickListener { simpanObat() }
    }

    private fun bentukTerpilih(): String {
        val chip = binding.root.findViewById<Chip>(binding.cgBentuk.checkedChipId)
        return chip?.text?.toString() ?: "Tablet"
    }

    private fun satuanDariBentuk(bentuk: String): String = when (bentuk.lowercase()) {
        "sirup" -> "ml"
        "kapsul" -> "kapsul"
        else -> "tablet"
    }

    private fun updateSatuan() {
        binding.tvSatuan.text = satuanDariBentuk(bentukTerpilih())
    }

    private fun updateKaliPerHari() {
        binding.tvFrekuensi.text = "$kaliPerHari kali sehari"
        binding.btnKurang.alpha = if (kaliPerHari == 1) 0.4f else 1f
        binding.btnTambahFrekuensi.alpha = if (kaliPerHari == 3) 0.4f else 1f
        updatePreviewJadwal()
    }

    // Hitung jam-jam otomatis dari jam mulai + berapa kali sehari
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

    private fun updatePreviewJadwal() {
        val jadwal = hitungJadwal(jam, menit, kaliPerHari).joinToString(", ")
        binding.tvPreviewJadwal.text = "Jadwal: $jadwal"
    }

    private fun tampilkanTimePicker() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(jam)
            .setMinute(menit)
            .setTitleText("Pilih jam mulai")
            .build()
        picker.addOnPositiveButtonClickListener {
            jam = picker.hour
            menit = picker.minute
            binding.tvJam.text = String.format(Locale.getDefault(), "%02d:%02d", jam, menit)
            updatePreviewJadwal()
        }
        picker.show(supportFragmentManager, "timePicker")
    }

    private fun frekuensiHariTerpilih(): Int {
        val chip = binding.root.findViewById<Chip>(binding.cgFrekuensiHari.checkedChipId)
        return when (chip?.text?.toString()) {
            "Tiap 2 hari" -> 2
            "Tiap 3 hari" -> 3
            "Seminggu sekali" -> 7
            else -> 1
        }
    }

    private fun simpanObat() {
        val nama = binding.etNama.text.toString().trim()
        val jumlah = binding.etJumlah.text.toString().trim().toIntOrNull() ?: 0

        var valid = true
        binding.tilNama.error = if (nama.isEmpty()) { valid = false; "Nama obat wajib diisi" } else null
        binding.tilJumlah.error = if (jumlah <= 0) { valid = false; "Isi jumlah lebih dari 0" } else null

        if (!valid) {
            Snackbar.make(binding.root, "Lengkapi data obat dulu", Snackbar.LENGTH_SHORT).show()
            return
        }

        val bentuk = bentukTerpilih().lowercase()
        val satuan = satuanDariBentuk(bentuk)
        val frekuensiHari = frekuensiHariTerpilih()
        val jamMulaiText = String.format(Locale.getDefault(), "%02d:%02d", jam, menit)
        val jadwalText = hitungJadwal(jam, menit, kaliPerHari).joinToString(", ")
        val aturan = binding.root.findViewById<Chip>(binding.cgAturan.checkedChipId)
            ?.text?.toString() ?: "Setelah makan"

        MaterialAlertDialogBuilder(this)
            .setTitle(if (isEdit) "Update obat?" else "Simpan obat?")
            .setMessage(
                "$nama ($bentuk)\n" +
                        "$jumlah $satuan ${aturan.lowercase()} · $kaliPerHari kali sehari\n" +
                        "Jadwal: $jadwalText"
            )
            .setPositiveButton("Ya") { dialog, _ ->
                dialog.dismiss()
                binding.btnSimpan.isEnabled = false
                lifecycleScope.launch {
                    try {
                        val obat = Obat(
                            penggunaId = Sesi.penggunaId(this@TambahObatActivity),
                            nama = nama,
                            bentuk = bentuk,
                            kaliPerHari = kaliPerHari,
                            frekuensiHari = frekuensiHari,
                            jumlahPerMinum = jumlah,
                            satuan = satuan,
                            aturan = aturan,
                            jamMulai = jamMulaiText
                        )
                        val api = RetrofitClient.service
                        val res = if (isEdit) {
                            api.editObat(RetrofitClient.API_KEY, "eq.$editId", obat)
                        } else {
                            api.addObat(RetrofitClient.API_KEY, obat)
                        }
                        if (res.isSuccessful) {
                            val pesan = if (isEdit) "Obat berhasil diupdate" else "Obat berhasil disimpan"
                            Toast.makeText(this@TambahObatActivity, pesan, Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
//                            Toast.makeText(this@TambahObatActivity, "Gagal: ${res.code()}", Toast.LENGTH_SHORT).show()
                            val detail = res.errorBody()?.string().orEmpty()
                            android.util.Log.e("TambahObat", "Gagal ${res.code()}: $detail")
                            Toast.makeText(
                                this@TambahObatActivity,
                                "Gagal ${res.code()} (id pengguna: ${Sesi.penggunaId(this@TambahObatActivity)})\n$detail",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@TambahObatActivity, "Koneksi gagal", Toast.LENGTH_SHORT).show()
                    }
                    binding.btnSimpan.isEnabled = true
                }
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun isiFormEdit() {
        binding.etNama.setText(intent.getStringExtra("nama"))
        binding.etJumlah.setText(intent.getIntExtra("jumlah_per_minum", 1).toString())
        kaliPerHari = intent.getIntExtra("kali_per_hari", 1)
        updateKaliPerHari()

        val jamStr = intent.getStringExtra("jam_mulai") ?: "07:00"
        val bagian = jamStr.split(":")
        jam = bagian.getOrNull(0)?.toIntOrNull() ?: 7
        menit = bagian.getOrNull(1)?.toIntOrNull() ?: 0
        binding.tvJam.text = String.format(Locale.getDefault(), "%02d:%02d", jam, menit)
        updatePreviewJadwal()

        pilihChip(binding.cgBentuk, intent.getStringExtra("bentuk"))
        updateSatuan()

        pilihChip(binding.cgAturan, intent.getStringExtra("aturan"))

        val fh = intent.getIntExtra("frekuensi_hari", 1)
        val chipFrek = when (fh) {
            2 -> "Tiap 2 hari"
            3 -> "Tiap 3 hari"
            7 -> "Seminggu sekali"
            else -> "Tiap hari"
        }
        pilihChip(binding.cgFrekuensiHari, chipFrek)

        binding.tvJudul.text = "Edit obat"
        binding.btnSimpan.text = "Update obat"
    }

    private fun pilihChip(group: ChipGroup, teks: String?) {
        for (i in 0 until group.childCount) {
            val chip = group.getChildAt(i) as? Chip ?: continue
            if (chip.text.toString().equals(teks, ignoreCase = true)) {
                group.check(chip.id)
                return
            }
        }
    }
}