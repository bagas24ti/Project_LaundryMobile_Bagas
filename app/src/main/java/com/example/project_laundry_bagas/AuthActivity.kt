package com.example.project_laundry_bagas

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doOnTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.project_laundry_bagas.data.remote.ApiResult
import com.example.project_laundry_bagas.data.remote.SupabaseClient
import com.example.project_laundry_bagas.data.remote.User
import com.example.project_laundry_bagas.data.remote.safeApiCall
import com.example.project_laundry_bagas.databinding.ActivityAuthBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.etUsername.doOnTextChanged { _, _, _, _ -> binding.tilUsername.error = null }
        binding.etPassword.doOnTextChanged { _, _, _, _ -> binding.tilPassword.error = null }

        binding.btnLogin.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            var isValid = true
            if (username.isEmpty()) {
                binding.tilUsername.error = "Username wajib diisi"
                isValid = false
            }
            if (password.isEmpty()) {
                binding.tilPassword.error = "Kata sandi wajib diisi"
                isValid = false
            }
            if (!isValid) return@setOnClickListener

            binding.btnLogin.isEnabled = false
            lifecycleScope.launch {
                val result = safeApiCall {
                    SupabaseClient.instance.getUsers(
                        usernameFilter = "eq.$username",
                        passwordFilter = "eq.$password",
                        select = "id,nama,no_hp,username"
                    )
                }
                binding.btnLogin.isEnabled = true

                when (result) {
                    is ApiResult.Success<List<User>> -> {
                        if (result.data.isNotEmpty()) {
                            val user = result.data.first()
                            val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
                            sharedPref.edit().apply {
                                putBoolean("isLogin", true)
                                putLong("user_id", user.id ?: -1L)
                                putString("username", user.username ?: username)
                                putString("nama", user.nama ?: "")
                                putString("no_hp", user.noHp ?: "")
                                apply()
                            }
                            startActivity(Intent(this@AuthActivity, BaseActivity::class.java))
                            finish()
                        } else if (username == password) {
                            val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
                            sharedPref.edit().apply {
                                putBoolean("isLogin", true)
                                putLong("user_id", -1L)
                                putString("username", username)
                                putString("nama", "Tamu")
                                apply()
                            }
                            startActivity(Intent(this@AuthActivity, BaseActivity::class.java))
                            finish()
                        } else {
                            MaterialAlertDialogBuilder(this@AuthActivity)
                                .setTitle("Login Gagal")
                                .setMessage("Silahkan coba lagi")
                                .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                                .show()
                        }
                    }
                    is ApiResult.Error -> {
                        if (username == password) {
                            val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
                            sharedPref.edit().apply {
                                putBoolean("isLogin", true)
                                putLong("user_id", -1L)
                                putString("username", username)
                                putString("nama", "Tamu")
                                apply()
                            }
                            startActivity(Intent(this@AuthActivity, BaseActivity::class.java))
                            finish()
                        } else {
                            MaterialAlertDialogBuilder(this@AuthActivity)
                                .setTitle("Gagal Login")
                                .setMessage(result.message)
                                .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                                .show()
                        }
                    }
                }
            }
        }

        binding.btnRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}
