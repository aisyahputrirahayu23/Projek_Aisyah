package com.example.projek_aisyah

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.projek_aisyah.data.Keamanan
import com.example.projek_aisyah.data.Sesi
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.databinding.ActivityLoginBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    // Menerima hasil dari halaman Daftar (username yang baru dibuat)
    private val daftarLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { hasil ->
            if (hasil.resultCode == Activity.RESULT_OK) {
                val username = hasil.data?.getStringExtra("username").orEmpty()
                binding.etUsername.setText(username)
                binding.etPassword.text = null
                binding.etPassword.requestFocus()
                Snackbar.make(binding.root, "Akun berhasil dibuat, silakan login", Snackbar.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // systemBars + ime: konten ikut naik saat keyboard muncul
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.btnLogin.setOnClickListener { prosesLogin() }

        // Tekan "Done" di keyboard langsung login
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                prosesLogin()
                true
            } else false
        }

        binding.tvKeDaftar.setOnClickListener {
            daftarLauncher.launch(Intent(this, DaftarActivity::class.java))
        }
    }

    private fun prosesLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()

        binding.tilUsername.error = null
        binding.tilPassword.error = null

        if (username.isEmpty()) {
            binding.tilUsername.error = "Username wajib diisi"
            return
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = "Password wajib diisi"
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                // Password di-hash dulu, lalu dicocokkan dengan hash di database
                val hasil = RetrofitClient.service.login(
                    RetrofitClient.API_KEY,
                    "eq.$username",
                    "eq.${Keamanan.hash(password)}"
                )

                if (hasil.isNotEmpty()) {
                    Sesi.simpan(this@LoginActivity, hasil[0])
                    startActivity(Intent(this@LoginActivity, BaseActivity::class.java))
                    finish()
                } else {
                    binding.tilPassword.error = "Username atau password salah"
                    setLoading(false)
                }
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, "Gagal terhubung ke server", Toast.LENGTH_SHORT).show()
                setLoading(false)
            }
        }
    }

    // Tombol dimatikan saat proses, supaya tidak diklik berkali-kali
    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.btnLogin.text = if (loading) "Memproses..." else "Login"
    }
}