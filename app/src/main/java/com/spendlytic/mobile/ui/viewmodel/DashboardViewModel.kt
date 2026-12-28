package com.spendlytic.mobile.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendlytic.mobile.core.export.CsvExporter
import com.spendlytic.mobile.core.export.PdfReportGenerator
import com.spendlytic.mobile.data.repository.FinanceRepository
import com.spendlytic.mobile.domain.calculator.DashboardCalculator
import com.spendlytic.mobile.domain.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isLoading: Boolean = true,
    val isReportLoading: Boolean = false,
    val periodFilter: PeriodFilter = PeriodFilter(mode = PeriodMode.ALL_YEARS),
    val sortOption: TransactionSortOption = TransactionSortOption.LATEST,
    val summary: DashboardSummary? = null,
    val monthlyReport: MonthlyReport? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class DashboardViewModel(
    private val financeRepository: FinanceRepository
) : ViewModel() {

    private val periodFlow = MutableStateFlow(PeriodFilter(mode = PeriodMode.ALL_YEARS))
    private val sortFlow = MutableStateFlow(TransactionSortOption.LATEST)
    private val localeFlow = MutableStateFlow("id")
    private val reportFlow = MutableStateFlow<MonthlyReport?>(null)
    private val loadingFlow = MutableStateFlow(true)
    private val reportLoadingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val infoFlow = MutableStateFlow<String?>(null)

    private val localSummaryFlow: Flow<DashboardSummary> = combine(
        financeRepository.observeIncomes(),
        financeRepository.observeExpenses(),
        financeRepository.observeBudgets(),
        financeRepository.observeSavings(),
        combine(periodFlow, sortFlow, localeFlow) { p, s, l -> Triple(p, s, l) }
    ) { incomes, expenses, budgets, savings, (period, sort, locale) ->
        DashboardCalculator.buildDashboardSummary(
            incomes = incomes,
            expenses = expenses,
            budgets = budgets,
            savings = savings,
            filter = period,
            sortOption = sort,
            localeCode = locale
        )
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        localSummaryFlow,
        periodFlow,
        sortFlow,
        reportFlow,
        combine(loadingFlow, reportLoadingFlow, errorFlow, infoFlow) { l, rl, e, i -> arrayOf<Any?>(l, rl, e, i) }
    ) { summary, period, sort, report, flags ->
        val fallbackReport = report ?: buildLocalFallbackReport(summary, period)
        DashboardUiState(
            isLoading = flags[0] as Boolean,
            isReportLoading = flags[1] as Boolean,
            periodFilter = period,
            sortOption = sort,
            summary = summary,
            monthlyReport = fallbackReport,
            errorMessage = flags[2] as String?,
            infoMessage = flags[3] as String?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    init {
        refreshDashboard()
    }

    fun setLocale(locale: String) {
        localeFlow.value = locale
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            loadingFlow.value = true
            errorFlow.value = null
            financeRepository.refreshAll()
                .onFailure { ex -> errorFlow.value = ex.message }
            loadingFlow.value = false
            loadMonthlyReport(periodFlow.value)
        }
    }

    fun updatePeriod(filter: PeriodFilter) {
        periodFlow.value = filter
        loadMonthlyReport(filter)
    }

    fun updateSortOption(option: TransactionSortOption) {
        sortFlow.value = option
    }

    fun clearFeedback() {
        errorFlow.value = null
        infoFlow.value = null
    }

    fun exportReportCsv(context: Context) {
        val report = uiState.value.monthlyReport ?: return
        runCatching {
            val file = CsvExporter.exportMonthlyReport(context, report)
            CsvExporter.shareFile(context, file, "text/csv")
        }.onFailure { ex ->
            errorFlow.value = ex.message ?: "Gagal mengekspor CSV."
        }
    }

    fun exportReportPdf(context: Context) {
        val report = uiState.value.monthlyReport ?: return
        runCatching {
            val file = PdfReportGenerator.generateMonthlyReportPdf(context, report)
            CsvExporter.shareFile(context, file, "application/pdf")
        }.onFailure { ex ->
            errorFlow.value = ex.message ?: "Gagal mengekspor PDF."
        }
    }

    fun sendContact(name: String, email: String, description: String, onDone: () -> Unit) {
        viewModelScope.launch {
            financeRepository.sendContactMessage(name, email, description)
                .onSuccess { msg ->
                    infoFlow.value = msg
                    onDone()
                }
                .onFailure { ex -> errorFlow.value = ex.message }
        }
    }

    private fun loadMonthlyReport(filter: PeriodFilter) {
        viewModelScope.launch {
            reportLoadingFlow.value = true
            financeRepository.getMonthlyReport(filter)
                .onSuccess { reportFlow.value = it }
                .onFailure { reportFlow.value = null } // falls back to local Room calculation
            reportLoadingFlow.value = false
        }
    }

    private fun buildLocalFallbackReport(summary: DashboardSummary, period: PeriodFilter): MonthlyReport {
        val label = when (period.mode) {
            PeriodMode.ALL_YEARS -> "All Year"
            PeriodMode.YEAR -> period.year
            PeriodMode.MONTH -> "${period.month}/${period.year}"
            PeriodMode.YEAR_RANGE -> "${period.startYear}-${period.endYear}"
            PeriodMode.MONTH_RANGE -> "${period.startMonth}-${period.endMonth} ${period.year}"
            PeriodMode.DATE_RANGE -> "${period.startDate} s/d ${period.endDate}"
        }
        return MonthlyReport(
            periodLabel = label,
            totalIncome = summary.totalIncome,
            totalExpense = summary.totalExpense,
            netBalance = summary.totalBalance,
            budgetUsed = summary.budgetAnalysis.totalActual,
            budgetUsagePercentage = summary.budgetUsage,
            savingSummary = summary.savingSummary,
            budgetAnalysis = summary.budgetAnalysis,
            topCategories = summary.categorySpending,
            cashFlow = summary.cashFlowChart
        )
    }
}
