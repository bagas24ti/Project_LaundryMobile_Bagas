package com.example.project_laundry_bagas

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project_laundry_bagas.data.remote.Alamat
import com.example.project_laundry_bagas.data.remote.AlamatRequest
import com.example.project_laundry_bagas.data.remote.ApiResult
import com.example.project_laundry_bagas.data.remote.SupabaseClient
import com.example.project_laundry_bagas.data.remote.safeApiCall
import com.example.project_laundry_bagas.databinding.ActivityAlamatBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.launch

class AlamatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAlamatBinding
    private var alamatList: List<Alamat> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAlamatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Alamat Tersimpan"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.rvAlamat.layoutManager = LinearLayoutManager(this)

        binding.btnTambahAlamat.setOnClickListener {
            val userId = getUserId()
            if (userId == -1L) {
                showGuestDialog()
            } else {
                showAlamatFormDialog(null)
            }
        }

        loadAlamat()
    }

    private fun getUserId(): Long {
        val pref = getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        return pref.getLong("user_id", -1L)
    }

    private fun showGuestDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Mode Tamu")
            .setMessage("Silakan daftar akun terlebih dahulu untuk memakai fitur ini")
            .setPositiveButton("Daftar") { dialog, _ ->
                dialog.dismiss()
                startActivity(Intent(this, RegisterActivity::class.java))
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun loadAlamat() {
        val userId = getUserId()
        if (userId == -1L) {
            binding.tvKosong.visibility = View.VISIBLE
            binding.tvKosong.text = "Silakan login untuk melihat alamat tersimpan"
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.tvKosong.visibility = View.GONE

        lifecycleScope.launch {
            val result = safeApiCall {
                SupabaseClient.instance.getAlamat(userIdFilter = "eq.$userId")
            }
            binding.progressBar.visibility = View.GONE

            when (result) {
                is ApiResult.Success<List<Alamat>> -> {
                    alamatList = result.data
                    if (alamatList.isEmpty()) {
                        binding.tvKosong.visibility = View.VISIBLE
                        binding.tvKosong.text = "Belum ada alamat tersimpan"
                        binding.rvAlamat.adapter = null
                    } else {
                        binding.tvKosong.visibility = View.GONE
                        binding.rvAlamat.adapter = AlamatAdapter(
                            list = alamatList,
                            onEditClick = { alamat -> showAlamatFormDialog(alamat) },
                            onDeleteClick = { alamat -> confirmDeleteAlamat(alamat) }
                        )
                    }
                }
                is ApiResult.Error -> {
                    binding.tvKosong.visibility = View.VISIBLE
                    binding.tvKosong.text = result.message
                    Toast.makeText(this@AlamatActivity, result.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showAlamatFormDialog(alamat: Alamat?) {
        val userId = getUserId()
        if (userId == -1L) {
            showGuestDialog()
            return
        }

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_alamat_form, null)
        val etLabel = dialogView.findViewById<EditText>(R.id.etLabelDialog)
        val etAlamat = dialogView.findViewById<EditText>(R.id.etAlamatDialog)
        val etCatatan = dialogView.findViewById<EditText>(R.id.etCatatanDialog)
        val switchUtama = dialogView.findViewById<SwitchMaterial>(R.id.switchUtamaDialog)

        if (alamat != null) {
            etLabel.setText(alamat.label)
            etAlamat.setText(alamat.alamatLengkap)
            etCatatan.setText(alamat.catatanKurir)
            switchUtama.isChecked = alamat.isUtama == true
        } else {
            switchUtama.isChecked = alamatList.isEmpty()
        }

        val titleText = if (alamat == null) "Tambah Alamat Baru" else "Ubah Alamat"

        MaterialAlertDialogBuilder(this)
            .setTitle(titleText)
            .setView(dialogView)
            .setPositiveButton("Simpan") { dialog, _ ->
                val label = etLabel.text.toString().trim()
                val alamatLengkap = etAlamat.text.toString().trim()
                val catatan = etCatatan.text.toString().trim()
                val isUtama = switchUtama.isChecked

                if (label.isEmpty() || alamatLengkap.isEmpty()) {
                    Toast.makeText(this, "Label dan Alamat Lengkap wajib diisi", Toast.LENGTH_SHORT).show()
                } else {
                    saveAlamatToSupabase(alamat?.id, label, alamatLengkap, catatan, isUtama)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun saveAlamatToSupabase(alamatId: Long?, label: String, alamatLengkap: String, catatan: String, isUtama: Boolean) {
        val userId = getUserId()
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            if (isUtama) {
                safeApiCall {
                    SupabaseClient.instance.updateAlamat("eq.$userId", mapOf("is_utama" to false))
                }
            }

            val result = if (alamatId == null) {
                val req = AlamatRequest(
                    userId = userId,
                    label = label,
                    alamatLengkap = alamatLengkap,
                    catatanKurir = catatan,
                    isUtama = isUtama
                )
                safeApiCall { SupabaseClient.instance.createAlamat(req) }
            } else {
                val updateMap = mapOf(
                    "label" to label,
                    "alamat_lengkap" to alamatLengkap,
                    "catatan_kurir" to catatan,
                    "is_utama" to isUtama
                )
                safeApiCall { SupabaseClient.instance.updateAlamat("eq.$alamatId", updateMap) }
            }

            binding.progressBar.visibility = View.GONE
            when (result) {
                is ApiResult.Success -> {
                    Toast.makeText(this@AlamatActivity, "Alamat berhasil disimpan", Toast.LENGTH_SHORT).show()
                    loadAlamat()
                }
                is ApiResult.Error -> {
                    Toast.makeText(this@AlamatActivity, result.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun confirmDeleteAlamat(alamat: Alamat) {
        val id = alamat.id ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Alamat")
            .setMessage("Apakah kamu yakin ingin menghapus alamat '${alamat.label}'?")
            .setPositiveButton("Hapus") { dialog, _ ->
                dialog.dismiss()
                binding.progressBar.visibility = View.VISIBLE
                lifecycleScope.launch {
                    val result = safeApiCall { SupabaseClient.instance.deleteAlamat("eq.$id") }
                    binding.progressBar.visibility = View.GONE
                    when (result) {
                        is ApiResult.Success -> {
                            Toast.makeText(this@AlamatActivity, "Alamat berhasil dihapus", Toast.LENGTH_SHORT).show()
                            loadAlamat()
                        }
                        is ApiResult.Error -> {
                            Toast.makeText(this@AlamatActivity, result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { onBackPressedDispatcher.onBackPressed(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
