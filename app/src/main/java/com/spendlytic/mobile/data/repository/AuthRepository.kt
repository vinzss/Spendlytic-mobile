package com.spendlytic.mobile.data.repository

import android.content.Context
import com.google.gson.Gson
import com.spendlytic.mobile.core.network.ApiResponse
import com.spendlytic.mobile.core.network.SpendlyticApiService
import com.spendlytic.mobile.core.security.CacheCleaner
import com.spendlytic.mobile.core.security.SecureTokenStorage
import com.spendlytic.mobile.data.local.SpendlyticDatabase
import com.spendlytic.mobile.data.remote.dto.*
import com.spendlytic.mobile.domain.model.User
import retrofit2.Response

class AuthRepository(
    private val appContext: Context,
    private val api: SpendlyticApiService,
    private val tokenStorage: SecureTokenStorage,
    private val db: SpendlyticDatabase
) {
    private val gson = Gson()

    fun hasActiveSession(): Boolean = tokenStorage.hasActiveSession()

    suspend fun getCurrentUser(): Result<User> = runCatching {
        val response = api.getMe()
        val body = parseBody(response)
        if (!response.isSuccessful || body?.isSuccess != true || body.data == null) {
            if (response.code() == 401 || response.code() == 403) {
                logout()
            }
            error(body?.errorMessage("Sesi berakhir. Silakan masuk kembali.") ?: "Sesi tidak valid.")
        }
        body.data.toDomain()
    }

    suspend fun login(email: String, password: String, keepSignedIn: Boolean): Result<User> = runCatching {
        val response = api.login(LoginRequest(email.trim(), password))
        val body = parseBody(response)
        if (!response.isSuccessful || body?.isSuccess != true || body.data?.accessToken.isNullOrBlank()) {
            error(body?.errorMessage("Email atau password salah.") ?: "Email atau password salah.")
        }
        val token = body.data!!.accessToken!!
        tokenStorage.saveToken(token, keepSignedIn)

        val user = body.data.user?.toDomain() ?: getCurrentUser().getOrThrow()
        user
    }

    suspend fun completeOAuthLogin(accessToken: String): Result<User> = runCatching {
        require(accessToken.isNotBlank()) { "Token OAuth tidak ditemukan." }
        tokenStorage.saveToken(accessToken, keepSignedIn = true)
        getCurrentUser().getOrElse { ex ->
            tokenStorage.clearToken()
            throw ex
        }
    }

    suspend fun sendOtp(email: String, locale: String): Result<String> = runCatching {
        val response = api.sendOtp(SendOtpRequest(email.trim(), locale))
        val body = parseBody(response)
        if (!response.isSuccessful) {
            error(body?.errorMessage("Gagal mengirim kode OTP.") ?: "Gagal mengirim kode OTP.")
        }
        body?.message ?: "Kode OTP dikirim."
    }

    suspend fun verifyOtp(email: String, otp: String): Result<String> = runCatching {
        val response = api.verifyOtp(VerifyOtpRequest(email.trim(), otp.trim()))
        val body = parseBody(response)
        if (!response.isSuccessful) {
            error(body?.errorMessage("Kode OTP salah atau kedaluwarsa.") ?: "Kode OTP tidak valid.")
        }
        body?.message ?: "OTP terverifikasi."
    }

    suspend fun register(name: String, email: String, password: String): Result<String> = runCatching {
        val response = api.register(RegisterRequest(name.trim(), email.trim(), password))
        val body = parseBody(response)
        if (!response.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Pendaftaran gagal.") ?: "Pendaftaran gagal.")
        }
        body.message ?: "Pendaftaran berhasil."
    }

    suspend fun forgotPassword(email: String, locale: String): Result<String> = runCatching {
        val response = api.forgotPassword(SendOtpRequest(email.trim(), locale))
        val body = parseBody(response)
        if (!response.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Email tidak ditemukan di sistem.") ?: "Email tidak ditemukan.")
        }
        body.message ?: "Kode OTP reset password telah dikirim."
    }

    suspend fun resetPassword(email: String, otp: String, newPassword: String): Result<String> = runCatching {
        val response = api.resetPassword(ResetPasswordRequest(email.trim(), otp.trim(), newPassword))
        val body = parseBody(response)
        if (!response.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal mereset password.") ?: "Gagal mereset password.")
        }
        body.message ?: "Password berhasil direset."
    }

    suspend fun changePassword(oldPassword: String, newPassword: String): Result<String> = runCatching {
        val response = api.changePassword(ChangePasswordRequest(oldPassword, newPassword))
        val body = parseBody(response)
        if (!response.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memperbarui password.") ?: "Gagal memperbarui password.")
        }
        body.message ?: "Password berhasil diperbarui."
    }

    suspend fun logout() {
        tokenStorage.clearToken()
        db.clearAllUserData()
        CacheCleaner.clearAllSensitiveCaches(appContext)
    }

    private fun <T> parseBody(response: Response<ApiResponse<T>>): ApiResponse<T>? {
        response.body()?.let { return it }
        val errStr = response.errorBody()?.string() ?: return null
        return runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson(errStr, ApiResponse::class.java) as ApiResponse<T>
        }.getOrNull()
    }

    private fun UserDto.toDomain(): User = User(
        id = id.orEmpty(),
        name = name.orEmpty().ifBlank { "Spendlytic" },
        email = email.orEmpty(),
        createdAt = createdAt
    )
}
