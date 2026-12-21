package com.example.projek_aisyah

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.data.Keamanan
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.model.Pengguna
import com.example.projek_aisyah.databinding.ActivityDaftarBinding
import kotlinx.coroutines.launch

class DaftarActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDaftarBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDaftarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.btnKembali.setOnClickListener { finish() }
        binding.tvKeLogin.setOnClickListener { finish() }
        binding.btnDaftar.setOnClickListener { prosesDaftar() }
    }

    private fun prosesDaftar() {
        val email = binding.etEmail.text.toString().trim().lowercase()
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val konfirmasi = binding.etKonfirmasi.text.toString()

        // Bersihkan pesan error sebelumnya
        binding.tilEmail.error = null
        binding.tilUsername.error = null
        binding.tilPassword.error = null
        binding.tilKonfirmasi.error = null

        var valid = true

        if (email.isEmpty()) {
            binding.tilEmail.error = "Email wajib diisi"
            valid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Format email tidak valid"
            valid = false
        }

        if (username.isEmpty()) {
            binding.tilUsername.error = "Username wajib diisi"
            valid = false
        } else if (username.contains(" ")) {
            binding.tilUsername.error = "Username tidak boleh pakai spasi"
            valid = false
        }

        if (password.length < 6) {
            binding.tilPassword.error = "Password minimal 6 karakter"
            valid = false
        }

        if (konfirmasi != password) {
            binding.tilKonfirmasi.error = "Konfirmasi password tidak sama"
            valid = false
        }

        if (!valid) return

        setLoading(true)
        lifecycleScope.launch {
            try {
                val akun = Pengguna(
                    email = email,
                    username = username,
                    password = Keamanan.hash(password) // yang dikirim hanya hash-nya
                )
                val response = RetrofitClient.service.daftar(RetrofitClient.API_KEY, akun)

                if (response.isSuccessful) {
                    // Balik ke Login sambil membawa username
                    setResult(Activity.RESULT_OK, Intent().putExtra("username", username))
                    finish()
                    return@launch
                }

                if (response.code() == 409) {
                    // 409 = melanggar kolom unique (email/username sudah ada)
                    val pesan = response.errorBody()?.string().orEmpty()
                    when {
                        pesan.contains("username") -> binding.tilUsername.error = "Username sudah dipakai"
                        pesan.contains("email") -> binding.tilEmail.error = "Email sudah terdaftar"
                        else -> Toast.makeText(this@DaftarActivity, "Akun sudah ada", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@DaftarActivity, "Gagal daftar (${response.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DaftarActivity, "Gagal terhubung ke server", Toast.LENGTH_SHORT).show()
            }
            setLoading(false)
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnDaftar.isEnabled = !loading
        binding.btnDaftar.text = if (loading) "Memproses..." else "Daftar"
    }
}