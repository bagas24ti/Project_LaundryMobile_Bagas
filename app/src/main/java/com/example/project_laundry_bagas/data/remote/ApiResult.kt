package com.example.project_laundry_bagas.data.remote

import retrofit2.Response
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<out T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
}

suspend fun <T> safeApiCall(apiCall: suspend () -> Response<T>): ApiResult<T> {
    return try {
        val response = apiCall()
        val body = response.body()
        if (response.isSuccessful) {
            if (body != null) {
                ApiResult.Success(body)
            } else {
                @Suppress("UNCHECKED_CAST")
                ApiResult.Success(Unit as T)
            }
        } else {
            val code = response.code()
            val message = when (code) {
                404 -> "Layanan database tidak ditemukan (kode 404). Periksa konfigurasi server."
                406 -> "Schema database belum dibuka untuk API (kode 406)."
                401, 403 -> "Akses ditolak (kode $code). Periksa API key."
                409 -> "Data sudah ada (username atau kode duplikat)."
                400 -> "Terjadi kesalahan server (kode 400)."
                else -> "Terjadi kesalahan server (kode $code)."
            }
            ApiResult.Error(message, code)
        }
    } catch (e: IOException) {
        ApiResult.Error("Gagal jaringan (${e.javaClass.simpleName}): ${e.message}")
    } catch (e: Exception) {
        ApiResult.Error("Terjadi kesalahan: ${e.localizedMessage ?: "Unknown error"}")
    }
}
