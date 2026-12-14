package com.example.project_laundry_bagas.riwayat

data class RiwayatModel(
    val id: String,
    val dbId: Long? = null,
    val layanan: String,
    val jumlah: String,
    val jadwal: String,
    val total: String,
    val status: String,
    val alamat: String? = null,
    val catatan: String? = null,
    val rawTanggal: String? = null,
    val rawJam: String? = null,
    val diterimaAt: String? = null
)
