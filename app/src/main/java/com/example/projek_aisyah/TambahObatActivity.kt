package com.example.projek_aisyah

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Obat
import com.example.projek_aisyah.databinding.ActivityTambahObatBinding
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.launch
import java.util.Locale

class TambahObatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTambahObatBinding

    private var frekuensi = 1
    private var jam = 13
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

        // Tombol kembali
        binding.btnBack.setOnClickListener {
            finish()
        }

        editId = intent.getLongExtra("id", -1L)
        if (isEdit) isiFormEdit()

        // Stepper frekuensi per hari (1 sampai 6)
        updateFrekuensi()
        binding.btnKurang.setOnClickListener {
            if (frekuensi > 1) {
                frekuensi--
                updateFrekuensi()
            }
        }
        binding.btnTambahFrekuensi.setOnClickListener {
            if (frekuensi < 6) {
                frekuensi++
                updateFrekuensi()
            }
        }

        // Pilih jam minum
        binding.cardJam.setOnClickListener {
            tampilkanTimePicker()
        }

        // Simpan
        binding.btnSimpan.setOnClickListener {
            simpanObat()
        }
    }

    private fun updateFrekuensi() {
        binding.tvFrekuensi.text = "$frekuensi kali sehari"
        binding.btnKurang.alpha = if (frekuensi == 1) 0.4f else 1f
        binding.btnTambahFrekuensi.alpha = if (frekuensi == 6) 0.4f else 1f
    }

    private fun tampilkanTimePicker() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(jam)
            .setMinute(menit)
            .setTitleText("Pilih jam minum")
            .build()

        picker.addOnPositiveButtonClickListener {
            jam = picker.hour
            menit = picker.minute
            binding.tvJam.text = String.format(Locale.getDefault(), "%02d:%02d", jam, menit)
        }
        picker.show(supportFragmentManager, "timePicker")
    }

    private fun simpanObat() {
        val nama = binding.etNama.text.toString().trim()
        val dosis = binding.etDosis.text.toString().trim()
        val stok = binding.etStok.text.toString().trim().toIntOrNull() ?: 0

        // Validasi input
        var valid = true
        binding.tilNama.error = if (nama.isEmpty()) {
            valid = false
            "Nama obat wajib diisi"
        } else null

        binding.tilDosis.error = if (dosis.isEmpty()) {
            valid = false
            "Dosis wajib diisi"
        } else null

        binding.tilStok.error = if (stok <= 0) {
            valid = false
            "Isi stok lebih dari 0"
        } else null

        if (!valid) {
            Snackbar.make(binding.root, "Lengkapi data obat dulu", Snackbar.LENGTH_SHORT).show()
            return
        }

        val bentuk = binding.root.findViewById<Chip>(binding.cgBentuk.checkedChipId).text.toString()
        val aturan = binding.root.findViewById<Chip>(binding.cgAturan.checkedChipId).text.toString()
        val jamText = String.format(Locale.getDefault(), "%02d:%02d", jam, menit)

        // ALERT DIALOG: konfirmasi simpan
        MaterialAlertDialogBuilder(this)
            .setTitle(if (isEdit) "Update obat?" else "Simpan obat?")
            .setMessage(
                "$nama $dosis ($bentuk)\n" +
                        "$aturan · $frekuensi kali sehari · $jamText\n" +
                        "Stok: $stok"
            )
            .setPositiveButton("Ya") { dialog, _ ->
                dialog.dismiss()
                binding.btnSimpan.isEnabled = false
                lifecycleScope.launch {
                    try {
                        val obat = Obat(
                            nama = nama,
                            dosis = dosis,
                            bentuk = bentuk,
                            aturan = aturan,
                            frekuensi = frekuensi,
                            jam = jamText,
                            stok = stok
                        )
                        val api = RetrofitClient.service
                        // PATCH kalau edit, POST kalau tambah
                        val res = if (isEdit) {
                            api.editObat(RetrofitClient.API_KEY, "eq.$editId", obat)
                        } else {
                            api.addObat(RetrofitClient.API_KEY, obat)
                        }
                        if (res.isSuccessful) {
                            Log.e("Info Dialog", "Obat disimpan: $nama $dosis")
                            val pesan = if (isEdit) "Obat berhasil diupdate" else "Obat berhasil disimpan"
                            Toast.makeText(this@TambahObatActivity, pesan, Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            Toast.makeText(this@TambahObatActivity, "Gagal: ${res.code()}", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@TambahObatActivity, "Koneksi gagal", Toast.LENGTH_SHORT).show()
                    }
                    binding.btnSimpan.isEnabled = true
                }
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    // Isi form dengan data obat yang akan diubah
    private fun isiFormEdit() {
        binding.etNama.setText(intent.getStringExtra("nama"))
        binding.etDosis.setText(intent.getStringExtra("dosis"))
        binding.etStok.setText(intent.getIntExtra("stok", 0).toString())
        frekuensi = intent.getIntExtra("frekuensi", 1)

        val jamStr = intent.getStringExtra("jam") ?: "13:00"
        val bagian = jamStr.split(":")
        jam = bagian.getOrNull(0)?.toIntOrNull() ?: 13
        menit = bagian.getOrNull(1)?.toIntOrNull() ?: 0
        binding.tvJam.text = jamStr

        pilihChip(binding.cgBentuk, intent.getStringExtra("bentuk"))
        pilihChip(binding.cgAturan, intent.getStringExtra("aturan"))

        binding.tvJudul.text = "Edit obat"
        binding.btnSimpan.text = "Update obat"

        binding.btnSimpan.text = "Update Obat"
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