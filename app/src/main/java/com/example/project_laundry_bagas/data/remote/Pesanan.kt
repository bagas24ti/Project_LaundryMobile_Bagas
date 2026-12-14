package com.example.project_laundry_bagas.data.remote

import com.google.gson.annotations.SerializedName

data class Pesanan(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("kode") val kode: String? = null,
    @SerializedName("user_id") val userId: Long? = null,
    @SerializedName("layanan") val layanan: String? = null,
    @SerializedName("jumlah") val jumlah: Int? = null,
    @SerializedName("satuan") val satuan: String? = null,
    @SerializedName("total") val total: Long? = null,
    @SerializedName("alamat") val alamat: String? = null,
    @SerializedName("tanggal_jemput") val tanggalJemput: String? = null,
    @SerializedName("jam_jemput") val jamJemput: String? = null,
    @SerializedName("catatan") val catatan: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("diterima_at") val diterimaAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class PesananRequest(
    @SerializedName("kode") val kode: String?,
    @SerializedName("user_id") val userId: Long?,
    @SerializedName("layanan") val layanan: String?,
    @SerializedName("jumlah") val jumlah: Int?,
    @SerializedName("satuan") val satuan: String?,
    @SerializedName("total") val total: Long?,
    @SerializedName("alamat") val alamat: String?,
    @SerializedName("tanggal_jemput") val tanggalJemput: String?,
    @SerializedName("jam_jemput") val jamJemput: String?,
    @SerializedName("catatan") val catatan: String?,
    @SerializedName("status") val status: String? = "Menunggu dijemput"
)
