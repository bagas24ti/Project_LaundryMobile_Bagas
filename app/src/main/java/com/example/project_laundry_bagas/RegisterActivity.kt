package com.example.project_laundry_bagas

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.project_laundry_bagas.data.remote.ApiResult
import com.example.project_laundry_bagas.data.remote.User
import com.example.project_laundry_bagas.data.remote.SupabaseClient
import com.example.project_laundry_bagas.data.remote.safeApiCall
import com.example.project_laundry_bagas.databinding.ActivityRegisterBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Registrasi"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.btnDaftar.setOnClickListener {
            val nama = binding.etNama.text.toString().trim()
            val phone = binding.etPhone.text.toString().trim()
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (nama.isEmpty() || phone.isEmpty() || username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Semua kolom wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Cek ketersediaan username ke Supabase sebelum lanjut ke OTP
            binding.btnDaftar.isEnabled = false
            lifecycleScope.launch {
                val result = safeApiCall {
                    SupabaseClient.instance.getUsers(usernameFilter = "eq.$username")
                }
                binding.btnDaftar.isEnabled = true

                if (isFinishing || isDestroyed) return@launch

                when (result) {
                    is ApiResult.Success<List<User>> -> {
                        if (result.data.isNotEmpty()) {
                            MaterialAlertDialogBuilder(this@RegisterActivity)
                                .setTitle("Registrasi Gagal")
                                .setMessage("Username sudah dipakai")
                                .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                                .show()
                        } else {
                            val intent = Intent(this@RegisterActivity, OtpActivity::class.java).apply {
                                putExtra("nama", nama)
                                putExtra("phone", phone)
                                putExtra("username", username)
                                putExtra("password", password)
                            }
                            startActivity(intent)
                        }
                    }
                    is ApiResult.Error -> {
                        val dialogTitle = if (result.message.contains("Tidak ada koneksi internet", ignoreCase = true)) {
                            "Kesalahan Koneksi"
                        } else {
                            "Gagal Memeriksa Username"
                        }

                        MaterialAlertDialogBuilder(this@RegisterActivity)
                            .setTitle(dialogTitle)
                            .setMessage(result.message)
                            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                            .show()
                    }
                }
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }
}
