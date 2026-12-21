package com.example.projek_aisyah.Profil

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.NotificationManagerCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.DetailActivity
import com.example.projek_aisyah.LoginActivity
import com.example.projek_aisyah.data.MediRepository
import com.example.projek_aisyah.data.Pengaturan
import com.example.projek_aisyah.data.Sesi
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Pengguna
import com.example.projek_aisyah.databinding.FragmentProfilBinding
import com.example.projek_aisyah.notifikasi.PenjadwalAlarm
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ProfilFragment : Fragment() {

    private var _binding: FragmentProfilBinding? = null
    private val binding get() = _binding!!

    private val pilihanTunda = listOf(5, 10, 15, 30)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        val pengaturan = requireContext().getSharedPreferences("pengaturan_pref", Context.MODE_PRIVATE)

        // ---- Profil ----
        var nama = Sesi.username(requireContext())
        tampilkanNama(nama)
        binding.tvEmail.text = Sesi.email(requireContext())
        muatStatistik()

        binding.btnUbah.setOnClickListener {
            val input = EditText(requireContext()).apply {
                inputType = InputType.TYPE_CLASS_TEXT
                hint = "Username baru"
                setText(nama)
                setSelection(text.length)
                setPadding(dp(24), dp(16), dp(24), dp(8))
            }
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Ubah username")
                .setMessage("Username baru dipakai untuk login berikutnya.")
                .setView(input)
                .setPositiveButton("Simpan") { dialog, _ ->
                    dialog.dismiss()
                    val baru = input.text.toString().trim()
                    when {
                        baru.isEmpty() ->
                            Snackbar.make(binding.root, "Username tidak boleh kosong", Snackbar.LENGTH_SHORT).show()
                        baru.contains(" ") ->
                            Snackbar.make(binding.root, "Username tidak boleh pakai spasi", Snackbar.LENGTH_SHORT).show()
                        baru == nama -> Unit // tidak ada perubahan
                        else -> simpanUsername(baru) { berhasil ->
                            nama = berhasil
                            tampilkanNama(nama)
                        }
                    }
                }
                .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
                .show()
        }

        // ---- Pengaturan pengingat ----
        // Notifikasi: simpan, lalu pasang atau batalkan alarm saat itu juga
        binding.switchNotifikasi.isChecked = Pengaturan.notifikasiAktif(requireContext())
        binding.switchNotifikasi.setOnCheckedChangeListener { _, aktif ->
            pengaturan.edit().putBoolean("notifikasi", aktif).apply()
            val app = requireContext().applicationContext
            if (aktif) {
                viewLifecycleOwner.lifecycleScope.launch { PenjadwalAlarm.jadwalkanSemua(app) }
                Snackbar.make(binding.root, "Pengingat diaktifkan", Snackbar.LENGTH_SHORT).show()
            } else {
                PenjadwalAlarm.batalkan(app)
                NotificationManagerCompat.from(app).cancelAll()
                Snackbar.make(binding.root, "Pengingat dimatikan", Snackbar.LENGTH_SHORT).show()
            }
        }

        // Suara & getar: dipakai saat notifikasi berikutnya muncul
        binding.switchSuara.isChecked = Pengaturan.suaraAktif(requireContext())
        binding.switchSuara.setOnCheckedChangeListener { _, aktif ->
            pengaturan.edit().putBoolean("suara", aktif).apply()
            val pesan = if (aktif) "Pengingat dengan suara dan getar" else "Pengingat tanpa suara"
            Snackbar.make(binding.root, pesan, Snackbar.LENGTH_SHORT).show()
        }

        var lamaTunda = pengaturan.getInt("lama_tunda", 10)
        binding.tvLamaTunda.text = "$lamaTunda menit"
        binding.rowLamaTunda.setOnClickListener {
            val pilihan = pilihanTunda.map { "$it menit" }.toTypedArray()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Lama tunda")
                .setSingleChoiceItems(pilihan, pilihanTunda.indexOf(lamaTunda)) { dialog, which ->
                    lamaTunda = pilihanTunda[which]
                    pengaturan.edit().putInt("lama_tunda", lamaTunda).apply()
                    binding.tvLamaTunda.text = "$lamaTunda menit"
                    dialog.dismiss()
                }
                .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
                .show()
        }

        // ---- Lainnya ----
        // Mode gelap: simpan pilihan, lalu tema langsung diganti
        binding.switchModeGelap.isChecked = Pengaturan.modeGelap(requireContext())
        binding.switchModeGelap.setOnCheckedChangeListener { _, aktif ->
            Pengaturan.simpanModeGelap(requireContext(), aktif)
            Pengaturan.terapkanTema(requireContext())
        }

        binding.rowInfoKesehatan.setOnClickListener {
            startActivity(Intent(requireContext(), DetailActivity::class.java))
        }

        binding.rowTentang.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("MediRemind")
                .setMessage(
                    "Versi 1.0\n" +
                            "Aplikasi pengingat jadwal minum obat dan pencatat kepatuhan harian.\n\n" +
                            "Proyek mata kuliah Mobile Programming."
                )
                .setPositiveButton("Tutup") { dialog, _ -> dialog.dismiss() }
                .show()
        }

        // LOGOUT
        binding.rowLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Logout")
                .setMessage("Apakah Anda yakin ingin keluar?")
                .setPositiveButton("Ya") { dialog, _ ->
                    dialog.dismiss()
                    val app = requireContext().applicationContext

                    viewLifecycleOwner.lifecycleScope.launch {
                        // 1. Coba kirim antrian dulu (kalau online, langsung beres)
                        MediRepository.kirimAntrian(app)
                        // 2. Hapus salinan Room. Antrian yang belum terkirim tetap disimpan
                        MediRepository.hapusCache(app)

                        // 3. Hapus sesi, batalkan alarm, tutup notifikasi
                        Sesi.hapus(app)
                        PenjadwalAlarm.batalkan(app)
                        NotificationManagerCompat.from(app).cancelAll()

                        // 4. Kembali ke Login
                        val intent = Intent(app, LoginActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        startActivity(intent)
                        requireActivity().finish()
                    }
                }
                .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
                .show()
        }
    }

    // "3 obat aktif · 4 dosis hari ini", dihitung dari data Supabase milik pengguna
    private fun muatStatistik() {
        val ctx = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val teks = try {
                val jumlahObat = MediRepository.ambilObat(ctx).size
                val (_, totalDosis) = PenjadwalAlarm.ringkasanHariIni(ctx)

                if (jumlahObat == 0) "Belum ada obat"
                else "$jumlahObat obat aktif · $totalDosis dosis hari ini"
            } catch (e: Exception) {
                "Statistik tidak dapat dimuat"
            }
            if (_binding != null) binding.tvStatistik.text = teks
        }
    }

    // Tampilkan nama dan huruf pertamanya di avatar
    private fun tampilkanNama(nama: String) {
        binding.tvNama.text = nama
        binding.tvInisial.text = nama.take(1).uppercase()
    }

    // Kirim username baru ke Supabase (PATCH), lalu perbarui sesi
    private fun simpanUsername(baru: String, onBerhasil: (String) -> Unit) {
        val ctx = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = RetrofitClient.service.editPengguna(
                    RetrofitClient.API_KEY,
                    "eq.${Sesi.penggunaId(ctx)}",
                    Pengguna(username = baru)
                )
                if (_binding == null) return@launch

                when {
                    res.isSuccessful -> {
                        Sesi.ubahUsername(ctx, baru)
                        onBerhasil(baru)
                        Snackbar.make(binding.root, "Username diganti jadi $baru", Snackbar.LENGTH_SHORT).show()
                    }
                    res.code() == 409 ->
                        Snackbar.make(binding.root, "Username sudah dipakai", Snackbar.LENGTH_SHORT).show()
                    else ->
                        Snackbar.make(binding.root, "Gagal mengubah username (${res.code()})", Snackbar.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                if (_binding != null) {
                    Snackbar.make(binding.root, "Gagal terhubung ke server", Snackbar.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Muat status switch dari SharedPreferences, simpan setiap kali berubah
    private fun ikatSwitch(sw: SwitchCompat, kunci: String, pref: SharedPreferences) {
        sw.isChecked = pref.getBoolean(kunci, true)
        sw.setOnCheckedChangeListener { _, isChecked ->
            pref.edit().putBoolean(kunci, isChecked).apply()
        }
    }

    private fun dp(nilai: Int): Int = (nilai * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}