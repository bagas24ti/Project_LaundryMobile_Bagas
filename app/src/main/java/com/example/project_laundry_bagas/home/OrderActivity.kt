package com.example.project_laundry_bagas.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.project_laundry_bagas.R
import com.example.project_laundry_bagas.RegisterActivity
import com.example.project_laundry_bagas.data.AppDatabase
import com.example.project_laundry_bagas.data.remote.Alamat
import com.example.project_laundry_bagas.data.remote.ApiResult
import com.example.project_laundry_bagas.data.remote.PesananRequest
import com.example.project_laundry_bagas.data.remote.SupabaseClient
import com.example.project_laundry_bagas.data.remote.safeApiCall
import com.example.project_laundry_bagas.databinding.ActivityOrderBinding
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class OrderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderBinding

    private var weight: Int = DEFAULT_WEIGHT
    private var pricePerKg: Int = DEFAULT_PRICE_PER_KG
    private var serviceName: String = DEFAULT_SERVICE_NAME
    private var estimateDays: String = DEFAULT_ESTIMATE_DAYS

    private var selectedTimestampUtc: Long? = null
    private var selectedHour: Int? = null
    private var selectedMinute: Int? = null

    private var userSavedAddresses: List<Alamat> = emptyList()
    private var selectedAlamatLengkap: String = ""

    companion object {
        const val EXTRA_SERVICE_NAME = "extra_service_name"
        const val EXTRA_PRICE_PER_KG = "extra_price_per_kg"
        const val EXTRA_ESTIMATE_DAYS = "extra_estimate_days"

        private const val KEY_WEIGHT = "key_weight"
        private const val DEFAULT_WEIGHT = 3
        private const val DEFAULT_PRICE_PER_KG = 7000
        private const val DEFAULT_SERVICE_NAME = "Cuci Kiloan"
        private const val DEFAULT_ESTIMATE_DAYS = "2-3 hari kerja"
        private const val MIN_WEIGHT = 1
        private const val MAX_WEIGHT = 30
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOrderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        if (savedInstanceState != null) {
            weight = savedInstanceState.getInt(KEY_WEIGHT, DEFAULT_WEIGHT)
        }

        val extraLayanan = intent.getStringExtra("extra_layanan") ?: intent.getStringExtra(EXTRA_SERVICE_NAME) ?: "Kiloan"

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = getString(R.string.title_buat_pesanan)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowShowHomeEnabledIfPossible()
        }

        // Setup ChipGroup Layanan
        binding.chipGroupLayanan.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId) ?: return@setOnCheckedStateChangeListener
            val selectedName = chip.text.toString()
            updateServiceFromChip(selectedName)
        }

        // Set initial chip check berdasarkan extra
        when (extraLayanan) {
            "Satuan", "Cuci Satuan" -> binding.chipGroupLayanan.check(R.id.chipSatuan)
            "Express", "Cuci Express" -> binding.chipGroupLayanan.check(R.id.chipExpress)
            "Sepatu", "Cuci Sepatu" -> binding.chipGroupLayanan.check(R.id.chipSepatu)
            else -> binding.chipGroupLayanan.check(R.id.chipKiloan)
        }

        selectedAlamatLengkap = getString(R.string.address_detail)

        // Pilih Alamat dari Supabase
        binding.cardAlamat.setOnClickListener {
            showAddressSelectionDialog()
        }

        // Integrasi Room Catatan Tersimpan (LANGKAH 7)
        binding.btnUseSavedNote.setOnClickListener {
            lifecycleScope.launch {
                val db = AppDatabase.getInstance(this@OrderActivity)
                val savedNotes = db.noteDao().getAll()
                if (savedNotes.isEmpty()) {
                    Toast.makeText(this@OrderActivity, "Belum ada catatan tersimpan", Toast.LENGTH_SHORT).show()
                } else {
                    val titles = savedNotes.map { it.title }.toTypedArray()
                    MaterialAlertDialogBuilder(this@OrderActivity)
                        .setTitle("Pilih catatan")
                        .setItems(titles) { dialog, which ->
                            val selectedNote = savedNotes[which]
                            val existing = binding.etNotes.text?.toString() ?: ""
                            val updated = if (existing.isBlank()) selectedNote.content else "$existing\n${selectedNote.content}"
                            binding.etNotes.setText(updated)
                            dialog.dismiss()
                        }
                        .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
                        .show()
                }
            }
        }

        updateWeightUI()

        binding.btnMinus.setOnClickListener {
            if (weight > MIN_WEIGHT) {
                weight--
                updateWeightUI()
            }
        }

        binding.btnPlus.setOnClickListener {
            if (weight < MAX_WEIGHT) {
                weight++
                updateWeightUI()
            }
        }

        binding.etTanggal.setOnClickListener {
            showDatePicker()
        }

        binding.etJam.setOnClickListener {
            showTimePicker()
        }

        binding.btnOrder.setOnClickListener {
            handleOrderSubmit()
        }

        loadUserPrimaryAddress()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }

    private fun setDisplayShowShowHomeEnabledIfPossible() {
        supportActionBar?.setDisplayShowHomeEnabled(true)
        supportActionBar?.setHomeAsUpIndicator(R.drawable.ic_arrow_back)
    }

    private fun updateServiceFromChip(selectedName: String) {
        serviceName = when (selectedName) {
            "Kiloan", "Cuci Kiloan" -> "Cuci Kiloan"
            "Satuan", "Cuci Satuan" -> "Cuci Satuan"
            "Express", "Cuci Express" -> "Cuci Express"
            "Sepatu", "Cuci Sepatu" -> "Cuci Sepatu"
            else -> "Cuci $selectedName"
        }

        pricePerKg = when (serviceName) {
            "Cuci Satuan" -> 25000
            "Cuci Express" -> 12000
            "Cuci Sepatu" -> 30000
            else -> 7000
        }

        estimateDays = when (serviceName) {
            "Cuci Satuan" -> "1-2 hari kerja"
            "Cuci Express" -> "1 hari kerja"
            "Cuci Sepatu" -> "2 hari kerja"
            else -> "2-3 hari kerja"
        }

        binding.tvServiceName.text = serviceName
        binding.tvServiceDetail.text = getString(
            R.string.service_detail_format,
            formatRupiah(pricePerKg),
            quantityUnit(),
            estimateDays
        )

        binding.lblEstimasiBerat.text = when (serviceName) {
            "Cuci Satuan" -> "JUMLAH ITEM"
            "Cuci Sepatu" -> "JUMLAH PASANG"
            else -> getString(R.string.label_estimasi_berat)
        }
        binding.tvWeightTitle.text = when (serviceName) {
            "Cuci Satuan" -> "Jumlah pakaian"
            "Cuci Sepatu" -> "Jumlah sepatu"
            else -> getString(R.string.weight_title)
        }

        updateWeightUI()
    }

    private fun getUserId(): Long {
        val pref = getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        return pref.getLong("user_id", -1L)
    }

    private fun loadUserPrimaryAddress() {
        val userId = getUserId()
        if (userId == -1L) return

        lifecycleScope.launch {
            val result = safeApiCall { SupabaseClient.instance.getAlamat(userIdFilter = "eq.$userId") }
            if (result is ApiResult.Success) {
                userSavedAddresses = result.data
                val primary = userSavedAddresses.find { it.isUtama == true } ?: userSavedAddresses.firstOrNull()
                if (primary != null) {
                    binding.tvAddressTitle.text = primary.label ?: "Alamat Utama"
                    binding.tvAddressDetail.text = primary.alamatLengkap ?: ""
                    selectedAlamatLengkap = primary.alamatLengkap ?: ""
                }
            }
        }
    }

    private fun showAddressSelectionDialog() {
        val userId = getUserId()
        if (userId == -1L) {
            showGuestDialog()
            return
        }

        if (userSavedAddresses.isEmpty()) {
            Toast.makeText(this, "Belum ada alamat tersimpan di Supabase", Toast.LENGTH_SHORT).show()
            return
        }

        val items = userSavedAddresses.map {
            "${it.label ?: "Alamat"} - ${it.alamatLengkap}"
        }.toTypedArray()

        MaterialAlertDialogBuilder(this)
            .setTitle("Pilih Alamat Jemput")
            .setItems(items) { dialog, which ->
                val selected = userSavedAddresses[which]
                binding.tvAddressTitle.text = selected.label ?: "Alamat"
                binding.tvAddressDetail.text = selected.alamatLengkap ?: ""
                selectedAlamatLengkap = selected.alamatLengkap ?: ""
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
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

    private fun showDatePicker() {
        val constraints = CalendarConstraints.Builder()
            .setValidator(DateValidatorPointForward.now())
            .build()

        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Pilih tanggal jemput")
            .setCalendarConstraints(constraints)
            .setSelection(selectedTimestampUtc ?: MaterialDatePicker.todayInUtcMilliseconds())
            .build()

        datePicker.addOnPositiveButtonClickListener { selection ->
            selectedTimestampUtc = selection
            val formatter = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            binding.etTanggal.setText(formatter.format(Date(selection)))
            binding.etTanggal.error = null
        }

        datePicker.show(supportFragmentManager, "DATE_PICKER")
    }

    private fun showTimePicker() {
        val timePicker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(selectedHour ?: 12)
            .setMinute(selectedMinute ?: 0)
            .setTitleText("Pilih jam jemput")
            .build()

        timePicker.addOnPositiveButtonClickListener {
            selectedHour = timePicker.hour
            selectedMinute = timePicker.minute
            val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", timePicker.hour, timePicker.minute)
            binding.etJam.setText(formattedTime)
            binding.etJam.error = null
        }

        timePicker.show(supportFragmentManager, "TIME_PICKER")
    }

    private fun updateWeightUI() {
        binding.tvWeightValue.text = "$weight ${quantityUnit()}"

        binding.btnMinus.isEnabled = weight > MIN_WEIGHT
        binding.btnMinus.alpha = if (weight > MIN_WEIGHT) 1.0f else 0.4f

        binding.btnPlus.isEnabled = weight < MAX_WEIGHT
        binding.btnPlus.alpha = if (weight < MAX_WEIGHT) 1.0f else 0.4f

        val total = weight * pricePerKg
        binding.tvTotalPrice.text = formatRupiah(total)
    }

    private fun quantityUnit(): String = when (serviceName) {
        "Cuci Satuan" -> "item"
        "Cuci Sepatu" -> "pasang"
        else -> "kg"
    }

    private fun handleOrderSubmit() {
        val userId = getUserId()
        if (userId == -1L) {
            showGuestDialog()
            return
        }

        val dateDisplayStr = binding.etTanggal.text?.toString()?.trim() ?: ""
        val timeStr = binding.etJam.text?.toString()?.trim() ?: ""

        if (dateDisplayStr.isEmpty() || timeStr.isEmpty()) {
            if (dateDisplayStr.isEmpty()) binding.etTanggal.error = "Pilih tanggal jemput"
            if (timeStr.isEmpty()) binding.etJam.error = "Pilih jam jemput"
            Toast.makeText(this, "Pilih tanggal dan jam jemput terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedTimestampUtc != null && selectedHour != null && selectedMinute != null) {
            val nowCalendar = Calendar.getInstance()
            val selectedCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = selectedTimestampUtc!!
            }

            val isToday = nowCalendar.get(Calendar.YEAR) == selectedCalendar.get(Calendar.YEAR) &&
                    nowCalendar.get(Calendar.DAY_OF_YEAR) == selectedCalendar.get(Calendar.DAY_OF_YEAR)

            if (isToday) {
                val currentHour = nowCalendar.get(Calendar.HOUR_OF_DAY)
                val currentMinute = nowCalendar.get(Calendar.MINUTE)

                if (selectedHour!! < currentHour || (selectedHour!! == currentHour && selectedMinute!! <= currentMinute)) {
                    MaterialAlertDialogBuilder(this)
                        .setTitle("Peringatan")
                        .setMessage("Jam jemput sudah terlewat")
                        .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                        .show()
                    return
                }
            }
        }

        val sqlDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dateSqlStr = if (selectedTimestampUtc != null) {
            sqlDateFormat.format(Date(selectedTimestampUtc!!))
        } else {
            sqlDateFormat.format(Date())
        }

        val notes = binding.etNotes.text?.toString()?.trim() ?: ""
        val total = (weight * pricePerKg).toLong()

        sendOrderToSupabase(
            userId = userId,
            dateSqlStr = dateSqlStr,
            dateDisplayStr = dateDisplayStr,
            timeStr = timeStr,
            notes = notes,
            total = total,
            retryCount = 0
        )
    }

    private fun sendOrderToSupabase(
        userId: Long,
        dateSqlStr: String,
        dateDisplayStr: String,
        timeStr: String,
        notes: String,
        total: Long,
        retryCount: Int
    ) {
        val randomCode = "#KL-${(1000..9999).random()}"
        val pesananRequest = PesananRequest(
            kode = randomCode,
            userId = userId,
            layanan = serviceName,
            jumlah = weight,
            satuan = quantityUnit(),
            total = total,
            alamat = selectedAlamatLengkap,
            tanggalJemput = dateSqlStr,
            jamJemput = timeStr,
            catatan = notes,
            status = "Menunggu dijemput"
        )

        binding.btnOrder.isEnabled = false
        lifecycleScope.launch {
            val result = safeApiCall { SupabaseClient.instance.createPesanan(pesananRequest) }
            binding.btnOrder.isEnabled = true

            when (result) {
                is ApiResult.Success -> {
                    val createdPesanan = result.data.firstOrNull()
                    val orderDbId = createdPesanan?.id
                    val orderNumber = createdPesanan?.kode ?: randomCode
                    val orderSchedule = "$dateDisplayStr, $timeStr"

                    val orderPrefs = getSharedPreferences("order_pref", MODE_PRIVATE)
                    orderPrefs.edit().apply {
                        putString("last_order_id", orderNumber)
                        putString("last_order_jadwal", orderSchedule)
                        putString("last_order_service", serviceName)
                        putString("last_order_status", "Menunggu dijemput")
                        apply()
                    }

                    sendOrderNotifications(orderNumber, orderSchedule, orderDbId)
                }
                is ApiResult.Error -> {
                    if (result.code == 409 && retryCount < 3) {
                        sendOrderToSupabase(userId, dateSqlStr, dateDisplayStr, timeStr, notes, total, retryCount + 1)
                    } else {
                        MaterialAlertDialogBuilder(this@OrderActivity)
                            .setTitle("Gagal Membuat Pesanan")
                            .setMessage(result.message)
                            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                            .show()
                    }
                }
            }
        }
    }

    private fun sendOrderNotifications(orderNumber: String, orderSchedule: String, orderDbId: Long?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Izin Notifikasi")
                    .setMessage("Aplikasi memerlukan izin notifikasi untuk memberikan pembaruan status pesanan Kilau Laundry.")
                    .setPositiveButton("Izinkan") { _, _ ->
                        requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    .setNegativeButton("Nanti") { _, _ ->
                        finishOrderProcess(orderNumber)
                    }
                    .show()
                return
            }
        }

        triggerNotifications(orderNumber, orderSchedule, orderDbId)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val orderPrefs = getSharedPreferences("order_pref", Context.MODE_PRIVATE)
        val orderNumber = orderPrefs.getString("last_order_id", "") ?: ""
        val orderSchedule = orderPrefs.getString("last_order_jadwal", "") ?: ""

        if (isGranted) {
            triggerNotifications(orderNumber, orderSchedule, null)
        } else {
            finishOrderProcess(orderNumber)
        }
    }

    private fun triggerNotifications(orderNumber: String, orderSchedule: String, orderDbId: Long?) {
        NotificationHelper.showOrderNotification(
            this,
            "Pesanan Diterima",
            "Pesanan $orderNumber berhasil dibuat. Jadwal penjemputan: $orderSchedule",
            notificationId = 1001
        )

        lifecycleScope.launch {
            delay(10000)
            val orderPrefs = getSharedPreferences("order_pref", Context.MODE_PRIVATE)
            orderPrefs.edit().putString("last_order_status", "Sedang diproses").apply()

            if (orderDbId != null) {
                safeApiCall {
                    SupabaseClient.instance.updatePesanan("eq.$orderDbId", mapOf("status" to "Diproses"))
                }
            }

            NotificationHelper.showOrderNotification(
                this@OrderActivity,
                "Pesanan Sedang Diproses",
                "Pesanan $orderNumber sedang dalam proses pencucian.",
                notificationId = 1002
            )
        }

        finishOrderProcess(orderNumber)
    }

    private fun finishOrderProcess(orderNumber: String) {
        Toast.makeText(this, "Pesanan $orderNumber berhasil dibuat!", Toast.LENGTH_LONG).show()
        finish()
    }

    private fun formatRupiah(amount: Int): String {
        val localeID = Locale.Builder().setLanguage("id").setRegion("ID").build()
        val numberFormat = NumberFormat.getCurrencyInstance(localeID)
        numberFormat.maximumFractionDigits = 0
        return numberFormat.format(amount).replace("Rp", "Rp").replace(",00", "")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_WEIGHT, weight)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { onBackPressedDispatcher.onBackPressed(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
