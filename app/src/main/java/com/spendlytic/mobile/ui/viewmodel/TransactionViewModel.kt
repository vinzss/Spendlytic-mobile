package com.spendlytic.mobile.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendlytic.mobile.core.export.CsvExporter
import com.spendlytic.mobile.core.security.FileSanitizer
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.data.repository.FinanceRepository
import com.spendlytic.mobile.domain.calculator.DatedAmount
import com.spendlytic.mobile.domain.calculator.TrendChartCalculator
import com.spendlytic.mobile.domain.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class TransactionFormRow(
    val localId: String = UUID.randomUUID().toString(),
    val title: String = "",
    val amountDigits: String = "",
    val date: String = DateUtils.todayIso(),
    val categoryApi: String = "food",
    val note: String = "",
    val needsReview: Boolean = false
)

data class TransactionPageUiState<T>(
    val isLoading: Boolean = false,
    val records: List<T> = emptyList(),
    val filteredRecords: List<T> = emptyList(),
    val totalAmount: Long = 0L,
    val averageAmount: Long = 0L,
    val filterMonth: String = "",
    val filterYear: String = "",
    val availableYears: List<Int> = emptyList(),
    val timeFilter: TimeFilter = TimeFilter.MONTHLY,
    val trendPoints: List<ChartPoint> = emptyList(),
    val formRows: List<TransactionFormRow> = emptyList(),
    val isSubmitting: Boolean = false,
    val isScanningReceipt: Boolean = false,
    val scanMessage: String? = null,
    val formError: String? = null
)

