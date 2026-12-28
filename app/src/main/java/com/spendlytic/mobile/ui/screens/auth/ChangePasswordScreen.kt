package com.spendlytic.mobile.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.spendlytic.mobile.core.i18n.LocalAppStrings
import com.spendlytic.mobile.ui.components.FeedbackBanner
import com.spendlytic.mobile.ui.components.PasswordRuleChecklist
import com.spendlytic.mobile.ui.components.SpendlyticCard
import com.spendlytic.mobile.ui.viewmodel.AuthUiState

@Composable
fun ChangePasswordScreen(
    uiState: AuthUiState,
    onSubmit: (oldPass: String, newPass: String, confirmPass: String, onDone: () -> Unit) -> Unit,
    onNavigateBack: () -> Unit,
    onClearMessages: () -> Unit
) {
    val strings = LocalAppStrings.current
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onNavigateBack, contentPadding = PaddingValues(0.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.btnBack)
        }

        Text(strings.changePassword, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

        if (!uiState.errorMessage.isNullOrBlank()) {
            FeedbackBanner(message = uiState.errorMessage, isError = true, onDismiss = onClearMessages)
        }
        if (!uiState.successMessage.isNullOrBlank()) {
            FeedbackBanner(message = uiState.successMessage, isError = false, onDismiss = onClearMessages)
        }

        SpendlyticCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = oldPass,
                    onValueChange = { oldPass = it; onClearMessages() },
                    label = { Text(strings.oldPassword) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; onClearMessages() },
                    label = { Text(strings.newPassword) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                PasswordRuleChecklist(password = newPass)

                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; onClearMessages() },
                    label = { Text(strings.confirmPassword) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSubmit(oldPass, newPass, confirmPass, onNavigateBack) },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (uiState.isLoading) strings.loading else strings.btnSave)
                }
            }
        }
    }
}
