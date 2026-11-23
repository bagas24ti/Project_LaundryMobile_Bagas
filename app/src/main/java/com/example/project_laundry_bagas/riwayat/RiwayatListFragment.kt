package com.example.project_laundry_bagas.riwayat

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.project_laundry_bagas.R
import com.example.project_laundry_bagas.data.remote.ApiResult
import com.example.project_laundry_bagas.data.remote.Pesanan
import com.example.project_laundry_bagas.data.remote.SupabaseClient
import com.example.project_laundry_bagas.data.remote.safeApiCall
import com.example.project_laundry_bagas.databinding.FragmentRiwayatListBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class RiwayatListFragment : Fragment() {

    private var _binding: FragmentRiwayatListBinding? = null
    private val binding get() = _binding!!
    private var orders: List<RiwayatModel> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRiwayatListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.lvRiwayat.emptyView = binding.tvKosong
        binding.lvRiwayat.setOnItemClickListener { _, _, position, _ ->
            if (position in orders.indices) {
                showOrderDetail(orders[position])
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) loadOrders()
    }

    private fun getUserId(): Long {
        val pref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        return pref.getLong("user_id", -1L)
    }

    fun loadOrders() {
        val userId = getUserId()
        if (userId == -1L) {
            binding.tvKosong.text = "Belum ada pesanan (Mode Tamu)"
            binding.lvRiwayat.adapter = null
            return
        }

        binding.tvKosong.text = "Memuat pesanan..."

        viewLifecycleOwner.lifecycleScope.launch {
            val result = safeApiCall {
                SupabaseClient.instance.getPesanan(userIdFilter = "eq.$userId", order = "created_at.desc")
            }

            if (_binding == null) return@launch

            when (result) {
                is ApiResult.Success<List<Pesanan>> -> {
                    val rawList = result.data
                    val mappedList = rawList.map { p ->
                        RiwayatModel(
                            id = p.kode ?: "#KL-${p.id}",
                            dbId = p.id,
                            layanan = p.layanan ?: "Laundry",
                            jumlah = "${p.jumlah ?: 0} ${p.satuan ?: ""}",
                            jadwal = "${p.tanggalJemput ?: ""}, ${p.jamJemput ?: ""}",
                            total = formatRupiah((p.total ?: 0).toInt()),
                            status = p.status ?: "Menunggu dijemput",
                            alamat = p.alamat,
                            catatan = p.catatan,
                            rawTanggal = p.tanggalJemput,
                            rawJam = p.jamJemput
                        )
                    }

                    val filterType = requireArguments().getString(ARG_FILTER)
                    orders = when (filterType) {
                        FILTER_ACTIVE -> mappedList.filter {
                            it.status.equals("Menunggu dijemput", ignoreCase = true) ||
                                    it.status.equals("Diproses", ignoreCase = true)
                        }
                        FILTER_FINISHED -> mappedList.filter {
                            it.status.equals("Selesai", ignoreCase = true) ||
                                    it.status.equals("Dibatalkan", ignoreCase = true)
                        }
                        else -> mappedList
                    }

                    if (orders.isEmpty()) {
                        binding.tvKosong.text = "Belum ada pesanan"
                        binding.lvRiwayat.adapter = null
                    } else {
                        binding.lvRiwayat.adapter = RiwayatAdapter(requireContext(), orders)
                    }

                    (parentFragment as? RiwayatFragment)?.updateActiveBadge(
                        mappedList.count {
                            it.status.equals("Menunggu dijemput", ignoreCase = true) ||
                                    it.status.equals("Diproses", ignoreCase = true)
                        }
                    )
                }
                is ApiResult.Error -> {
                    binding.tvKosong.text = "${result.message}\nSentuh untuk coba lagi"
                    binding.tvKosong.setOnClickListener { loadOrders() }
                    binding.lvRiwayat.adapter = null
                }
            }
        }
    }

    private fun showOrderDetail(order: RiwayatModel) {
        val isMenunggu = order.status.equals("Menunggu dijemput", ignoreCase = true)
        val isFinishedOrCancelled = order.status.equals("Selesai", ignoreCase = true) ||
                order.status.equals("Dibatalkan", ignoreCase = true)

        val builder = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Detail Pesanan ${order.id}")
            .setMessage(
                "Layanan: ${order.layanan}\n" +
                        "Jumlah: ${order.jumlah}\n" +
                        "Jadwal: ${order.jadwal}\n" +
                        "Total: ${order.total}\n" +
                        "Status: ${order.status}\n" +
                        if (!order.alamat.isNullOrBlank()) "Alamat: ${order.alamat}\n" else "" +
                        if (!order.catatan.isNullOrBlank()) "Catatan: ${order.catatan}\n" else ""
            )

        if (isMenunggu) {
            builder.setPositiveButton("Ubah Pesanan") { dialog, _ ->
                dialog.dismiss()
                showEditOrderDialog(order)
            }
            builder.setNeutralButton("Batalkan") { dialog, _ ->
                dialog.dismiss()
                confirmCancelOrder(order)
            }
            builder.setNegativeButton("Tutup") { dialog, _ -> dialog.dismiss() }
        } else if (isFinishedOrCancelled) {
            builder.setPositiveButton("Hapus") { dialog, _ ->
                dialog.dismiss()
                confirmDeleteOrder(order)
            }
            builder.setNegativeButton("Tutup") { dialog, _ -> dialog.dismiss() }
        } else {
            builder.setPositiveButton("Tutup") { dialog, _ -> dialog.dismiss() }
        }

        builder.show()
    }

    private fun showEditOrderDialog(order: RiwayatModel) {
        val dbId = order.dbId ?: return
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_pesanan, null)
        val etNotes = dialogView.findViewById<EditText>(R.id.etCatatanEdit)
        etNotes.setText(order.catatan ?: "")

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Ubah Catatan Pesanan")
            .setView(dialogView)
            .setPositiveButton("Simpan") { dialog, _ ->
                val newNotes = etNotes.text.toString().trim()
                dialog.dismiss()

                viewLifecycleOwner.lifecycleScope.launch {
                    val result = safeApiCall {
                        SupabaseClient.instance.updatePesanan("eq.$dbId", mapOf("catatan" to newNotes))
                    }
                    when (result) {
                        is ApiResult.Success -> {
                            Toast.makeText(requireContext(), "Pesanan berhasil diubah", Toast.LENGTH_SHORT).show()
                            loadOrders()
                        }
                        is ApiResult.Error -> {
                            Toast.makeText(requireContext(), result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun confirmCancelOrder(order: RiwayatModel) {
        val dbId = order.dbId ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Batalkan Pesanan")
            .setMessage("Apakah kamu yakin ingin membatalkan pesanan ${order.id}?")
            .setPositiveButton("Ya, Batalkan") { dialog, _ ->
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = safeApiCall {
                        SupabaseClient.instance.updatePesanan("eq.$dbId", mapOf("status" to "Dibatalkan"))
                    }
                    when (result) {
                        is ApiResult.Success -> {
                            Toast.makeText(requireContext(), "Pesanan berhasil dibatalkan", Toast.LENGTH_SHORT).show()
                            loadOrders()
                        }
                        is ApiResult.Error -> {
                            Toast.makeText(requireContext(), result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun confirmDeleteOrder(order: RiwayatModel) {
        val dbId = order.dbId ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Pesanan")
            .setMessage("Apakah kamu yakin ingin menghapus riwayat pesanan ${order.id}?")
            .setPositiveButton("Hapus") { dialog, _ ->
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = safeApiCall {
                        SupabaseClient.instance.deletePesanan("eq.$dbId")
                    }
                    when (result) {
                        is ApiResult.Success -> {
                            Toast.makeText(requireContext(), "Pesanan berhasil dihapus", Toast.LENGTH_SHORT).show()
                            loadOrders()
                        }
                        is ApiResult.Error -> {
                            Toast.makeText(requireContext(), result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun formatRupiah(amount: Int): String {
        val localeID = Locale.Builder().setLanguage("id").setRegion("ID").build()
        val numberFormat = NumberFormat.getCurrencyInstance(localeID)
        numberFormat.maximumFractionDigits = 0
        return numberFormat.format(amount).replace("Rp", "Rp").replace(",00", "")
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val ARG_FILTER = "filter"
        private const val FILTER_ALL = "semua"
        private const val FILTER_ACTIVE = "aktif"
        private const val FILTER_FINISHED = "selesai"

        fun newInstance(filter: String) = RiwayatListFragment().apply {
            arguments = Bundle().apply { putString(ARG_FILTER, filter) }
        }
    }
}
