package com.spendlytic.mobile.ui.screens.transactions

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendlytic.mobile.core.i18n.LocalAppStrings
import com.spendlytic.mobile.core.util.CurrencyFormatter
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.domain.model.*
import com.spendlytic.mobile.ui.components.*
import com.spendlytic.mobile.ui.theme.*
import com.spendlytic.mobile.ui.viewmodel.TransactionFormRow
import com.spendlytic.mobile.ui.viewmodel.TransactionPageUiState

@Composable
fun IncomeScreen(
    uiState: TransactionPageUiState<Income>,
    onFilterChange: (String, String) -> Unit,
    onTimeFilterChange: (TimeFilter) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: (Int) -> Unit,
    onUpdateRow: (Int, (TransactionFormRow) -> TransactionFormRow) -> Unit,
    onSubmitBatch: (onDone: () -> Unit) -> Unit,
    onUpdateSingle: (Income, onDone: () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    onExportCsv: () -> Unit
) {
    val strings = LocalAppStrings.current
    val categories = remember(strings.locale) {
        IncomeCategory.entries.map { it.apiValue to strings.incomeCategoryLabel(it) }
    }

    TransactionFeatureScaffold(
        title = strings.incomeTitle,
        addButtonLabel = strings.addIncome,
        totalLabel = strings.totalIncome,
        averageLabel = strings.averageIncome,
        accentColor = MaterialTheme.colorScheme.primary,
        amountPrefix = "+",
        categories = categories,
        supportsOcr = false,
        uiState = uiState,
        itemId = { it.id },
        itemTitle = { it.title },
        itemAmount = { it.amount },
        itemDate = { it.date },
        itemCategoryLabel = { strings.incomeCategoryLabel(it.category) },
        itemCategoryApi = { it.category.apiValue },
        itemNote = { it.note },
        onFilterChange = onFilterChange,
        onTimeFilterChange = onTimeFilterChange,
        onAddRow = onAddRow,
        onRemoveRow = onRemoveRow,
        onUpdateRow = onUpdateRow,
        onSubmitBatch = onSubmitBatch,
        onSaveEdit = { orig, title, amount, date, catApi, note, done ->
            onUpdateSingle(
                orig.copy(
                    title = title,
                    amount = amount,
                    date = date,
                    category = IncomeCategory.fromApi(catApi),
                    note = note
                ),
                done
            )
        },
        onDelete = onDelete,
        onScanReceipts = {},
        onExportCsv = onExportCsv
    )
}

@Composable
fun ExpenseScreen(
    uiState: TransactionPageUiState<Expense>,
    onFilterChange: (String, String) -> Unit,
    onTimeFilterChange: (TimeFilter) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: (Int) -> Unit,
    onUpdateRow: (Int, (TransactionFormRow) -> TransactionFormRow) -> Unit,
    onSubmitBatch: (onDone: () -> Unit) -> Unit,
    onUpdateSingle: (Expense, onDone: () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    onScanReceipts: (List<android.net.Uri>) -> Unit,
    onExportCsv: () -> Unit
) {
    val strings = LocalAppStrings.current
    val categories = remember(strings.locale) {
        ExpenseCategory.entries.map { it.apiValue to strings.expenseCategoryLabel(it) }
    }

    TransactionFeatureScaffold(
        title = strings.expenseTitle,
        addButtonLabel = strings.addExpense,
        totalLabel = strings.totalExpense,
        averageLabel = strings.averageExpense,
        accentColor = ExpenseOrange,
        amountPrefix = "-",
        categories = categories,
        supportsOcr = true,
        uiState = uiState,
        itemId = { it.id },
        itemTitle = { it.title },
        itemAmount = { it.amount },
        itemDate = { it.date },
        itemCategoryLabel = { strings.expenseCategoryLabel(it.category) },
        itemCategoryApi = { it.category.apiValue },
        itemNote = { it.note },
        onFilterChange = onFilterChange,
        onTimeFilterChange = onTimeFilterChange,
        onAddRow = onAddRow,
        onRemoveRow = onRemoveRow,
        onUpdateRow = onUpdateRow,
        onSubmitBatch = onSubmitBatch,
        onSaveEdit = { orig, title, amount, date, catApi, note, done ->
            onUpdateSingle(
                orig.copy(
                    title = title,
                    amount = amount,
                    date = date,
                    category = ExpenseCategory.fromApi(catApi),
                    note = note
                ),
                done
            )
        },
        onDelete = onDelete,
        onScanReceipts = onScanReceipts,
        onExportCsv = onExportCsv
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> TransactionFeatureScaffold(
    title: String,
    addButtonLabel: String,
    totalLabel: String,
    averageLabel: String,
    accentColor: Color,
    amountPrefix: String,
    categories: List<Pair<String, String>>,
    supportsOcr: Boolean,
    uiState: TransactionPageUiState<T>,
    itemId: (T) -> String,
    itemTitle: (T) -> String,
    itemAmount: (T) -> Long,
    itemDate: (T) -> String,
    itemCategoryLabel: (T) -> String,
    itemCategoryApi: (T) -> String,
    itemNote: (T) -> String,
    onFilterChange: (String, String) -> Unit,
    onTimeFilterChange: (TimeFilter) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: (Int) -> Unit,
    onUpdateRow: (Int, (TransactionFormRow) -> TransactionFormRow) -> Unit,
    onSubmitBatch: (onDone: () -> Unit) -> Unit,
    onSaveEdit: (T, String, Long, String, String, String, () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    onScanReceipts: (List<android.net.Uri>) -> Unit,
    onExportCsv: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showAddSheet by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<T?>(null) }
    var deleteTarget by remember { mutableStateOf<T?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) onScanReceipts(uris)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onExportCsv) {
                        Icon(Icons.Default.FileDownload, contentDescription = strings.exportCsv)
                    }
                    Button(
                        onClick = { showAddSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(addButtonLabel, maxLines = 1)
                    }
                }
            }
        }

        item {
            MonthYearFilterRow(
                selectedMonth = uiState.filterMonth,
                selectedYear = uiState.filterYear,
                availableYears = uiState.availableYears,
                onFilterChange = onFilterChange
            )
        }

        // 3 Metrics Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    title = totalLabel,
                    value = CurrencyFormatter.formatRupiah(uiState.totalAmount),
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = accentColor,
                    subtitle = "${uiState.filteredRecords.size} ${strings.totalTransactions.lowercase()}"
                )
                MetricTile(
                    title = averageLabel,
                    value = CurrencyFormatter.formatRupiah(uiState.averageAmount),
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    accentColor = accentColor
                )
            }
        }

        // Trend Chart + Time Filter Chips
        item {
            SpendlyticCard {
                Text("Tren $title", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TimeFilter.entries) { tf ->
                        val label = when (tf) {
                            TimeFilter.DAILY -> strings.filterDaily
                            TimeFilter.WEEKLY -> strings.filterWeekly
                            TimeFilter.MONTHLY -> strings.filterMonthly
                            TimeFilter.YEARLY -> strings.filterYearly
                        }
                        FilterChip(
                            selected = uiState.timeFilter == tf,
                            onClick = { onTimeFilterChange(tf) },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                TrendAreaChart(points = uiState.trendPoints, lineColor = accentColor)
            }
        }

        // History Header
        item {
            Text("Riwayat $title", style = MaterialTheme.typography.titleLarge)
        }

        if (uiState.filteredRecords.isEmpty()) {
            item { EmptyStateBox(strings.emptyTransactions) }
        } else {
            items(uiState.filteredRecords, key = { itemId(it) }) { record ->
                SpendlyticCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(itemTitle(record), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${itemCategoryLabel(record)} • ${DateUtils.formatDisplayDate(itemDate(record), strings.locale)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val noteText = itemNote(record)
                            if (noteText.isNotBlank()) {
                                Text(noteText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "$amountPrefix${CurrencyFormatter.formatRupiah(itemAmount(record))}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                                color = accentColor
                            )
                            Row {
                                IconButton(onClick = { editTarget = record }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = strings.btnEdit, tint = accentColor, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deleteTarget = record }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.btnDelete, tint = ErrorRose, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Multi-Item Bottom Sheet (+ OCR Scan for Expense)
    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(addButtonLabel, style = MaterialTheme.typography.titleLarge)

                if (supportsOcr) {
                    OutlinedButton(
                        onClick = {
                            receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !uiState.isScanningReceipt,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (uiState.isScanningReceipt) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.scanningReceipt)
                        } else {
                            Icon(Icons.Default.DocumentScanner, contentDescription = null, tint = ExpenseOrange)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.scanReceipt)
                        }
                    }
                    if (!uiState.scanMessage.isNullOrBlank()) {
                        FeedbackBanner(uiState.scanMessage, isError = false)
                    }
                }

                if (!uiState.formError.isNullOrBlank()) {
                    FeedbackBanner(uiState.formError, isError = true)
                }

                uiState.formRows.forEachIndexed { index, row ->
                    SpendlyticCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Item #${index + 1}${if (row.needsReview) " • Review" else ""}", style = MaterialTheme.typography.labelLarge, color = accentColor)
                            if (uiState.formRows.size > 1) {
                                IconButton(onClick = { onRemoveRow(index) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = row.title,
                            onValueChange = { v -> onUpdateRow(index) { it.copy(title = v) } },
                            label = { Text("Judul") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = CurrencyFormatter.formatInputDigits(row.amountDigits).second,
                            onValueChange = { v ->
                                val digits = CurrencyFormatter.onlyDigits(v)
                                onUpdateRow(index) { it.copy(amountDigits = digits) }
                            },
                            label = { Text("Nominal (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = row.date,
                            onValueChange = { v -> onUpdateRow(index) { it.copy(date = v) } },
                            label = { Text("Tanggal (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(categories) { (apiVal, label) ->
                                FilterChip(
                                    selected = row.categoryApi == apiVal,
                                    onClick = { onUpdateRow(index) { it.copy(categoryApi = apiVal) } },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = row.note,
                            onValueChange = { v -> onUpdateRow(index) { it.copy(note = v) } },
                            label = { Text("Catatan (Opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                val batchTotal = uiState.formRows.sumOf { it.amountDigits.toLongOrNull() ?: 0L }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onAddRow) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addColumn)
                    }
                    Text(
                        "Total: ${CurrencyFormatter.formatRupiah(batchTotal)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = accentColor
                    )
                }

                Button(
                    onClick = { onSubmitBatch { showAddSheet = false } },
                    enabled = !uiState.isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (uiState.isSubmitting) strings.loading else strings.btnSave)
                }
            }
        }
    }

    // Edit Single Transaction Dialog
    editTarget?.let { target ->
        var titleVal by remember(target) { mutableStateOf(itemTitle(target)) }
        var amountDigits by remember(target) { mutableStateOf(itemAmount(target).toString()) }
        var dateVal by remember(target) { mutableStateOf(itemDate(target)) }
        var catVal by remember(target) { mutableStateOf(itemCategoryApi(target)) }
        var noteVal by remember(target) { mutableStateOf(itemNote(target)) }

        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("${strings.btnEdit} $title") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleVal, onValueChange = { titleVal = it }, label = { Text("Judul") }, singleLine = true)
                    OutlinedTextField(
                        value = CurrencyFormatter.formatInputDigits(amountDigits).second,
                        onValueChange = { amountDigits = CurrencyFormatter.onlyDigits(it) },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = dateVal, onValueChange = { dateVal = it }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { (apiVal, label) ->
                            FilterChip(selected = catVal == apiVal, onClick = { catVal = apiVal }, label = { Text(label) })
                        }
                    }
                    OutlinedTextField(value = noteVal, onValueChange = { noteVal = it }, label = { Text("Catatan") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveEdit(target, titleVal, amountDigits.toLongOrNull() ?: 0L, dateVal, catVal, noteVal) {
                            editTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) { Text(strings.btnSave) }
            },
            dismissButton = { OutlinedButton(onClick = { editTarget = null }) { Text(strings.btnCancel) } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus $title?",
            description = "${itemTitle(target)} (${CurrencyFormatter.formatRupiah(itemAmount(target))}) akan dihapus permanen.",
            accentColor = accentColor,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDelete(itemId(target))
                deleteTarget = null
            }
        )
    }
}
