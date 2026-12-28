package com.spendlytic.mobile.ui.screens.savings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spendlytic.mobile.core.i18n.LocalAppStrings
import com.spendlytic.mobile.core.util.CurrencyFormatter
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.domain.model.SavingGoal
import com.spendlytic.mobile.ui.components.*
import com.spendlytic.mobile.ui.theme.ErrorRose
import com.spendlytic.mobile.ui.theme.SafeEmerald
import com.spendlytic.mobile.ui.viewmodel.SavingsUiState

@Composable
fun SavingsScreen(
    uiState: SavingsUiState,
    onFilterChange: (String, String) -> Unit,
    onAddGoal: (title: String, target: Long, current: Long, deadline: String?, note: String, onDone: () -> Unit) -> Unit,
    onUpdateGoal: (SavingGoal, onDone: () -> Unit) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var newTitle by remember { mutableStateOf("") }
    var newTarget by remember { mutableStateOf("") }
    var newCurrent by remember { mutableStateOf("") }
    var newDeadline by remember { mutableStateOf(DateUtils.todayIso()) }
    var newNote by remember { mutableStateOf("") }

    var editTarget by remember { mutableStateOf<SavingGoal?>(null) }
    var deleteTarget by remember { mutableStateOf<SavingGoal?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text(strings.savingsTitle, style = MaterialTheme.typography.headlineMedium) }

        if (!uiState.statusMessage.isNullOrBlank()) {
            item { FeedbackBanner(uiState.statusMessage, isError = false) }
        }

        item {
            MonthYearFilterRow(
                selectedMonth = uiState.filterMonth,
                selectedYear = uiState.filterYear,
                availableYears = uiState.availableYears,
                onFilterChange = onFilterChange
            )
        }

        // 4 Summary Metrics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        title = strings.savingsTotalTarget,
                        value = CurrencyFormatter.formatRupiah(uiState.summary.totalTarget),
                        icon = Icons.Default.Flag,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = strings.savingsTotalSaved,
                        value = CurrencyFormatter.formatRupiah(uiState.summary.totalSaved),
                        icon = Icons.Default.Savings,
                        accentColor = SafeEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        title = strings.savingsRemaining,
                        value = CurrencyFormatter.formatRupiah(uiState.summary.remaining),
                        icon = Icons.Default.HourglassBottom,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = strings.savingsProgress,
                        value = "${String.format("%.1f", uiState.summary.progressPercentage)}%",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = SafeEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Add New Saving Goal Card
        item {
            SpendlyticCard {
                Text(strings.savingsAddGoal, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Nama Goal (mis. Dana Darurat / Laptop)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = CurrencyFormatter.formatInputDigits(newTarget).second,
                        onValueChange = { newTarget = CurrencyFormatter.onlyDigits(it) },
                        label = { Text("Target (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = CurrencyFormatter.formatInputDigits(newCurrent).second,
                        onValueChange = { newCurrent = CurrencyFormatter.onlyDigits(it) },
                        label = { Text("Terkumpul (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newDeadline,
                    onValueChange = { newDeadline = it },
                    label = { Text("Tanggal Target (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newNote,
                    onValueChange = { newNote = it },
                    label = { Text("Catatan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onAddGoal(
                            newTitle,
                            newTarget.toLongOrNull() ?: 0L,
                            newCurrent.toLongOrNull() ?: 0L,
                            newDeadline,
                            newNote
                        ) {
                            newTitle = ""
                            newTarget = ""
                            newCurrent = ""
                            newNote = ""
                        }
                    },
                    enabled = !uiState.isSaving && newTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.isSaving) strings.loading else strings.btnSave)
                }
            }
        }

        // Goals List
        item { Text("Daftar Saving Goals (${uiState.filteredGoals.size})", style = MaterialTheme.typography.titleLarge) }

        if (uiState.filteredGoals.isEmpty()) {
            item { EmptyStateBox(strings.emptySavings) }
        } else {
            items(uiState.filteredGoals, key = { it.id }) { goal ->
                val progress = goal.progressPercentage().coerceIn(0.0, 100.0)
                SpendlyticCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                DateUtils.formatDisplayDate(goal.deadline, strings.locale),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (goal.note.isNotBlank()) {
                                Text(goal.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row {
                            IconButton(onClick = { editTarget = goal }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = strings.btnEdit, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deleteTarget = goal }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = strings.btnDelete, tint = ErrorRose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "${CurrencyFormatter.formatRupiah(goal.currentAmount)} / ${CurrencyFormatter.formatRupiah(goal.targetAmount)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            "${String.format("%.1f", progress)}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (progress / 100.0).toFloat() },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                    )
                }
            }
        }
    }

    // Edit Dialog
    editTarget?.let { target ->
        var title by remember(target) { mutableStateOf(target.title) }
        var targetAmt by remember(target) { mutableStateOf(target.targetAmount.toString()) }
        var currentAmt by remember(target) { mutableStateOf(target.currentAmount.toString()) }
        var deadline by remember(target) { mutableStateOf(target.deadline.orEmpty()) }
        var note by remember(target) { mutableStateOf(target.note) }

        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("${strings.btnEdit} Saving Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama Goal") }, singleLine = true)
                    OutlinedTextField(
                        value = CurrencyFormatter.formatInputDigits(targetAmt).second,
                        onValueChange = { targetAmt = CurrencyFormatter.onlyDigits(it) },
                        label = { Text("Target (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = CurrencyFormatter.formatInputDigits(currentAmt).second,
                        onValueChange = { currentAmt = CurrencyFormatter.onlyDigits(it) },
                        label = { Text("Terkumpul (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Tanggal Target") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateGoal(
                        target.copy(
                            title = title,
                            targetAmount = targetAmt.toLongOrNull() ?: 0L,
                            currentAmount = currentAmt.toLongOrNull() ?: 0L,
                            deadline = deadline.takeIf { it.isNotBlank() },
                            note = note
                        )
                    ) { editTarget = null }
                }) { Text(strings.btnSave) }
            },
            dismissButton = { OutlinedButton(onClick = { editTarget = null }) { Text(strings.btnCancel) } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus saving goal?",
            description = "Saving goal \"${target.title}\" akan dihapus permanen.",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDeleteGoal(target.id)
                deleteTarget = null
            }
        )
    }
}
