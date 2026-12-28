package com.spendlytic.mobile.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.spendlytic.mobile.core.i18n.LocalAppStrings
import com.spendlytic.mobile.ui.components.FeedbackBanner
import com.spendlytic.mobile.ui.components.OtpInputField
import com.spendlytic.mobile.ui.components.PasswordRuleChecklist
import com.spendlytic.mobile.ui.components.SpendlyticCard
import com.spendlytic.mobile.ui.viewmodel.AuthUiState

@Composable
fun ForgotPasswordScreen(
    uiState: AuthUiState,
    onSendOtp: (email: String, locale: String) -> Unit,
    onVerifyOtp: (email: String, otp: String) -> Unit,
    onResetPassword: (email: String, otp: String, newPassword: String, confirmPassword: String, onDone: () -> Unit) -> Unit,
    onBackToLogin: () -> Unit,
    onClearMessages: () -> Unit
) {
    val strings = LocalAppStrings.current
    var email by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBackToLogin, contentPadding = PaddingValues(0.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.btnBack)
        }

        Text(strings.resetPassword, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

        if (!uiState.errorMessage.isNullOrBlank()) {
            FeedbackBanner(message = uiState.errorMessage, isError = true, onDismiss = onClearMessages)
        }
        if (!uiState.successMessage.isNullOrBlank()) {
            FeedbackBanner(message = uiState.successMessage, isError = false, onDismiss = onClearMessages)
        }

        SpendlyticCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (!uiState.otpVerified) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; onClearMessages() },
                        label = { Text(strings.email) },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        enabled = !uiState.otpSent,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!uiState.otpSent) {
                        Button(
                            onClick = { onSendOtp(email, strings.locale) },
                            enabled = !uiState.isLoading && email.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (uiState.isLoading) strings.loading else strings.sendOtp)
                        }
                    } else {
                        OtpInputField(otp = otp, onOtpChange = { otp = it; onClearMessages() }, enabled = !uiState.isLoading)

                        Button(
                            onClick = { onVerifyOtp(email, otp) },
                            enabled = !uiState.isLoading && otp.length == 6,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (uiState.isLoading) strings.loading else strings.verifyOtp)
                        }

                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (uiState.otpCountdownSeconds > 0) {
                                Text("${strings.resendOtp} (${uiState.otpCountdownSeconds}s)", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                TextButton(onClick = { onSendOtp(email, strings.locale) }) { Text(strings.resendOtp) }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it; onClearMessages() },
                        label = { Text(strings.newPassword) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    PasswordRuleChecklist(password = newPassword)

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; onClearMessages() },
                        label = { Text(strings.confirmPassword) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onResetPassword(email, otp, newPassword, confirmPassword, onBackToLogin) },
                        enabled = !uiState.isLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (uiState.isLoading) strings.loading else strings.resetPassword)
                    }
                }
            }
        }
    }
}
