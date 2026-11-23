package com.example.project_laundry_bagas.data.remote

import com.google.gson.annotations.SerializedName

data class Alamat(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("user_id") val userId: Long? = null,
    @SerializedName("label") val label: String? = null,
    @SerializedName("alamat_lengkap") val alamatLengkap: String? = null,
    @SerializedName("catatan_kurir") val catatanKurir: String? = null,
    @SerializedName("is_utama") val isUtama: Boolean? = false,
    @SerializedName("created_at") val createdAt: String? = null
)

data class AlamatRequest(
    @SerializedName("user_id") val userId: Long?,
    @SerializedName("label") val label: String?,
    @SerializedName("alamat_lengkap") val alamatLengkap: String?,
    @SerializedName("catatan_kurir") val catatanKurir: String?,
    @SerializedName("is_utama") val isUtama: Boolean? = false
)
