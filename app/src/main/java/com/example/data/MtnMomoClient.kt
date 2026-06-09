package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object MtnMomoClient {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private var cachedSandboxService: MtnMomoService? = null
    private var cachedProdService: MtnMomoService? = null

    fun getService(targetEnv: String): MtnMomoService {
        val isSandbox = targetEnv.trim().equals("sandbox", ignoreCase = true)
        if (isSandbox) {
            cachedSandboxService?.let { return it }
            val svc = Retrofit.Builder()
                .baseUrl("https://sandbox.momodeveloper.mtn.com/")
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(MtnMomoService::class.java)
            cachedSandboxService = svc
            return svc
        } else {
            cachedProdService?.let { return it }
            val svc = Retrofit.Builder()
                .baseUrl("https://proxy.momoapi.mtn.com/")
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(MtnMomoService::class.java)
            cachedProdService = svc
            return svc
        }
    }

    val service: MtnMomoService
        get() = getService("sandbox")
}
