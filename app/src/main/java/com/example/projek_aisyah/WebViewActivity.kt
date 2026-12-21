package com.example.projek_aisyah

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.projek_aisyah.databinding.ActivityWebViewBinding

class WebViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebViewBinding
    private val urlKemenkes = "https://kemkes.go.id"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityWebViewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.getInsetsController(window, binding.root).isAppearanceLightStatusBars = false

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, 0, bars.right, bars.bottom)
            binding.appBar.setPadding(0, bars.top, 0, 0)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Kemenkes RI"
            subtitle = "kemkes.go.id"
            setDisplayHomeAsUpEnabled(true)
        }
        binding.toolbar.navigationIcon?.setTint(Color.WHITE)

        binding.webView.settings.javaScriptEnabled = true

        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                binding.progressWeb.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView, url: String) {
                binding.progressWeb.visibility = View.GONE
            }

            // Halaman utama gagal dimuat (biasanya karena offline)
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) tampilkanOffline(true)
            }
        }

        // Isi progress bar sesuai persentase loading
        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                binding.progressWeb.setProgressCompat(newProgress, true)
            }
        }

        binding.btnCobaLagi.setOnClickListener {
            tampilkanOffline(false)
            binding.webView.reload()
        }

        // Toolbar sembunyi saat scroll ke bawah, muncul saat scroll ke atas
        binding.webView.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
            if (scrollY > oldScrollY) binding.appBar.setExpanded(false, true)
            else if (scrollY < oldScrollY) binding.appBar.setExpanded(true, true)
        }

        // Tombol Back HP: kembali ke halaman web sebelumnya dulu
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.webView.canGoBack() && binding.layoutOffline.visibility != View.VISIBLE) {
                    binding.webView.goBack()
                } else {
                    finish()
                }
            }
        })

        binding.webView.loadUrl(urlKemenkes)
    }

    private fun tampilkanOffline(offline: Boolean) {
        binding.layoutOffline.visibility = if (offline) View.VISIBLE else View.GONE
        binding.webView.visibility = if (offline) View.INVISIBLE else View.VISIBLE
        if (offline) binding.progressWeb.visibility = View.GONE
    }

    // Panah di toolbar: langsung tutup WebView
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}