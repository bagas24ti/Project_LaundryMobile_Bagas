package com.example.project_laundry_bagas.home.kamera

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.project_laundry_bagas.databinding.FragmentTabCaptureBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class TabCaptureFragment : Fragment() {

    private var _binding: FragmentTabCaptureBinding? = null
    private val binding get() = _binding!!

    private var currentPhotoUri: Uri? = null

    companion object {
        private const val KEY_PHOTO_URI = "key_photo_uri"
    }

    // Launcher untuk membuka aplikasi kamera bawaan
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            currentPhotoUri?.let { uri ->
                if (_binding != null) {
                    binding.ivCapturedImage.setImageURI(uri)
                    binding.tvPlaceholder.visibility = View.GONE
                }
                // Kirim broadcast agar foto terindeks di Galeri HP
                val mediaScanIntent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, uri)
                requireContext().sendBroadcast(mediaScanIntent)
                Toast.makeText(requireContext(), "Foto tersimpan di galeri (Pictures/Kilau)", Toast.LENGTH_SHORT).show()
            }
        } else if (result.resultCode == Activity.RESULT_CANCELED) {
            // Hapus entri kosong di MediaStore jika pengguna membatalkan foto
            currentPhotoUri?.let { uri ->
                try {
                    requireContext().contentResolver.delete(uri, null, null)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            currentPhotoUri = null
        }
    }

    // Launcher permintaan izin kamera runtime
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            openCamera()
        } else {
            val showRationale = shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)
            if (!showRationale) {
                // Izin ditolak secara permanen, beri dialog petunjuk Pengaturan
                showSettingsDialog()
            } else {
                Toast.makeText(requireContext(), "Izin kamera diperlukan untuk mengambil foto", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabCaptureBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Pulihkan URI foto jika ada saat rotasi layar
        if (savedInstanceState != null) {
            val uriString = savedInstanceState.getString(KEY_PHOTO_URI)
            if (!uriString.isNullOrEmpty()) {
                currentPhotoUri = Uri.parse(uriString)
                currentPhotoUri?.let { uri ->
                    binding.ivCapturedImage.setImageURI(uri)
                    binding.tvPlaceholder.visibility = View.GONE
                }
            }
        }

        binding.btnCapture.setOnClickListener {
            if (hasCameraPermission()) {
                openCamera()
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun openCamera() {
        val uri = createGalleryPhotoUri()
        if (uri != null) {
            currentPhotoUri = uri
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
            }
            cameraLauncher.launch(intent)
        } else {
            Toast.makeText(requireContext(), "Gagal membuat lokasi penyimpanan foto", Toast.LENGTH_SHORT).show()
        }
    }

    // Membuat URI di MediaStore dengan folder Pictures/Kilau
    private fun createGalleryPhotoUri(): Uri? {
        return try {
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "IMG_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                // RELATIVE_PATH hanya didukung mulai Android 10 (API 29+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Kilau")
                }
            }
            requireContext().contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun showSettingsDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Izin Kamera Diperlukan")
            .setMessage("Fitur ini membutuhkan izin kamera. Buka Pengaturan Aplikasi untuk memberikan izin?")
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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        currentPhotoUri?.let { uri ->
            outState.putString(KEY_PHOTO_URI, uri.toString())
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
