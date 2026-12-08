package com.example.projek_aisyah.obat

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.projek_aisyah.R
import com.example.projek_aisyah.data.model.Obat
import com.example.projek_aisyah.databinding.ItemObatBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ObatAdapter(
    private val obatList: List<Obat>,
    private val onItemClick: (Obat) -> Unit,
    private val onDelete: (Obat) -> Unit,
    private val onEdit: (Obat) -> Unit
) : RecyclerView.Adapter<ObatAdapter.ObatViewHolder>() {

    inner class ObatViewHolder(val binding: ItemObatBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ObatViewHolder {
        val binding = ItemObatBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ObatViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ObatViewHolder, position: Int) {
        val item = obatList[position]
        val context = holder.itemView.context

        with(holder.binding) {
            tvEmoji.text = when (item.bentuk.lowercase()) {
                "kapsul" -> "🧴"
                "sirup" -> "🧪"
                else -> "💊"
            }
            tvNamaObat.text = item.nama
            tvDosisObat.text = "${item.infoDosis} · ${item.kaliPerHari}x sehari"

            // Pill: jam mulai minum (ganti badge stok lama)
            val jamMulai = (item.jamMulai ?: "").take(5)   // "07:00:00" -> "07:00"
            tvStok.text = if (jamMulai.isNotEmpty()) "Mulai $jamMulai" else "Belum diatur"
            tvStok.setTextColor(ContextCompat.getColor(context, R.color.mr_teal_dark))
            pillStok.setCardBackgroundColor(ContextCompat.getColor(context, R.color.mr_mint))

            root.setOnClickListener { onItemClick(item) }

            root.setOnLongClickListener {
                onEdit(item)
                true
            }

            btnHapus.setOnClickListener {
                MaterialAlertDialogBuilder(context)
                    .setTitle("Hapus Obat")
                    .setMessage("Yakin ingin menghapus ${item.nama}?")
                    .setPositiveButton("Ya") { _, _ -> onDelete(item) }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }
    }

    override fun getItemCount(): Int = obatList.size
}