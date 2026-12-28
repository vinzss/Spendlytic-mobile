package com.spendlytic.mobile.ui.screens.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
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
import com.spendlytic.mobile.domain.model.Budget
import com.spendlytic.mobile.domain.model.BudgetStatus
import com.spendlytic.mobile.domain.model.ExpenseCategory
import com.spendlytic.mobile.ui.components.*
import com.spendlytic.mobile.ui.theme.*
import com.spendlytic.mobile.ui.viewmodel.BudgetUiState

@Composable
fun BudgetScreen(
    uiState: BudgetUiState,
    onFilterChange: (String, String) -> Unit,
    onSaveBudget: (ExpenseCategory, String, String, Long, Long, String) -> Unit,
    onDeleteBudget: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var deleteTarget by remember { mutableStateOf<Budget?>(null) }

    val activeMonth = uiState.filterMonth.ifBlank { DateUtils.currentMonthPadded() }
    val activeYear = uiState.filterYear.ifBlank { DateUtils.currentYearString() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.budgetTitle, style = MaterialTheme.typography.headlineMedium)
        }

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

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    title = strings.budgetTotal,
                    value = CurrencyFormatter.formatRupiah(uiState.totalPlanned),
                    icon = Icons.Default.AccountBalance,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = strings.budgetUsagePercent,
                    value = "${String.format("%.1f", uiState.usagePercentage)}%",
                    icon = Icons.Default.PieChart,
                    accentColor = if (uiState.usagePercentage > 100) ErrorRose else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        items(ExpenseCategory.entries, key = { it.apiValue }) { category ->
            val exactBudget = uiState.allBudgets.find {
                it.category == category && it.month.padStart(2, '0') == activeMonth && it.year == activeYear
            }
            val categoryFiltered = uiState.filteredBudgets.filter { it.category == category }
            val displayPlanned = categoryFiltered.sumOf { it.plannedAmount }
            val displayUsed = categoryFiltered.sumOf { it.usedAmount }

            BudgetCategoryCard(
                category = category,
                exactBudget = exactBudget,
                displayPlanned = displayPlanned,
                displayUsed = displayUsed,
                month = activeMonth,
                year = activeYear,
                isSaving = uiState.isSaving,
                onSave = { planned, used, note ->
                    onSaveBudget(category, activeMonth, activeYear, planned, used, note)
                },
                onRequestDelete = { exactBudget?.let { deleteTarget = it } }
            )
        }
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus budget?",
            description = "Budget kategori ${strings.expenseCategoryLabel(target.category)} (${target.month}/${target.year}) akan dihapus permanen.",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDeleteBudget(target.id)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun BudgetCategoryCard(
    category: ExpenseCategory,
    exactBudget: Budget?,
    displayPlanned: Long,
    displayUsed: Long,
    month: String,
    year: String,
    isSaving: Boolean,
    onSave: (planned: Long, used: Long, note: String) -> Unit,
    onRequestDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    var isEditing by remember(exactBudget?.id, month, year) { mutableStateOf(exactBudget == null) }
    var plannedDigits by remember(exactBudget?.plannedAmount, month, year) {
        mutableStateOf((exactBudget?.plannedAmount ?: 0L).takeIf { it > 0 }?.toString().orEmpty())
    }
    var usedDigits by remember(exactBudget?.usedAmount, month, year) {
        mutableStateOf((exactBudget?.usedAmount ?: 0L).takeIf { it > 0 }?.toString().orEmpty())
    }
    var note by remember(exactBudget?.note, month, year) { mutableStateOf(exactBudget?.note.orEmpty()) }

    val pct = if (displayPlanned > 0L) (displayUsed.toDouble() / displayPlanned) * 100.0 else 0.0
    val status = when {
        displayPlanned <= 0L -> BudgetStatus.NOT_SET
        displayUsed > displayPlanned -> BudgetStatus.OVER_BUDGET
        displayUsed >= displayPlanned * 0.8 -> BudgetStatus.NEAR_LIMIT
        else -> BudgetStatus.SAFE
    }
    val (statusLabel, statusFg, statusBg) = when (status) {
        BudgetStatus.OVER_BUDGET -> Triple(strings.budgetOver, ErrorRose, ErrorRoseSoft)
        BudgetStatus.NEAR_LIMIT -> Triple(strings.budgetNear, WarningAmber, WarningAmberSoft)
        BudgetStatus.SAFE -> Triple(strings.budgetSafe, SafeEmerald, SafeEmeraldSoft)
        BudgetStatus.NOT_SET -> Triple(strings.budgetNotSet, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
    }

    SpendlyticCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(strings.expenseCategoryLabel(category), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    "${CurrencyFormatter.formatRupiah(displayUsed)} / ${CurrencyFormatter.formatRupiah(displayPlanned)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                )
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = statusFg,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(statusBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (pct / 100.0).toFloat().coerceIn(0f, 1f) },
            color = statusFg,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
        )

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = CurrencyFormatter.formatInputDigits(plannedDigits).second,
                onValueChange = { plannedDigits = CurrencyFormatter.onlyDigits(it) },
                enabled = isEditing,
                label = { Text("Budget ($month/$year)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = CurrencyFormatter.formatInputDigits(usedDigits).second,
                onValueChange = { usedDigits = CurrencyFormatter.onlyDigits(it) },
                enabled = isEditing,
                label = { Text("Terpakai") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            enabled = isEditing,
            label = { Text("Catatan") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isEditing) {
                Button(
                    onClick = {
                        onSave(plannedDigits.toLongOrNull() ?: 0L, usedDigits.toLongOrNull() ?: 0L, note)
                        isEditing = false
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.btnSave)
                }
            } else {
                OutlinedButton(onClick = { isEditing = true }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.btnEdit)
                }
            }
            if (exactBudget != null) {
                OutlinedButton(
                    onClick = onRequestDelete,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRose)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.btnDelete)
                }
            }
        }
    }
}
