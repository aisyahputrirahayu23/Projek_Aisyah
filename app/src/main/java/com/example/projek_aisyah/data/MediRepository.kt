package com.example.projek_aisyah.data

import android.content.Context
import androidx.room.withTransaction
import com.example.projek_aisyah.data.api.RetrofitClient
import com.example.projek_aisyah.data.entity.keEntity
import com.example.projek_aisyah.data.entity.keObat
import com.example.projek_aisyah.data.entity.keRiwayat
import com.example.projek_aisyah.data.model.Obat
import com.example.projek_aisyah.data.model.Riwayat
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException

// Satu pintu untuk data obat dan riwayat:
// Supabase sebagai data utama, Room sebagai salinan + antrian saat offline
object MediRepository {

    // true kalau data terakhir diambil dari Room (sedang offline)
    var offline = false
        private set

    // Supaya antrian tidak dikirim dua kali kalau dipanggil bersamaan
    private val kunciKirim = Mutex()

    private fun db(context: Context) = AppDatabase.getInstance(context)

    // Kunci satu dosis: tanggal + obat + jam (jam dipotong "07:00", karena Supabase kirim "07:00:00")
    private fun kunci(tanggal: String, obatId: Long?, jam: String) = "$tanggal|$obatId|${jam.take(5)}"

    // ================= OBAT =================

    suspend fun ambilObat(context: Context): List<Obat> {
        val penggunaId = Sesi.penggunaId(context)
        val dao = db(context).obatDao()
        return try {
            val data = RetrofitClient.service.getObat(RetrofitClient.API_KEY, Sesi.filter(context))
            // Online: salinan di Room diganti dengan data terbaru
            db(context).withTransaction {
                dao.hapusPengguna(penggunaId)
                dao.insertAll(data.map { it.keEntity() })
            }
            offline = false
            data
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline: pakai salinan terakhir
            offline = true
            dao.getByPengguna(penggunaId).map { it.keObat() }
        }
    }

    // ================= RIWAYAT =================

    suspend fun ambilRiwayat(context: Context): List<Riwayat> {
        val penggunaId = Sesi.penggunaId(context)
        val dao = db(context).riwayatDao()

        // Kirim dulu catatan offline yang masih tertunda
        kirimAntrian(context)

        try {
            val data = RetrofitClient.service.getRiwayat(RetrofitClient.API_KEY, Sesi.filter(context))
            db(context).withTransaction {
                dao.hapusTerkirim(penggunaId)           // antrian tidak ikut terhapus
                dao.insertAll(data.map { it.keEntity(terkirim = true) })
            }
            offline = false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            offline = true
        }

        // Yang ditampilkan selalu isi Room: salinan Supabase + antrian.
        // Kalau satu dosis ada di keduanya, yang dari antrian dipakai (lebih baru).
        val semua = dao.getByPengguna(penggunaId)
        val kunciAntrian = semua.filter { !it.terkirim }
            .map { kunci(it.tanggal, it.obatId, it.jam) }.toSet()
        return semua
            .filter { !it.terkirim || kunci(it.tanggal, it.obatId, it.jam) !in kunciAntrian }
            .map { it.keRiwayat() }
    }

    /**
     * Simpan satu catatan minum.
     * idLama = id baris Supabase yang mau ditimpa (PATCH), null = baris baru (POST).
     * Return true kalau tersimpan, baik langsung ke Supabase maupun masuk antrian.
     */
    suspend fun simpanRiwayat(context: Context, riwayat: Riwayat, idLama: Long?): Boolean {
        val penggunaId = Sesi.penggunaId(context)
        val dao = db(context).riwayatDao()

        // Dosis ini sudah ada di antrian (misal: tadi offline ditunda, sekarang diminum)?
        // Cukup perbarui antriannya, supaya tidak jadi 2 baris di Supabase.
        val diAntrian = dao.getBelumTerkirim(penggunaId).firstOrNull {
            kunci(it.tanggal, it.obatId, it.jam) == kunci(riwayat.tanggal, riwayat.obatId, riwayat.jam)
        }
        if (diAntrian != null) {
            dao.update(diAntrian.copy(status = riwayat.status, catatan = riwayat.catatan))
            kirimAntrian(context)
            return true
        }

        return try {
            val api = RetrofitClient.service
            val res = if (idLama != null) {
                api.editRiwayat(RetrofitClient.API_KEY, "eq.$idLama", riwayat)
            } else {
                api.addRiwayat(RetrofitClient.API_KEY, riwayat)
            }
            res.isSuccessful
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline: simpan ke antrian, dikirim nanti
            dao.insert(riwayat.copy(id = idLama).keEntity(terkirim = false))
            true
        }
    }

    // Kirim semua catatan offline milik pengguna yang sedang login
    suspend fun kirimAntrian(context: Context) {
        val penggunaId = Sesi.penggunaId(context)
        if (penggunaId == -1L) return
        val dao = db(context).riwayatDao()
        val api = RetrofitClient.service

        kunciKirim.withLock {
            for (r in dao.getBelumTerkirim(penggunaId)) {
                try {
                    val body = r.keRiwayat().copy(id = null)   // id tidak ikut dikirim
                    val res = if (r.id != null) {
                        api.editRiwayat(RetrofitClient.API_KEY, "eq.${r.id}", body)
                    } else {
                        api.addRiwayat(RetrofitClient.API_KEY, body)
                    }
                    // Berhasil, atau ditolak server (4xx, data salah): keluar dari antrian
                    // supaya tidak macet. Error server (5xx): coba lagi nanti.
                    if (res.isSuccessful || res.code() in 400..499) {
                        dao.update(r.copy(terkirim = true))
                    } else {
                        return
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    return   // masih offline, coba lagi nanti
                }
            }
        }
    }

    // Logout (pilihan c): salinan dihapus, antrian semua akun tetap disimpan
    suspend fun hapusCache(context: Context) {
        db(context).obatDao().hapusSemua()
        db(context).riwayatDao().hapusSemuaTerkirim()
    }

    // Jumlah catatan yang belum terkirim (buat info di Profil kalau nanti dibutuhkan)
    suspend fun jumlahAntrian(context: Context): Int =
        db(context).riwayatDao().getBelumTerkirim(Sesi.penggunaId(context)).size
}