package com.spendlytic.mobile.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendlytic.mobile.core.util.PasswordValidator
import com.spendlytic.mobile.data.repository.AuthRepository
import com.spendlytic.mobile.data.repository.FinanceRepository
import com.spendlytic.mobile.domain.model.User
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val initializing: Boolean = true,
    val user: User? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val otpSent: Boolean = false,
    val otpVerified: Boolean = false,
    val otpCountdownSeconds: Int = 0
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val financeRepository: FinanceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        bootstrapSession()
    }

    private fun bootstrapSession() {
        viewModelScope.launch {
            if (!authRepository.hasActiveSession()) {
                _uiState.update { it.copy(initializing = false, user = null) }
                return@launch
            }
            val result = authRepository.getCurrentUser()
            _uiState.update {
                it.copy(
                    initializing = false,
                    user = result.getOrNull()
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun resetOtpFlow() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                otpSent = false,
                otpVerified = false,
                otpCountdownSeconds = 0,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun login(email: String, password: String, keepSignedIn: Boolean) {
        if (!PasswordValidator.isValidEmail(email) || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Masukkan email valid dan kata sandi Anda.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            authRepository.login(email, password, keepSignedIn)
                .onSuccess { user ->
                    _uiState.update { it.copy(isLoading = false, user = user) }
                }
                .onFailure { ex ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = ex.message) }
                }
        }
    }

    fun loginDemo() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            authRepository.loginDemoAccount(financeRepository)
                .onSuccess { user ->
                    _uiState.update { it.copy(isLoading = false, user = user) }
                }
                .onFailure { ex ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = ex.message) }
                }
        }
    }

    fun handleOAuthCallback(accessToken: String?, error: String?) {
        if (!error.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = error) }
            return
        }
        if (accessToken.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Token login sosial tidak ditemukan.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.completeOAuthLogin(accessToken)
                .onSuccess { user ->
                    _uiState.update { it.copy(isLoading = false, user = user) }
                }
                .onFailure { ex ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = ex.message) }
                }
        }
    }

    fun sendRegisterOtp(email: String, locale: String) {
        if (!PasswordValidator.isValidEmail(email)) {
            _uiState.update { it.copy(errorMessage = "Format email tidak valid.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.sendOtp(email, locale)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, otpSent = true, successMessage = msg) }
                    startOtpCountdown()
                }
                .onFailure { ex ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = ex.message) }
                }
        }
    }

    fun sendForgotPasswordOtp(email: String, locale: String) {
        if (!PasswordValidator.isValidEmail(email)) {
            _uiState.update { it.copy(errorMessage = "Format email tidak valid.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.forgotPassword(email, locale)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, otpSent = true, successMessage = msg) }
                    startOtpCountdown()
                }
                .onFailure { ex ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = ex.message) }
                }
        }
    }

    fun verifyOtp(email: String, otp: String) {
        if (otp.length < 6) {
            _uiState.update { it.copy(errorMessage = "Masukkan 6 digit kode OTP.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.verifyOtp(email, otp)
                .onSuccess {
                    timerJob?.cancel()
                    _uiState.update { it.copy(isLoading = false, otpVerified = true, errorMessage = null) }
                }
                .onFailure { ex ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = ex.message) }
                }
        }
    }

    fun register(name: String, email: String, password: String, confirmPassword: String, onSuccess: () -> Unit) {
        when {
            name.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Nama lengkap tidak boleh kosong.") }
                return
            }
            !PasswordValidator.validate(password).isValid -> {
                _uiState.update { it.copy(errorMessage = "Password minimal 8 karakter dengan huruf, angka, dan karakter spesial.") }
                return
            }
            password != confirmPassword -> {
                _uiState.update { it.copy(errorMessage = "Konfirmasi password tidak cocok.") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.register(name, email, password)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, successMessage = msg) }
                    resetOtpFlow()
                    onSuccess()
                }
                .onFailure { ex ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = ex.message) }
                }
        }
    }

    fun resetPassword(email: String, otp: String, newPassword: String, confirmPassword: String, onSuccess: () -> Unit) {
        when {
            !PasswordValidator.validate(newPassword).isValid -> {
                _uiState.update { it.copy(errorMessage = "Password minimal 8 karakter dengan huruf, angka, dan karakter spesial.") }
                return
            }
            newPassword != confirmPassword -> {
                _uiState.update { it.copy(errorMessage = "Konfirmasi password tidak cocok.") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.resetPassword(email, otp, newPassword)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, successMessage = msg) }
                    resetOtpFlow()
                    onSuccess()
                }
                .onFailure { ex ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = ex.message) }
                }
        }
    }

    fun changePassword(oldPassword: String, newPassword: String, confirmPassword: String, onSuccess: () -> Unit) {
        when {
            oldPassword.isBlank() || newPassword.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Lengkapi seluruh field password.") }
                return
            }
            !PasswordValidator.validate(newPassword).isValid -> {
                _uiState.update { it.copy(errorMessage = "Password baru belum memenuhi syarat keamanan.") }
                return
            }
            newPassword != confirmPassword -> {
                _uiState.update { it.copy(errorMessage = "Konfirmasi password tidak cocok.") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            authRepository.changePassword(oldPassword, newPassword)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, successMessage = msg) }
                    onSuccess()
                }
                .onFailure { ex ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = ex.message) }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            resetOtpFlow()
            _uiState.update { it.copy(user = null, errorMessage = null, successMessage = null) }
        }
    }

    private fun startOtpCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            for (sec in 120 downTo 0) {
                _uiState.update { it.copy(otpCountdownSeconds = sec) }
                if (sec > 0) delay(1000L)
            }
        }
    }
}
