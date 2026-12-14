package com.example.project_laundry_bagas.home.kamera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.project_laundry_bagas.data.remote.ApiResult
import com.example.project_laundry_bagas.data.remote.SupabaseClient
import com.example.project_laundry_bagas.data.remote.safeApiCall
import com.example.project_laundry_bagas.databinding.FragmentTabScanBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class TabScanFragment : Fragment() {

    private var _binding: FragmentTabScanBinding? = null
    private val binding get() = _binding!!

    private var cameraProvider: ProcessCameraProvider? = null
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var scanner: BarcodeScanner

    private var lastScannedCode: String? = null
    private var lastScannedTime: Long = 0L
    private var isDialogShowing: Boolean = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            val showRationale = shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)
            if (!showRationale) {
                showSettingsDialog()
            } else {
                Toast.makeText(requireContext(), "Izin kamera diperlukan untuk scan QR Code", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabScanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        cameraExecutor = Executors.newSingleThreadExecutor()
        scanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }

    override fun onResume() {
        super.onResume()
        if (hasCameraPermission()) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onPause() {
        super.onPause()
        cameraProvider?.unbindAll()
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(binding.previewView.surfaceProvider)
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    processImageProxy(imageProxy)
                }

                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                Log.e("TabScan", "Gagal memulai kamera: ${e.message}", e)
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null && _binding != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val barcode = barcodes.firstOrNull()
                    val rawValue = barcode?.rawValue
                    if (!rawValue.isNullOrBlank() && _binding != null && isAdded) {
                        val currentTime = System.currentTimeMillis()
                        // Mencegah deteksi berulang dalam jeda 2 detik atau saat dialog aktif
                        if (!isDialogShowing && (rawValue != lastScannedCode || (currentTime - lastScannedTime) > 2000)) {
                            lastScannedCode = rawValue
                            lastScannedTime = currentTime

                            requireActivity().runOnUiThread {
                                if (_binding != null) {
                                    binding.tvScanResult.text = "Hasil: $rawValue"
                                    handleQrCodeResult(rawValue)
                                }
                            }
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("TabScan", "Gagal memproses QR Code", e)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    // Penanganan hasil scan QR (Pencarian Supabase jika berupa kode pesanan #KL-)
    private fun handleQrCodeResult(code: String) {
        if (!code.startsWith("#KL-")) {
            return
        }

        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val userId = sharedPref.getLong("user_id", -1L)

        if (userId == -1L) {
            return
        }

        isDialogShowing = true
        lifecycleScope.launch {
            val result = safeApiCall {
                SupabaseClient.instance.getPesanan(
                    userIdFilter = "eq.$userId",
                    kodeFilter = "eq.$code"
                )
            }

            if (_binding != null && isAdded) {
                when (result) {
                    is ApiResult.Success -> {
                        val pesanan = result.data.firstOrNull()
                        if (pesanan != null) {
                            val formattedDiterima = formatUtcToLocalDisplay(pesanan.diterimaAt)
                            showOrderDetailsDialog(
                                kode = pesanan.kode ?: code,
                                layanan = pesanan.layanan ?: "-",
                                status = pesanan.status ?: "Aktif",
                                jadwal = "${pesanan.tanggalJemput}, ${pesanan.jamJemput}",
                                diterimaAt = formattedDiterima
                            )
                        } else {
                            showNotFoundDialog(code)
                        }
                    }
                    is ApiResult.Error -> {
                        Toast.makeText(requireContext(), "Gagal mencari pesanan: ${result.message}", Toast.LENGTH_SHORT).show()
                        isDialogShowing = false
                    }
                }
            } else {
                isDialogShowing = false
            }
        }
    }

    private fun showOrderDetailsDialog(kode: String, layanan: String, status: String, jadwal: String, diterimaAt: String? = null) {
        val message = "Kode: $kode\nLayanan: $layanan\nJadwal: $jadwal\nStatus: $status" +
                if (!diterimaAt.isNullOrBlank()) "\nDiterima pada: $diterimaAt" else ""

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Detail Pesanan")
            .setMessage(message)
            .setPositiveButton("Tutup") { dialog, _ ->
                dialog.dismiss()
                isDialogShowing = false
            }
            .setOnDismissListener {
                isDialogShowing = false
            }
            .show()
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

    private fun showNotFoundDialog(kode: String) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Pesanan Tidak Ditemukan")
            .setMessage("Kode pesanan $kode tidak ditemukan pada akun ini.")
            .setPositiveButton("Tutup") { dialog, _ ->
                dialog.dismiss()
                isDialogShowing = false
            }
            .setOnDismissListener {
                isDialogShowing = false
            }
            .show()
    }

    private fun showSettingsDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Izin Kamera Diperlukan")
            .setMessage("Scan QR Code membutuhkan izin kamera. Buka Pengaturan Aplikasi untuk memberikan izin?")
            .setPositiveButton("Buka Pengaturan") { dialog, _ ->
                dialog.dismiss()
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", requireContext().packageName, null)
                }
                startActivity(intent)
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (::cameraExecutor.isInitialized) {
            cameraExecutor.shutdown()
        }
        if (::scanner.isInitialized) {
            scanner.close()
        }
        _binding = null
    }
}
