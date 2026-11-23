package com.example.project_laundry_bagas

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.project_laundry_bagas.data.remote.Alamat
import com.example.project_laundry_bagas.databinding.ItemAlamatBinding

class AlamatAdapter(
    private val list: List<Alamat>,
    private val onEditClick: (Alamat) -> Unit,
    private val onDeleteClick: (Alamat) -> Unit,
    private val onItemClick: ((Alamat) -> Unit)? = null
) : RecyclerView.Adapter<AlamatAdapter.AlamatViewHolder>() {

    inner class AlamatViewHolder(val binding: ItemAlamatBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Alamat) {
            binding.tvLabel.text = item.label ?: "Alamat"
            binding.tvAlamatLengkap.text = item.alamatLengkap ?: "-"
            if (!item.catatanKurir.isNullOrBlank()) {
                binding.tvCatatanKurir.visibility = View.VISIBLE
                binding.tvCatatanKurir.text = "Catatan: ${item.catatanKurir}"
            } else {
                binding.tvCatatanKurir.visibility = View.GONE
            }

            if (item.isUtama == true) {
                binding.tvBadgeUtama.visibility = View.VISIBLE
            } else {
                binding.tvBadgeUtama.visibility = View.GONE
            }

            binding.btnUbah.setOnClickListener { onEditClick(item) }
            binding.btnHapus.setOnClickListener { onDeleteClick(item) }
            binding.root.setOnClickListener { onItemClick?.invoke(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlamatViewHolder {
        val binding = ItemAlamatBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AlamatViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AlamatViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size
}
