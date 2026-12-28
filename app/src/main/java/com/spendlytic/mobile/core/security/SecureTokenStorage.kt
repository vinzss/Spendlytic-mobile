package com.spendlytic.mobile.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.SecureRandom
import java.util.Base64

/**
 * Stores active standalone user session & optional access tokens using Android Keystore-backed
 * AES256_GCM EncryptedSharedPreferences when keepSignedIn is enabled, or strictly in memory
 * otherwise. Never falls back to plaintext prefs.
 * Also tracks single-use OAuth pending state to block unsolicited deep-link login CSRF.
 */
class SecureTokenStorage(context: Context) {
    private val appContext = context.applicationContext
    private val secureRandom = SecureRandom()

    @Volatile
    private var inMemoryToken: String? = null

    @Volatile
    private var pendingOAuthNonce: String? = null

    @Volatile
    private var pendingOAuthExpiresAtMs: Long = 0L

    private val encryptedPrefs: SharedPreferences? by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrNull()
    }

    private val _activeUserIdFlow = MutableStateFlow<String?>(
        encryptedPrefs?.getString(KEY_ACTIVE_USER_ID, null)?.takeIf { it.isNotBlank() }
    )
    val activeUserIdFlow: StateFlow<String?> = _activeUserIdFlow.asStateFlow()

    fun saveActiveUserId(userId: String, keepSignedIn: Boolean) {
        val clean = userId.trim()
        if (clean.isEmpty()) {
            clearToken()
            return
        }
        _activeUserIdFlow.value = clean
        if (keepSignedIn) {
            encryptedPrefs?.edit()?.putString(KEY_ACTIVE_USER_ID, clean)?.apply()
        } else {
            encryptedPrefs?.edit()?.remove(KEY_ACTIVE_USER_ID)?.apply()
        }
    }

    fun getActiveUserId(): String? {
        return _activeUserIdFlow.value?.takeIf { it.isNotBlank() }
            ?: encryptedPrefs?.getString(KEY_ACTIVE_USER_ID, null)?.takeIf { it.isNotBlank() }
    }

    fun saveToken(token: String, keepSignedIn: Boolean) {
        val clean = token.trim()
        if (clean.isEmpty()) {
            clearToken()
            return
        }
        if (keepSignedIn) {
            val prefs = encryptedPrefs
            if (prefs != null) {
                prefs.edit().putString(KEY_ACCESS_TOKEN, clean).apply()
                inMemoryToken = null
            } else {
                // Fail closed: keep in memory only rather than falling back to plaintext storage.
                inMemoryToken = clean
            }
        } else {
            inMemoryToken = clean
            encryptedPrefs?.edit()?.remove(KEY_ACCESS_TOKEN)?.apply()
        }
    }

    fun getToken(): String? {
        val persisted = encryptedPrefs?.getString(KEY_ACCESS_TOKEN, null)
        return persisted?.takeIf { it.isNotBlank() } ?: inMemoryToken?.takeIf { it.isNotBlank() }
    }

    fun clearToken() {
        inMemoryToken = null
        _activeUserIdFlow.value = null
        clearPendingOAuth()
        encryptedPrefs?.edit()?.clear()?.apply()
    }

    fun hasActiveSession(): Boolean = !getActiveUserId().isNullOrBlank() || !getToken().isNullOrBlank()

    fun beginOAuthFlow(): String {
        val bytes = ByteArray(24)
        secureRandom.nextBytes(bytes)
        val nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        pendingOAuthNonce = nonce
        pendingOAuthExpiresAtMs = System.currentTimeMillis() + OAUTH_PENDING_TTL_MS
        return nonce
    }

    fun consumePendingOAuth(): Boolean {
        val valid = pendingOAuthNonce != null && System.currentTimeMillis() <= pendingOAuthExpiresAtMs
        clearPendingOAuth()
        return valid
    }

    private fun clearPendingOAuth() {
        pendingOAuthNonce = null
        pendingOAuthExpiresAtMs = 0L
    }

    companion object {
        private const val PREFS_NAME = "spendlytic_secure_session"
        private const val KEY_ACCESS_TOKEN = "jwt_access_token"
        private const val KEY_ACTIVE_USER_ID = "active_local_user_id"
        private const val OAUTH_PENDING_TTL_MS = 5L * 60L * 1000L // 5 minutes
        private val jwtFormatRegex = Regex("^[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}$")

        fun isPlausibleJwt(token: String?): Boolean {
            if (token.isNullOrBlank() || token.length > 4096) return false
            return jwtFormatRegex.matches(token.trim())
        }
    }
}
