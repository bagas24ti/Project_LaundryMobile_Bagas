package com.example.project_laundry_bagas.riwayat

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.example.project_laundry_bagas.R
import com.example.project_laundry_bagas.databinding.ItemRiwayatBinding
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class RiwayatAdapter(
    context: Context,
    private val list: List<RiwayatModel>,
    private val onConfirmClickListener: ((RiwayatModel) -> Unit)? = null
) : BaseAdapter() {

    private val inflater = LayoutInflater.from(context)

    private class ViewHolder(val binding: ItemRiwayatBinding)

    override fun getCount(): Int = list.size

    override fun getItem(position: Int): RiwayatModel = list[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val holder = if (convertView == null) {
            ViewHolder(ItemRiwayatBinding.inflate(inflater, parent, false))
                .also { it.binding.root.tag = it }
        } else {
            convertView.tag as ViewHolder
        }

        val item = getItem(position)
        with(holder.binding) {
            tvNomorPesanan.text = item.id
            val statusDisplay = if (item.status.equals("Selesai", ignoreCase = true)) {
                "Selesai - menunggu konfirmasi"
            } else {
                item.status
            }
            tvStatusPesanan.text = statusDisplay
            tvStatusPesanan.setBackgroundResource(
                when (item.status.lowercase()) {
                    "diterima" -> R.drawable.bg_status_diterima
                    "selesai" -> R.drawable.bg_status_selesai
                    "diproses", "sedang diproses" -> R.drawable.bg_status_diproses
                    else -> R.drawable.bg_status_menunggu
                }
            )
            tvLayananJumlah.text = "${item.layanan} · ${item.jumlah}"
            tvJadwalPesanan.text = item.jadwal
            tvTotalPesanan.text = item.total

            val formattedDiterimaAt = formatUtcToLocalDisplay(item.diterimaAt)
            if (!formattedDiterimaAt.isNullOrBlank()) {
                tvDiterimaAtItem.visibility = View.VISIBLE
                tvDiterimaAtItem.text = "Diterima: $formattedDiterimaAt"
            } else {
                tvDiterimaAtItem.visibility = View.GONE
            }

            // Pengaturan Keadaan Tombol menurut Status Pesanan
            when (item.status.lowercase()) {
                "diterima" -> {
                    btnConfirmDiterimaItem.isEnabled = false
                    btnConfirmDiterimaItem.text = "Sudah Diterima"
                    btnConfirmDiterimaItem.alpha = 0.6f
                    btnConfirmDiterimaItem.setOnClickListener(null)
                }
                "dibatalkan" -> {
                    btnConfirmDiterimaItem.isEnabled = false
                    btnConfirmDiterimaItem.text = "Pesanan Dibatalkan"
                    btnConfirmDiterimaItem.alpha = 0.6f
                    btnConfirmDiterimaItem.setOnClickListener(null)
                }
                else -> {
                    // Menunggu dijemput, Diproses, Selesai -> Tombol AKTIF
                    btnConfirmDiterimaItem.isEnabled = true
                    btnConfirmDiterimaItem.text = "Pesanan Diterima"
                    btnConfirmDiterimaItem.alpha = 1.0f
                    btnConfirmDiterimaItem.setOnClickListener {
                        onConfirmClickListener?.invoke(item)
                    }
                }
            }
        }
        return holder.binding.root
    }

    private fun formatUtcToLocalDisplay(utcString: String?): String? {
        if (utcString.isNullOrBlank()) return null
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val cleanString = utcString.substringBefore(".").removeSuffix("Z")
            val date = inputFormat.parse(cleanString) ?: return null
            val localeID = Locale.Builder().setLanguage("id").setRegion("ID").build()
            val outputFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", localeID).apply {
                timeZone = TimeZone.getDefault()
            }
            outputFormat.format(date)
        } catch (_: Exception) {
            utcString
        }
    }
}
