package com.example.project_laundry_bagas.note

import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doOnTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.project_laundry_bagas.R
import com.example.project_laundry_bagas.data.AppDatabase
import com.example.project_laundry_bagas.data.entity.NoteEntity
import com.example.project_laundry_bagas.databinding.ActivityNoteFormBinding
import kotlinx.coroutines.launch

class NoteFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNoteFormBinding
    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityNoteFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Tambah Catatan"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        // Inisialisasi Room Database (Pola Singleton)
        db = AppDatabase.getInstance(this)

        binding.etTitle.doOnTextChanged { _, _, _, _ -> binding.tilTitle.error = null }
        binding.etContent.doOnTextChanged { _, _, _, _ -> binding.tilContent.error = null }

        // Event simpan catatan ke Room database
        binding.btnSaveNote.setOnClickListener {
            val title = binding.etTitle.text.toString().trim()
            val content = binding.etContent.text.toString().trim()

            var isValid = true
            if (title.isBlank()) {
                binding.tilTitle.error = "Judul wajib diisi"
                isValid = false
            }
            if (content.isBlank()) {
                binding.tilContent.error = "Isi catatan wajib diisi"
                isValid = false
            }

            if (!isValid) {
                Toast.makeText(this, "Isi semua kolom!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Simpan catatan ke Room DB via coroutine scope
            lifecycleScope.launch {
                db.noteDao().insert(
                    NoteEntity(
                        title = title,
                        content = content,
                        createdAt = System.currentTimeMillis()
                    )
                )
                Toast.makeText(this@NoteFormActivity, "Catatan berhasil disimpan", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
