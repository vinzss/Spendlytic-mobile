package com.spendlytic.mobile.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.spendlytic.mobile.core.i18n.LocalAppStrings
import com.spendlytic.mobile.domain.model.User
import com.spendlytic.mobile.ui.theme.ErrorRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    user: User?,
    isDarkTheme: Boolean,
    locale: String,
    onToggleTheme: () -> Unit,
    onToggleLocale: () -> Unit,
    onNavigateChangePassword: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onRequestLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (user != null) {
                Text(user.name, style = MaterialTheme.typography.titleLarge)
                Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            } else {
                Text(strings.settingsPreferences, style = MaterialTheme.typography.titleLarge)
                Text(strings.settingsSubPreferences, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
            }

            SettingsActionRow(
                icon = Icons.Default.Translate,
                title = strings.settingsLanguage,
                trailing = locale.uppercase(),
                onClick = onToggleLocale
            )
            SettingsActionRow(
                icon = if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                title = strings.settingsTheme,
                trailing = if (isDarkTheme) strings.settingsThemeDark else strings.settingsThemeLight,
                onClick = onToggleTheme
            )
            SettingsActionRow(
                icon = Icons.Default.Email,
                title = strings.contactTitle,
                onClick = { onDismiss(); onOpenContact() }
            )
            SettingsActionRow(
                icon = Icons.Default.Policy,
                title = "${strings.privacyTitle} & ${strings.termsTitle}",
                onClick = { onDismiss(); onOpenPrivacy() }
            )

            if (user != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                SettingsActionRow(
                    icon = Icons.Default.Key,
                    title = strings.changePassword,
                    onClick = { onDismiss(); onNavigateChangePassword() }
                )
                SettingsActionRow(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    title = strings.logout,
                    isDestructive = true,
                    onClick = { onDismiss(); onRequestLogout() }
                )
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    trailing: String? = null,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) ErrorRose else MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(icon, contentDescription = null, tint = tint)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDestructive) ErrorRose else MaterialTheme.colorScheme.onSurface
                )
            }
            if (!trailing.isNullOrBlank()) {
                AssistChip(onClick = onClick, label = { Text(trailing) })
            }
        }
    }
}

@Composable
fun SignOutConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ErrorRose) },
        title = { Text(strings.signoutConfirmTitle) },
        text = { Text(strings.signoutConfirmDesc) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = ErrorRose)) {
                Text(strings.logout)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(strings.btnCancel) }
        }
    )
}

@Composable
fun ContactDialog(
    defaultName: String,
    defaultEmail: String,
    onDismiss: () -> Unit,
    onSubmit: (name: String, email: String, description: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(defaultName) }
    var email by remember { mutableStateOf(defaultEmail) }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.contactTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.fullName) }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(strings.email) }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Pesan / Masukan") }, minLines = 3)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name, email, description) },
                enabled = name.isNotBlank() && email.isNotBlank() && description.isNotBlank()
            ) {
                Text(strings.btnSave)
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(strings.btnCancel) } }
    )
}

@Composable
fun PrivacyTermsDialog(onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.privacyTitle} & ${strings.termsTitle}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Spendlytic hanya menggunakan data transaksi Anda untuk menampilkan ringkasan, laporan, dan analisis keuangan pribadi di dalam aplikasi. Token sesi disimpan terenkripsi dengan Android Keystore.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Fitur rekomendasi AI dan OCR struk disediakan sebagai alat bantu pencatatan. Keputusan finansial akhir tetap menjadi tanggung jawab pengguna.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("OK") } }
    )
}
