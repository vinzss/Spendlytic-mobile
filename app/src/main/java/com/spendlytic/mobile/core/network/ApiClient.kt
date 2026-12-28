package com.spendlytic.mobile.core.network

import com.spendlytic.mobile.BuildConfig
import com.spendlytic.mobile.core.security.SecureTokenStorage
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    fun create(tokenStorage: SecureTokenStorage, baseUrl: String = BuildConfig.API_BASE_URL): SpendlyticApiService {
        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS) // OCR & AI inference may take longer
            .writeTimeout(45, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(AuthInterceptor(tokenStorage, baseUrl))

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                // Never log BODY so passwords, OTPs, and financial payloads stay out of Logcat
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("Authorization")
                redactHeader("Cookie")
            }
            builder.addInterceptor(logging)
        }

        val normalizedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalizedBase)
            .client(builder.build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpendlyticApiService::class.java)
    }
}
