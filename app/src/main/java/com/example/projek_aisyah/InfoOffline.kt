
package com.example.projek_aisyah

import android.view.View
import com.example.projek_aisyah.data.MediRepository
import com.google.android.material.snackbar.Snackbar

object InfoOffline {

    // Tampilkan info kalau data yang barusan dimuat berasal dari Room (offline)
    fun tampilkan(view: View) {
        if (MediRepository.offline) {
            Snackbar.make(view, "Offline, menampilkan data terakhir", Snackbar.LENGTH_LONG).show()
        }
    }
}