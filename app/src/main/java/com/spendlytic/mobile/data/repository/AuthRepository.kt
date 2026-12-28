package com.spendlytic.mobile.data.repository

import android.content.Context
import com.spendlytic.mobile.core.security.CacheCleaner
import com.spendlytic.mobile.core.security.LocalPasswordHasher
import com.spendlytic.mobile.core.security.SecureTokenStorage
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.data.local.LocalUserEntity
import com.spendlytic.mobile.data.local.SpendlyticDatabase
import com.spendlytic.mobile.domain.model.User
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * 100% Standalone local authentication repository.
 * Passwords are stored exclusively as salted PBKDF2-HMAC-SHA256 hashes inside Room,
 * sessions are persisted in Android Keystore-backed EncryptedSharedPreferences,
 * and OTP codes are generated with SecureRandom with a 2-minute TTL and 5-attempt cap.
 */
class AuthRepository(
    private val appContext: Context,
    private val tokenStorage: SecureTokenStorage,
    private val db: SpendlyticDatabase
) {
    private data class PendingOtp(
        val code: String,
        val expiresAtMs: Long,
        val attempts: Int = 0,
        val verified: Boolean = false
    )

    private val secureRandom = SecureRandom()
    private val pendingOtps = ConcurrentHashMap<String, PendingOtp>()

    fun hasActiveSession(): Boolean = tokenStorage.hasActiveSession()

    suspend fun getCurrentUser(): Result<User> = runCatching {
        val userId = tokenStorage.getActiveUserId()
            ?: error("Sesi tidak ditemukan. Silakan masuk kembali.")
        val entity = db.userDao().findById(userId)
        if (entity == null) {
            logout()
            error("Akun tidak ditemukan di perangkat. Silakan masuk kembali.")
        }
        entity.toDomain()
    }

    suspend fun login(email: String, password: String, keepSignedIn: Boolean): Result<User> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val entity = db.userDao().findByEmail(cleanEmail)
            ?: error("Email atau kata sandi salah.")
        if (!LocalPasswordHasher.verify(password, entity.passwordHash)) {
            error("Email atau kata sandi salah.")
        }
        tokenStorage.saveActiveUserId(entity.id, keepSignedIn)
        entity.toDomain()
    }

    suspend fun loginDemoAccount(financeRepository: FinanceRepository): Result<User> = runCatching {
        val existing = db.userDao().findById(DEMO_USER_ID)
        val userEntity = if (existing != null) {
            existing
        } else {
            val randomSecret = "Demo!${UUID.randomUUID()}"
            val created = LocalUserEntity(
                id = DEMO_USER_ID,
                name = "Mahasiswa Demo",
                email = DEMO_EMAIL,
                passwordHash = LocalPasswordHasher.hash(randomSecret),
                createdAt = DateUtils.todayIso()
            )
            db.userDao().insert(created)
            created
        }
        tokenStorage.saveActiveUserId(userEntity.id, keepSignedIn = true)
        financeRepository.seedDemoDataIfEmpty(userEntity.id)
        userEntity.toDomain()
    }

    suspend fun completeOAuthLogin(accessToken: String): Result<User> = runCatching {
        require(accessToken.isNotBlank()) { "Token OAuth tidak ditemukan." }
        error("Mode standalone aktif. Gunakan Mode Demo atau akun email lokal.")
    }

    suspend fun sendOtp(email: String, locale: String): Result<String> = runCatching {
        val cleanEmail = email.trim().lowercase()
        if (db.userDao().findByEmail(cleanEmail) != null) {
            error(
                if (locale == "en") "Email is already registered. Please sign in."
                else "Email sudah terdaftar di perangkat ini. Silakan masuk."
            )
        }
        val code = generateOtpCode()
        pendingOtps[cleanEmail] = PendingOtp(
            code = code,
            expiresAtMs = System.currentTimeMillis() + OTP_TTL_MS
        )
        if (locale == "en") {
            "Offline verification OTP: $code (valid for 2 minutes)"
        } else {
            "Kode OTP lokal (Mode Offline): $code — berlaku 2 menit"
        }
    }

    suspend fun verifyOtp(email: String, otp: String): Result<String> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val entry = pendingOtps[cleanEmail]
            ?: error("Kode OTP belum dikirim atau sudah kedaluwarsa.")
        if (System.currentTimeMillis() > entry.expiresAtMs) {
            pendingOtps.remove(cleanEmail)
            error("Kode OTP sudah kedaluwarsa. Silakan kirim ulang kode.")
        }
        if (entry.attempts >= MAX_OTP_ATTEMPTS) {
            pendingOtps.remove(cleanEmail)
            error("Terlalu banyak percobaan OTP gagal. Kirim ulang kode baru.")
        }
        val expected = entry.code.toByteArray(Charsets.UTF_8)
        val actual = otp.trim().toByteArray(Charsets.UTF_8)
        if (!MessageDigest.isEqual(expected, actual)) {
            pendingOtps[cleanEmail] = entry.copy(attempts = entry.attempts + 1)
            error("Kode OTP tidak sesuai.")
        }
        pendingOtps[cleanEmail] = entry.copy(verified = true)
        "OTP terverifikasi."
    }

    suspend fun register(name: String, email: String, password: String): Result<String> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val cleanName = name.trim()
        val otpEntry = pendingOtps[cleanEmail]
        if (otpEntry == null || !otpEntry.verified || System.currentTimeMillis() > otpEntry.expiresAtMs) {
            error("Verifikasi OTP diperlukan sebelum membuat akun.")
        }
        if (db.userDao().findByEmail(cleanEmail) != null) {
            error("Email sudah terdaftar.")
        }
        val user = LocalUserEntity(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            email = cleanEmail,
            passwordHash = LocalPasswordHasher.hash(password),
            createdAt = DateUtils.todayIso()
        )
        db.userDao().insert(user)
        pendingOtps.remove(cleanEmail)
        "Akun berhasil dibuat! Silakan masuk dengan email & kata sandi Anda."
    }

    suspend fun forgotPassword(email: String, locale: String): Result<String> = runCatching {
        val cleanEmail = email.trim().lowercase()
        if (db.userDao().findByEmail(cleanEmail) == null) {
            error(
                if (locale == "en") "No local account found for this email."
                else "Email tidak ditemukan di perangkat ini."
            )
        }
        val code = generateOtpCode()
        pendingOtps[cleanEmail] = PendingOtp(
            code = code,
            expiresAtMs = System.currentTimeMillis() + OTP_TTL_MS
        )
        if (locale == "en") {
            "Offline reset OTP: $code (valid for 2 minutes)"
        } else {
            "Kode OTP reset lokal (Mode Offline): $code — berlaku 2 menit"
        }
    }

    suspend fun resetPassword(email: String, otp: String, newPassword: String): Result<String> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val entry = pendingOtps[cleanEmail]
            ?: error("Sesi verifikasi OTP tidak ditemukan atau sudah kedaluwarsa.")
        val otpMatches = MessageDigest.isEqual(
            entry.code.toByteArray(Charsets.UTF_8),
            otp.trim().toByteArray(Charsets.UTF_8)
        )
        if (!entry.verified || !otpMatches || System.currentTimeMillis() > entry.expiresAtMs) {
            error("OTP belum terverifikasi atau sudah kedaluwarsa.")
        }
        val hash = LocalPasswordHasher.hash(newPassword)
        db.userDao().updatePasswordByEmail(cleanEmail, hash)
        pendingOtps.remove(cleanEmail)
        "Kata sandi berhasil diperbarui. Silakan masuk kembali."
    }

    suspend fun changePassword(oldPassword: String, newPassword: String): Result<String> = runCatching {
        val userId = tokenStorage.getActiveUserId()
            ?: error("Sesi tidak aktif.")
        val entity = db.userDao().findById(userId)
            ?: error("Akun tidak ditemukan.")
        if (!LocalPasswordHasher.verify(oldPassword, entity.passwordHash)) {
            error("Password lama tidak sesuai.")
        }
        val newHash = LocalPasswordHasher.hash(newPassword)
        db.userDao().updatePasswordById(userId, newHash)
        "Password berhasil diperbarui."
    }

    fun logout() {
        tokenStorage.clearToken()
        CacheCleaner.clearAllSensitiveCaches(appContext)
    }

    private fun generateOtpCode(): String = String.format("%06d", secureRandom.nextInt(1_000_000))

    companion object {
        const val DEMO_USER_ID = "user-demo-mahasiswa"
        const val DEMO_EMAIL = "demo@spendlytic.app"
        private const val OTP_TTL_MS = 2L * 60L * 1000L // 2 minutes
        private const val MAX_OTP_ATTEMPTS = 5
    }
}