class TransactionViewModel(
    private val financeRepository: FinanceRepository
) : ViewModel() {

    private val incomeFilterMonth = MutableStateFlow("")
    private val incomeFilterYear = MutableStateFlow("")
    private val incomeTimeFilter = MutableStateFlow(TimeFilter.MONTHLY)
    private val incomeFormRows = MutableStateFlow(listOf(TransactionFormRow(categoryApi = IncomeCategory.SALARY.apiValue)))
    private val incomeBusy = MutableStateFlow(false)
    private val incomeError = MutableStateFlow<String?>(null)

    private val expenseFilterMonth = MutableStateFlow("")
    private val expenseFilterYear = MutableStateFlow("")
    private val expenseTimeFilter = MutableStateFlow(TimeFilter.MONTHLY)
    private val expenseFormRows = MutableStateFlow(listOf(TransactionFormRow(categoryApi = ExpenseCategory.FOOD.apiValue)))
    private val expenseBusy = MutableStateFlow(false)
    private val expenseScanning = MutableStateFlow(false)
    private val expenseScanMsg = MutableStateFlow<String?>(null)
    private val expenseError = MutableStateFlow<String?>(null)
    private var hasScannedReceipt = false

    val incomeState: StateFlow<TransactionPageUiState<Income>> = combine(
        financeRepository.observeIncomes(),
        combine(incomeFilterMonth, incomeFilterYear, incomeTimeFilter) { m, y, tf -> Triple(m, y, tf) },
        combine(incomeFormRows, incomeBusy, incomeError) { r, b, e -> Triple(r, b, e) }
    ) { all, (month, year, tf), (rows, busy, err) ->
        val filtered = all.filter { matchesMonthYear(it.date, month, year) }
        val total = filtered.sumOf { it.amount }
        val avg = if (filtered.isNotEmpty()) total / filtered.size else 0L
        val years = all.mapNotNull { DateUtils.parseLocalDate(it.date)?.year }.distinct().sorted()
        val trend = TrendChartCalculator.buildTrend(filtered.map { DatedAmount(it.date, it.amount) }, tf)
        TransactionPageUiState(
            records = all,
            filteredRecords = filtered,
            totalAmount = total,
            averageAmount = avg,
            filterMonth = month,
            filterYear = year,
            availableYears = years.ifEmpty { listOf(DateUtils.currentYearString().toInt()) },
            timeFilter = tf,
            trendPoints = trend,
            formRows = rows,
            isSubmitting = busy,
            formError = err
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionPageUiState())

    val expenseState: StateFlow<TransactionPageUiState<Expense>> = combine(
        financeRepository.observeExpenses(),
        combine(expenseFilterMonth, expenseFilterYear, expenseTimeFilter) { m, y, tf -> Triple(m, y, tf) },
        combine(expenseFormRows, expenseBusy, expenseScanning, expenseScanMsg, expenseError) { r, b, sc, sm, err ->
            arrayOf<Any?>(r, b, sc, sm, err)
        }
    ) { all, (month, year, tf), formArr ->
        @Suppress("UNCHECKED_CAST")
        val rows = formArr[0] as List<TransactionFormRow>
        val filtered = all.filter { matchesMonthYear(it.date, month, year) }
        val total = filtered.sumOf { it.amount }
        val avg = if (filtered.isNotEmpty()) total / filtered.size else 0L
        val years = all.mapNotNull { DateUtils.parseLocalDate(it.date)?.year }.distinct().sorted()
        val trend = TrendChartCalculator.buildTrend(filtered.map { DatedAmount(it.date, it.amount) }, tf)
        TransactionPageUiState(
            records = all,
            filteredRecords = filtered,
            totalAmount = total,
            averageAmount = avg,
            filterMonth = month,
            filterYear = year,
            availableYears = years.ifEmpty { listOf(DateUtils.currentYearString().toInt()) },
            timeFilter = tf,
            trendPoints = trend,
            formRows = rows,
            isSubmitting = formArr[1] as Boolean,
            isScanningReceipt = formArr[2] as Boolean,
            scanMessage = formArr[3] as String?,
            formError = formArr[4] as String?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionPageUiState())

    // === FILTERS ===
    fun setIncomeFilter(month: String, year: String) {
        incomeFilterMonth.value = month
        incomeFilterYear.value = year
    }

    fun setIncomeTimeFilter(tf: TimeFilter) {
        incomeTimeFilter.value = tf
    }

    fun setExpenseFilter(month: String, year: String) {
        expenseFilterMonth.value = month
        expenseFilterYear.value = year
    }

    fun setExpenseTimeFilter(tf: TimeFilter) {
        expenseTimeFilter.value = tf
    }

    // === MULTI-ITEM FORM MANAGEMENT ===
    fun resetIncomeForm() {
        incomeError.value = null
        incomeFormRows.value = listOf(TransactionFormRow(categoryApi = IncomeCategory.SALARY.apiValue))
    }

    fun addIncomeRow() {
        val baseDate = incomeFormRows.value.firstOrNull()?.date ?: DateUtils.todayIso()
        incomeFormRows.update { it + TransactionFormRow(date = baseDate, categoryApi = IncomeCategory.SALARY.apiValue) }
    }

    fun removeIncomeRow(index: Int) {
        incomeFormRows.update { list -> if (list.size <= 1) list else list.filterIndexed { i, _ -> i != index } }
    }

    fun updateIncomeRow(index: Int, transform: (TransactionFormRow) -> TransactionFormRow) {
        incomeError.value = null
        incomeFormRows.update { list -> list.mapIndexed { i, row -> if (i == index) transform(row) else row } }
    }

    fun resetExpenseForm() {
        expenseError.value = null
        expenseScanMsg.value = null
        hasScannedReceipt = false
        expenseFormRows.value = listOf(TransactionFormRow(categoryApi = ExpenseCategory.FOOD.apiValue))
    }

    fun addExpenseRow() {
        val baseDate = expenseFormRows.value.firstOrNull()?.date ?: DateUtils.todayIso()
        expenseFormRows.update { it + TransactionFormRow(date = baseDate, categoryApi = ExpenseCategory.FOOD.apiValue) }
    }

    fun removeExpenseRow(index: Int) {
        expenseFormRows.update { list -> if (list.size <= 1) list else list.filterIndexed { i, _ -> i != index } }
    }

    fun updateExpenseRow(index: Int, transform: (TransactionFormRow) -> TransactionFormRow) {
        expenseError.value = null
        expenseFormRows.update { list -> list.mapIndexed { i, row -> if (i == index) transform(row) else row } }
    }

    // === CRUD SUBMISSIONS ===
    fun submitIncomeBatch(onSuccess: () -> Unit) {
        val rows = incomeFormRows.value
        val parsed = rows.map { row ->
            Income(
                id = "",
                title = row.title.trim(),
                amount = row.amountDigits.toLongOrNull() ?: 0L,
                date = row.date.ifBlank { DateUtils.todayIso() },
                category = IncomeCategory.fromApi(row.categoryApi),
                note = row.note.trim()
            )
        }
        if (parsed.any { it.title.isBlank() || it.amount <= 0L || DateUtils.parseLocalDate(it.date) == null }) {
            incomeError.value = "Lengkapi judul, nominal (> 0), dan tanggal valid (YYYY-MM-DD) pada setiap baris."
            return
        }
        viewModelScope.launch {
            incomeBusy.value = true
            incomeError.value = null
            financeRepository.addIncomes(parsed)
                .onSuccess {
                    resetIncomeForm()
                    onSuccess()
                }
                .onFailure { ex -> incomeError.value = ex.message }
            incomeBusy.value = false
        }
    }

    fun updateIncome(item: Income, onSuccess: () -> Unit) {
        if (item.title.isBlank() || item.amount <= 0L || DateUtils.parseLocalDate(item.date) == null) {
            incomeError.value = "Judul, nominal (> 0), dan tanggal valid (YYYY-MM-DD) wajib diisi."
            return
        }
        viewModelScope.launch {
            incomeBusy.value = true
            financeRepository.updateIncome(item)
                .onSuccess { onSuccess() }
                .onFailure { ex -> incomeError.value = ex.message }
            incomeBusy.value = false
        }
    }

    fun deleteIncome(id: String) {
        viewModelScope.launch {
            financeRepository.deleteIncome(id)
                .onFailure { ex -> incomeError.value = ex.message }
        }
    }

    fun submitExpenseBatch(onSuccess: () -> Unit) {
        val rows = expenseFormRows.value
        val parsed = rows.map { row ->
            Expense(
                id = "",
                title = row.title.trim(),
                amount = row.amountDigits.toLongOrNull() ?: 0L,
                date = row.date.ifBlank { DateUtils.todayIso() },
                category = ExpenseCategory.fromApi(row.categoryApi),
                note = row.note.trim()
            )
        }
        if (parsed.any { it.title.isBlank() || it.amount <= 0L || DateUtils.parseLocalDate(it.date) == null }) {
            expenseError.value = "Lengkapi nama pengeluaran, nominal (> 0), dan tanggal valid (YYYY-MM-DD)."
            return
        }
        viewModelScope.launch {
            expenseBusy.value = true
            expenseError.value = null
            financeRepository.addExpenses(parsed)
                .onSuccess {
                    resetExpenseForm()
                    onSuccess()
                }
                .onFailure { ex -> expenseError.value = ex.message }
            expenseBusy.value = false
        }
    }

    fun updateExpense(item: Expense, onSuccess: () -> Unit) {
        if (item.title.isBlank() || item.amount <= 0L || DateUtils.parseLocalDate(item.date) == null) {
            expenseError.value = "Nama pengeluaran, nominal (> 0), dan tanggal valid (YYYY-MM-DD) wajib diisi."
            return
        }
        viewModelScope.launch {
            expenseBusy.value = true
            financeRepository.updateExpense(item)
                .onSuccess { onSuccess() }
                .onFailure { ex -> expenseError.value = ex.message }
            expenseBusy.value = false
        }
    }

    fun deleteExpense(id: String) {
        viewModelScope.launch {
            financeRepository.deleteExpense(id)
                .onFailure { ex -> expenseError.value = ex.message }
        }
    }

    // === OCR RECEIPT SCAN (MULTI-IMAGE) ===
    fun scanReceipts(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            expenseScanning.value = true
            expenseError.value = null
            expenseScanMsg.value = if (uris.size > 1) {
                "Memeriksa ${uris.size} struk pengeluaran..."
            } else {
                "Memeriksa struk pengeluaran..."
            }

            val scannedRows = mutableListOf<TransactionFormRow>()
            val failures = mutableListOf<String>()
            val tempFiles = mutableListOf<File>()

            try {
                for (uri in uris) {
                    val sanitized = FileSanitizer.validateAndStripExif(context, uri)
                    if (sanitized.isFailure) {
                        failures += sanitized.exceptionOrNull()?.message ?: "File struk tidak valid."
                        continue
                    }
                    val file = sanitized.getOrThrow()
                    tempFiles += file

                    val ocrRes = financeRepository.scanReceipt(file)
                    if (ocrRes.isFailure) {
                        failures += ocrRes.exceptionOrNull()?.message ?: "Gagal memindai struk."
                        continue
                    }

                    ocrRes.getOrThrow().forEach { exp ->
                        scannedRows += TransactionFormRow(
                            title = exp.title,
                            amountDigits = if (exp.amount > 0L) exp.amount.toString() else "",
                            date = exp.date,
                            categoryApi = exp.category.apiValue,
                            note = exp.note,
                            needsReview = exp.scanStatus == "needs_review" || exp.amount <= 0L
                        )
                    }
                }
            } finally {
                FileSanitizer.cleanupTempFiles(tempFiles)
            }

            if (scannedRows.isEmpty()) {
                expenseScanMsg.value = null
                expenseError.value = failures.firstOrNull() ?: "Gagal memindai struk pengeluaran."
                expenseScanning.value = false
                return@launch
            }

            expenseFormRows.update { current ->
                val base = if (hasScannedReceipt) {
                    current.filter { it.title.isNotBlank() || it.amountDigits.isNotBlank() || it.note.isNotBlank() }
                } else {
                    emptyList()
                }
                base + scannedRows
            }
            hasScannedReceipt = true
            val needsReview = scannedRows.any { it.needsReview }
            val reviewHint = if (needsReview) " Periksa ulang nominal atau kategori sebelum menyimpan." else ""
            val failHint = if (failures.isNotEmpty()) " (${failures.size} file gagal diproses)" else ""
            expenseScanMsg.value = "${scannedRows.size} item struk berhasil diekstrak.$reviewHint$failHint"
            expenseScanning.value = false
        }
    }

    // === EXPORT CSV ===
    fun exportIncomesCsv(context: Context) {
        runCatching {
            val file = CsvExporter.exportIncomes(context, incomeState.value.filteredRecords)
            CsvExporter.shareFile(context, file, "text/csv")
        }.onFailure { ex -> incomeError.value = ex.message }
    }

    fun exportExpensesCsv(context: Context) {
        runCatching {
            val file = CsvExporter.exportExpenses(context, expenseState.value.filteredRecords)
            CsvExporter.shareFile(context, file, "text/csv")
        }.onFailure { ex -> expenseError.value = ex.message }
    }

    private fun matchesMonthYear(rawDate: String, month: String, year: String): Boolean {
        val date = DateUtils.parseLocalDate(rawDate) ?: return month.isBlank() && year.isBlank()
        if (month.isNotBlank() && date.monthValue.toString().padStart(2, '0') != month) return false
        if (year.isNotBlank() && date.year.toString() != year) return false
        return true
    }
}
