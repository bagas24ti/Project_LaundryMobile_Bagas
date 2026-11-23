package com.example.project_laundry_bagas.data.remote

import com.google.gson.annotations.SerializedName

data class User(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("nama") val nama: String? = null,
    @SerializedName("no_hp") val noHp: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("password") val password: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class UserRequest(
    @SerializedName("nama") val nama: String?,
    @SerializedName("no_hp") val noHp: String?,
    @SerializedName("username") val username: String?,
    @SerializedName("password") val password: String?
)
