package com.example.project_laundry_bagas.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.project_laundry_bagas.AlamatActivity
import com.example.project_laundry_bagas.BaseActivity
import com.example.project_laundry_bagas.PusatInformasiActivity
import com.example.project_laundry_bagas.R
import com.example.project_laundry_bagas.data.remote.ApiResult
import com.example.project_laundry_bagas.data.remote.Pesanan
import com.example.project_laundry_bagas.data.remote.SupabaseClient
import com.example.project_laundry_bagas.data.remote.safeApiCall
import com.example.project_laundry_bagas.databinding.FragmentHomeBinding
import com.example.project_laundry_bagas.home.kamera.KameraQrActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "Pengguna") ?: "Pengguna"

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = getString(R.string.title_beranda)
            subtitle = getString(R.string.greeting_user, username)
        }

        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.main_menu, menu)
                menu.findItem(R.id.action_profile)?.isVisible = false
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_search -> {
                        Toast.makeText(requireContext(), "Search Clicked", Toast.LENGTH_SHORT).show()
                        true
                    }
                    R.id.action_settings -> {
                        Toast.makeText(requireContext(), "Settings Clicked", Toast.LENGTH_SHORT).show()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)

        val layanan = listOf(
            LayananModel("kiloan", "Kiloan", "Cuci pakaian harian", "Rp7.000/kg", R.drawable.ic_baju_cowok),
            LayananModel("satuan", "Satuan", "Cuci pakaian khusus", "Rp25.000/item", R.drawable.ic_baju_cewek),
            LayananModel("express", "Express", "Selesai lebih cepat", "Rp12.000/kg", R.drawable.ic_kilat),
            LayananModel("sepatu", "Sepatu", "Perawatan sepatu", "Rp30.000/pasang", R.drawable.ic_sepatu)
        )
        binding.rvLayanan.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvLayanan.isNestedScrollingEnabled = false
        binding.rvLayanan.adapter = LayananAdapter(layanan) { item ->
            val intent = Intent(requireContext(), OrderActivity::class.java).apply {
                putExtra("extra_layanan", item.nama)
                putExtra(
                    OrderActivity.EXTRA_PRICE_PER_KG,
                    when (item.kode) {
                        "satuan" -> 25000
                        "express" -> 12000
                        "sepatu" -> 30000
                        else -> 7000
                    }
                )
                putExtra(
                    OrderActivity.EXTRA_ESTIMATE_DAYS,
                    when (item.kode) {
                        "satuan" -> "1-2 hari kerja"
                        "express" -> "1 hari kerja"
                        "sepatu" -> "2 hari kerja"
                        else -> "2-3 hari kerja"
                    }
                )
            }
            startActivity(intent)
        }

        // Quick Menu Click Listeners
        binding.btnQuickPesan.setOnClickListener {
            startActivity(Intent(requireContext(), OrderActivity::class.java).apply {
                putExtra("extra_layanan", "Kiloan")
            })
        }

        binding.btnQuickRiwayat.setOnClickListener {
            (requireActivity() as? BaseActivity)?.selectBottomNavTab(R.id.riwayat)
        }

        binding.btnQuickAlamat.setOnClickListener {
            startActivity(Intent(requireContext(), AlamatActivity::class.java))
        }

        binding.btnQuickInfo.setOnClickListener {
            startActivity(Intent(requireContext(), PusatInformasiActivity::class.java))
        }

        // Membuka Halaman Kamera & QR (Pertemuan 14)
        binding.btnQuickKameraQr.setOnClickListener {
            startActivity(Intent(requireContext(), KameraQrActivity::class.java))
        }

        binding.btnQuickTips.setOnClickListener {
            startActivity(Intent(requireContext(), WebViewActivity::class.java))
        }

        binding.btnBuatPesanan.setOnClickListener {
            startActivity(Intent(requireContext(), OrderActivity::class.java).apply {
                putExtra("extra_layanan", "Kiloan")
            })
        }
    }

    override fun onResume() {
        super.onResume()
        updateActiveOrderCard()
    }

    private fun updateActiveOrderCard() {
        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val userId = sharedPref.getLong("user_id", -1L)

        if (userId == -1L) {
            binding.tvOrderId.text = "Belum Ada Pesanan"
            binding.tvOrderStatus.text = "Kosong"
            binding.tvOrderService.text = "Belum ada pesanan aktif (Mode Tamu)"
            binding.tvOrderDate.text = "Silakan buat pesanan baru"
            binding.btnHomeConfirmDiterima.visibility = View.GONE
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val result = safeApiCall {
                SupabaseClient.instance.getPesanan(userIdFilter = "eq.$userId", order = "created_at.desc")
            }
            if (_binding == null) return@launch

            when (result) {
                is ApiResult.Success<List<Pesanan>> -> {
                    val latestOrder = result.data.firstOrNull()

                    if (latestOrder != null) {
                        val status = latestOrder.status ?: ""
                        val isDiterima = status.equals("Diterima", ignoreCase = true)
                        val isDibatalkan = status.equals("Dibatalkan", ignoreCase = true)

                        if (!isDiterima && !isDibatalkan) {
                            val isSelesai = status.equals("Selesai", ignoreCase = true)
                            binding.tvOrderId.text = "No. Pesanan: ${latestOrder.kode ?: "#KL-${latestOrder.id}"}"
                            binding.tvOrderStatus.text = if (isSelesai) "Selesai - menunggu konfirmasi" else status
                            binding.tvOrderService.text = "Layanan: ${latestOrder.layanan}"
                            binding.tvOrderDate.text = "Jadwal: ${latestOrder.tanggalJemput}, ${latestOrder.jamJemput}"

                            // Tombol "Pesanan Diterima" SELALU TAMPIL untuk pesanan aktif (Menunggu dijemput, Diproses, Selesai)
                            binding.btnHomeConfirmDiterima.visibility = View.VISIBLE
                            binding.btnHomeConfirmDiterima.isEnabled = true
                            binding.btnHomeConfirmDiterima.text = "Pesanan Diterima"
                            binding.btnHomeConfirmDiterima.setOnClickListener {
                                showConfirmReceivedDialogHome(latestOrder)
                            }
                        } else {
                            // Status "Diterima" atau "Dibatalkan" -> Tidak tampil sebagai pesanan aktif
                            binding.tvOrderId.text = "Belum Ada Pesanan"
                            binding.tvOrderStatus.text = "Kosong"
                            binding.tvOrderService.text = "Belum ada pesanan aktif"
                            binding.tvOrderDate.text = "Silakan buat pesanan baru"
                            binding.btnHomeConfirmDiterima.visibility = View.GONE
                        }
                    } else {
                        binding.tvOrderId.text = "Belum Ada Pesanan"
                        binding.tvOrderStatus.text = "Kosong"
                        binding.tvOrderService.text = "Belum ada pesanan aktif"
                        binding.tvOrderDate.text = "Silakan buat pesanan baru"
                        binding.btnHomeConfirmDiterima.visibility = View.GONE
                    }
                }
                is ApiResult.Error -> {
                    val orderPrefs = requireContext().getSharedPreferences("order_pref", Context.MODE_PRIVATE)
                    val lastOrderId = orderPrefs.getString("last_order_id", null)
                    val lastOrderJadwal = orderPrefs.getString("last_order_jadwal", null)
                    val lastOrderStatus = orderPrefs.getString("last_order_status", null)
                    val lastOrderService = orderPrefs.getString("last_order_service", "Cuci Regular")

                    if (lastOrderId != null && lastOrderJadwal != null && lastOrderStatus != null &&
                        !lastOrderStatus.equals("Diterima", ignoreCase = true) &&
                        !lastOrderStatus.equals("Dibatalkan", ignoreCase = true)
                    ) {
                        binding.tvOrderId.text = "No. Pesanan: $lastOrderId"
                        binding.tvOrderStatus.text = lastOrderStatus
                        binding.tvOrderService.text = "Layanan: $lastOrderService"
                        binding.tvOrderDate.text = "Jadwal: $lastOrderJadwal"
                        binding.btnHomeConfirmDiterima.visibility = View.VISIBLE
                        binding.btnHomeConfirmDiterima.isEnabled = true
                        binding.btnHomeConfirmDiterima.text = "Pesanan Diterima"
                    } else {
                        binding.tvOrderId.text = "Belum Ada Pesanan"
                        binding.tvOrderStatus.text = "Kosong"
                        binding.tvOrderService.text = "Belum ada pesanan aktif"
                        binding.tvOrderDate.text = "Silakan buat pesanan baru"
                        binding.btnHomeConfirmDiterima.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun showConfirmReceivedDialogHome(order: Pesanan) {
        val dbId = order.id ?: return
        val isSelesai = (order.status ?: "").equals("Selesai", ignoreCase = true)

        val message = if (isSelesai) {
            "Apakah cucianmu sudah diterima dalam kondisi baik?"
        } else {
            "Pesanan ini belum berstatus Selesai. Tetap konfirmasi bahwa cucian sudah diterima?"
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Konfirmasi Penerimaan")
            .setMessage(message)
            .setPositiveButton("Ya, Sudah Diterima") { dialog, _ ->
                dialog.dismiss()
                performConfirmReceivedHome(dbId)
            }
            .setNegativeButton("Belum") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun performConfirmReceivedHome(dbId: Long) {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        val utcTimestamp = sdf.format(Date())

        viewLifecycleOwner.lifecycleScope.launch {
            val result = safeApiCall {
                SupabaseClient.instance.updatePesanan(
                    "eq.$dbId",
                    mapOf(
                        "status" to "Diterima",
                        "diterima_at" to utcTimestamp
                    )
                )
            }

            if (_binding == null) return@launch

            when (result) {
                is ApiResult.Success -> {
                    Toast.makeText(requireContext(), "Terima kasih, pesanan telah dikonfirmasi", Toast.LENGTH_SHORT).show()
                    updateActiveOrderCard()
                }
                is ApiResult.Error -> {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Gagal Mengonfirmasi")
                        .setMessage(result.message)
                        .setPositiveButton("Coba Lagi") { d, _ ->
                            d.dismiss()
                            performConfirmReceivedHome(dbId)
                        }
                        .setNegativeButton("Tutup") { d, _ -> d.dismiss() }
                        .show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
