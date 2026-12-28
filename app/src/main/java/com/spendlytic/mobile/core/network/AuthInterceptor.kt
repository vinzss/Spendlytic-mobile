package com.spendlytic.mobile.core.network

import com.spendlytic.mobile.core.security.SecureTokenStorage
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches the Bearer JWT strictly to requests targeting the trusted Spendlytic API host/port,
 * preventing accidental credential leakage across redirects or third-party destinations.
 */
class AuthInterceptor(
    private val tokenStorage: SecureTokenStorage,
    baseUrl: String
) : Interceptor {

    private val allowedUrl = baseUrl.toHttpUrlOrNull()

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenStorage.getToken()
        val isTrustedDestination = allowedUrl != null &&
            original.url.host.equals(allowedUrl.host, ignoreCase = true) &&
            original.url.port == allowedUrl.port &&
            original.url.scheme.equals(allowedUrl.scheme, ignoreCase = true)

        val request = if (!token.isNullOrBlank() && isTrustedDestination) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}
