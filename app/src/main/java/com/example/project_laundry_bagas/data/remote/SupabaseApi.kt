package com.example.project_laundry_bagas.data.remote

import retrofit2.Response
import retrofit2.http.*

interface SupabaseApi {

    // Users
    @GET("users")
    suspend fun getUsers(
        @Query("username") usernameFilter: String? = null,
        @Query("password") passwordFilter: String? = null,
        @Query("select") select: String? = null
    ): Response<List<User>>

    @POST("users")
    suspend fun createUser(
        @Body user: UserRequest
    ): Response<List<User>>

    // Alamat
    @GET("alamat")
    suspend fun getAlamat(
        @Query("user_id") userIdFilter: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<Alamat>>

    @POST("alamat")
    suspend fun createAlamat(
        @Body alamat: AlamatRequest
    ): Response<List<Alamat>>

    @PATCH("alamat")
    suspend fun updateAlamat(
        @Query("id") idFilter: String,
        @Body alamat: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Alamat>>

    @DELETE("alamat")
    suspend fun deleteAlamat(
        @Query("id") idFilter: String
    ): Response<Unit>

    // Pesanan (Mendukung filter user_id dan kode pesanan untuk Scan QR)
    @GET("pesanan")
    suspend fun getPesanan(
        @Query("user_id") userIdFilter: String? = null,
        @Query("kode") kodeFilter: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<Pesanan>>

    @POST("pesanan")
    suspend fun createPesanan(
        @Body pesanan: PesananRequest
    ): Response<List<Pesanan>>

    @PATCH("pesanan")
    suspend fun updatePesanan(
        @Query("id") idFilter: String,
        @Body pesanan: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Pesanan>>

    @DELETE("pesanan")
    suspend fun deletePesanan(
        @Query("id") idFilter: String
    ): Response<Unit>
}
