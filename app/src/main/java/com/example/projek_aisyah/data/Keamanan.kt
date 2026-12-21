
package com.example.projek_aisyah.data

import java.security.MessageDigest

object Keamanan {

    // Mengubah password jadi hash SHA-256 (64 karakter hex)
    // Contoh: "rahasia123" -> "a1b2c3..." dan tidak bisa dikembalikan
    fun hash(teks: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(teks.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}