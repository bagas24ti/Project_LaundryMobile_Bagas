package com.example.project_laundry_bagas.data.remote

import android.util.Log
import com.example.project_laundry_bagas.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object SupabaseClient {

    private fun getBaseUrl(): String {
        var url = BuildConfig.SUPABASE_URL.trim()
        url = url.removeSurrounding("\"").removeSurrounding("'").trim()

        // Jika URL sudah mengandung /rest/v1, hapus bagian /rest/v1 agar tidak terduplikasi
        if (url.endsWith("/rest/v1/") || url.endsWith("/rest/v1")) {
            url = url.substringBefore("/rest/v1")
        }

        url = url.trimEnd('/')
        return "$url/rest/v1/"
    }

    private val okHttpClient by lazy {
        val builder = OkHttpClient.Builder()

        // Interceptor header PostgREST Supabase
        builder.addInterceptor { chain ->
            val original = chain.request()
            val method = original.method.uppercase()
            val requestBuilder = original.newBuilder()

            // Header apikey wajib
            requestBuilder.header("apikey", BuildConfig.SUPABASE_KEY.trim())

            if (method == "GET" || method == "HEAD") {
                requestBuilder.header("Accept-Profile", "mobile")
            } else if (method == "POST" || method == "PATCH" || method == "DELETE") {
                requestBuilder.header("Content-Profile", "mobile")
                requestBuilder.header("Content-Type", "application/json")
            }

            if (method == "POST" || method == "PATCH") {
                requestBuilder.header("Prefer", "return=representation")
            }

            chain.proceed(requestBuilder.build())
        }

        // Custom Logging Interceptor dengan Tag SUPABASE (tanpa mencetak apikey)
        if (BuildConfig.DEBUG) {
            val loggingInterceptor = Interceptor { chain ->
                val request = chain.request()
                val path = request.url.encodedPath + if (request.url.encodedQuery != null) "?${request.url.encodedQuery}" else ""
                Log.d("SUPABASE", "--> ${request.method} $path")

                val response = chain.proceed(request)
                val responseBody = response.body
                val source = responseBody?.source()
                source?.request(Long.MAX_VALUE)
                val buffer = source?.buffer
                val bodyString = buffer?.clone()?.readString(Charsets.UTF_8) ?: ""

                Log.d("SUPABASE", "<-- ${response.code} ${request.method} $path : $bodyString")
                response
            }
            builder.addInterceptor(loggingInterceptor)
        }

        builder.build()
    }

    val instance: SupabaseApi by lazy {
        Retrofit.Builder()
            .baseUrl(getBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApi::class.java)
    }

}
