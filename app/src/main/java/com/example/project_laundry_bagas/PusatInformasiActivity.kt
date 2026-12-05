package com.example.project_laundry_bagas

import android.os.Bundle
import android.view.MenuItem
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.SimpleAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.project_laundry_bagas.databinding.ActivityPusatInformasiBinding
import com.example.project_laundry_bagas.pesan.MessageAdapter
import com.example.project_laundry_bagas.pesan.MessageModel

class PusatInformasiActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPusatInformasiBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityPusatInformasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Pusat Informasi"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.listViewItems.emptyView = binding.tvKosong

        // Single Selection Listener pada ChipGroup
        binding.chipGroupInfo.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            when (checkedId) {
                R.id.chipArea -> setupAreaLayananMode()
                R.id.chipFaq -> setupTanyaJawabMode()
                R.id.chipPesan -> setupPesanMode()
            }
        }

        // Mode Awal
        setupAreaLayananMode()
    }

    // Mode 1: ArrayAdapter (Area Layanan)
    private fun setupAreaLayananMode() {
        val areaList = listOf(
            "Tampan", "Payung Sekaki", "Bukit Raya", "Marpoyan Damai",
            "Tenayan Raya", "Lima Puluh", "Sail", "Pekanbaru Kota",
            "Sukajadi", "Senapelan", "Rumbai", "Rumbai Pesisir"
        )

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, areaList)
        binding.listViewItems.adapter = adapter
        binding.listViewItems.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val item = areaList[position]
            Toast.makeText(this, "Kamu memilih: $item", Toast.LENGTH_SHORT).show()
        }
    }

    // Mode 2: SimpleAdapter (Tanya Jawab)
    private fun setupTanyaJawabMode() {
        val faqList = listOf(
            mapOf("title" to "Berapa lama pengerjaan laundry?", "desc" to "Layanan Kiloan 2-3 hari, Express 6 jam, dan Satuan 1-2 hari."),
            mapOf("title" to "Apakah bisa bayar COD?", "desc" to "Bisa, pembayaran tunai dapat diberikan langsung kepada kurir saat penjemputan/pengantaran."),
            mapOf("title" to "Bagaimana cara membatalkan pesanan?", "desc" to "Pesanan dapat dibatalkan di tab Riwayat sebelum status berubah menjadi Diproses."),
            mapOf("title" to "Berapa jangkauan area antar-jemput?", "desc" to "Melayani seluruh area kota Pekanbaru tanpa biaya tambahan antar-jemput."),
            mapOf("title" to "Pukul berapa jam operasional penjemputan?", "desc" to "Kurir beroperasi setiap hari Senin-Minggu pukul 08:00 hingga 18:00 WIB."),
            mapOf("title" to "Bagaimana cara memakai kode promo?", "desc" to "Masukkan kode promo KILAU20 pada saat konfirmasi pemesanan di Beranda.")
        )

        val adapter = SimpleAdapter(
            this,
            faqList,
            android.R.layout.simple_list_item_2,
            arrayOf("title", "desc"),
            intArrayOf(android.R.id.text1, android.R.id.text2)
        )
        binding.listViewItems.adapter = adapter
        binding.listViewItems.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val item = faqList[position]
            Toast.makeText(this, "Kamu memilih: ${item["title"]} (${item["desc"]})", Toast.LENGTH_SHORT).show()
        }
    }

    // Mode 3: CustomAdapter dengan Glide (Pesan)
    private fun setupPesanMode() {
        val messageList = listOf(
            MessageModel("Kurir Andi", "Cucian Anda sudah berada dalam perjalanan pengantaran.", "https://avatar.iran.liara.run/public/1"),
            MessageModel("Admin Kilau", "Terima kasih telah berlangganan di Kilau Laundry!", "https://avatar.iran.liara.run/public/2"),
            MessageModel("Kurir Budi", "Halo Kak, saya sudah di depan rumah untuk penjemputan.", "https://avatar.iran.liara.run/public/3"),
            MessageModel("Promo Kilau", "Dapatkan diskon 20% khusus minggu ini dengan kode KILAU20.", "https://avatar.iran.liara.run/public/4"),
            MessageModel("Customer Care", "Bagaimana kualitas pencucian baju jas Anda?", "https://avatar.iran.liara.run/public/5"),
            MessageModel("Outlet Pekanbaru", "Layanan Express 6 Jam siap melayani cucian darurat Anda.", "https://avatar.iran.liara.run/public/6")
        )

        val adapter = MessageAdapter(this, messageList)
        binding.listViewItems.adapter = adapter
        binding.listViewItems.onItemClickListener = null
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { onBackPressedDispatcher.onBackPressed(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
