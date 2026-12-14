package com.example.project_laundry_bagas.home.kamera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.project_laundry_bagas.data.remote.ApiResult
import com.example.project_laundry_bagas.data.remote.SupabaseClient
import com.example.project_laundry_bagas.data.remote.safeApiCall
import com.example.project_laundry_bagas.databinding.FragmentTabQrcodeBinding
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.launch

class TabQrcodeFragment : Fragment() {

    private var _binding: FragmentTabQrcodeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabQrcodeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.edtQrInput.doOnTextChanged { _, _, _, _ ->
            binding.tilQrInput.error = null
        }

        binding.btnGenerate.setOnClickListener {
            val text = binding.edtQrInput.text.toString().trim()
            if (text.isEmpty()) {
                binding.tilQrInput.error = "Masukkan teks atau kode pesanan"
                return@setOnClickListener
            }

            try {
                val bitmap = createQR(text)
                binding.ivQrCode.setImageBitmap(bitmap)
                binding.tvQrPlaceholder.visibility = View.GONE
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Gagal membuat QR Code", Toast.LENGTH_SHORT).show()
            }
        }

        // Ambil kode pesanan terakhir dari Supabase
        binding.btnPakaiKode.setOnClickListener {
            val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            val userId = sharedPref.getLong("user_id", -1L)

            if (userId == -1L) {
                Toast.makeText(requireContext(), "Belum ada pesanan (Mode Tamu)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val result = safeApiCall {
                    SupabaseClient.instance.getPesanan(
                        userIdFilter = "eq.$userId",
                        order = "created_at.desc"
                    )
                }

                if (_binding != null) {
                    when (result) {
                        is ApiResult.Success -> {
                            val latestOrder = result.data.firstOrNull()
                            if (latestOrder != null && !latestOrder.kode.isNullOrBlank()) {
                                binding.edtQrInput.setText(latestOrder.kode)
                                binding.btnGenerate.performClick()
                            } else {
                                Toast.makeText(requireContext(), "Belum ada pesanan tersimpan", Toast.LENGTH_SHORT).show()
                            }
                        }
                        is ApiResult.Error -> {
                            Toast.makeText(requireContext(), "Gagal mengambil pesanan: ${result.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    // Fungsi membuat Bitmap QR Code dari teks menggunakan ZXing
    private fun createQR(text: String): Bitmap {
        val size = 500
        val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")
        val bitMatrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size)

        for (y in 0 until size) {
            val offset = y * size
            for (x in 0 until size) {
                pixels[offset + x] = if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }

        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        return bitmap
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
