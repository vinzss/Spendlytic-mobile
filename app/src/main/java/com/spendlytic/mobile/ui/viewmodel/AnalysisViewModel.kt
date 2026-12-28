package com.spendlytic.mobile.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendlytic.mobile.core.export.CsvExporter
import com.spendlytic.mobile.core.export.PdfReportGenerator
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.data.repository.FinanceRepository
import com.spendlytic.mobile.domain.calculator.DashboardCalculator
import com.spendlytic.mobile.domain.model.AnalysisDataset
import com.spendlytic.mobile.domain.model.AnalysisHistory
import com.spendlytic.mobile.domain.model.AnalysisResult
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AnalysisUiState(
    val selectedMonth: String = DateUtils.currentMonthPadded(),
    val selectedYear: String = DateUtils.currentYearString(),
    val datasetPreview: AnalysisDataset = AnalysisDataset(),
    val isAnalyzing: Boolean = false,
    val result: AnalysisResult? = null,
    val analyzeError: String? = null,
    val isSaving: Boolean = false,
    val saveMessage: String? = null,
    val isHistoryLoading: Boolean = false,
    val histories: List<AnalysisHistory> = emptyList(),
    val selectedHistory: AnalysisHistory? = null,
    val historyError: String? = null
)

class AnalysisViewModel(
    private val financeRepository: FinanceRepository
) : ViewModel() {

    private val monthFlow = MutableStateFlow(DateUtils.currentMonthPadded())
    private val yearFlow = MutableStateFlow(DateUtils.currentYearString())
    private val _state = MutableStateFlow(AnalysisUiState())

    val uiState: StateFlow<AnalysisUiState> = combine(
        _state,
        financeRepository.observeIncomes(),
        financeRepository.observeExpenses(),
        financeRepository.observeBudgets(),
        financeRepository.observeSavings()
    ) { current, incomes, expenses, budgets, savings ->
        val dataset = DashboardCalculator.buildAnalysisDataset(
            incomes = incomes,
            expenses = expenses,
            budgets = budgets,
            savings = savings,
            month = current.selectedMonth,
            year = current.selectedYear
        )
        current.copy(datasetPreview = dataset)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalysisUiState())

    init {
        loadHistory()
    }

    fun selectPeriod(month: String, year: String) {
        monthFlow.value = month
        yearFlow.value = year
        _state.update {
            it.copy(
                selectedMonth = month,
                selectedYear = year,
                result = null,
                analyzeError = null,
                saveMessage = null
            )
        }
    }

    fun runAnalysis(locale: String) {
        val current = uiState.value
        viewModelScope.launch {
            _state.update { it.copy(isAnalyzing = true, analyzeError = null, saveMessage = null, result = null) }
            financeRepository.analyzeMonthlyFinance(current.selectedMonth, current.selectedYear, locale)
                .onSuccess { res ->
                    _state.update { it.copy(isAnalyzing = false, result = res) }
                }
                .onFailure { ex ->
                    _state.update { it.copy(isAnalyzing = false, analyzeError = ex.message) }
                }
        }
    }

    fun saveCurrentSnapshot(periodLabel: String) {
        val current = uiState.value
        val result = current.result ?: return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, saveMessage = null) }
            financeRepository.saveAnalysisHistory(
                month = current.selectedMonth,
                year = current.selectedYear,
                periodLabel = periodLabel,
                dataset = current.datasetPreview,
                result = result
            ).onSuccess {
                _state.update { it.copy(isSaving = false, saveMessage = "Analisis berhasil disimpan ke riwayat.") }
                loadHistory()
            }.onFailure { ex ->
                _state.update { it.copy(isSaving = false, analyzeError = ex.message) }
            }
        }
    }

    fun loadHistory() {
        viewModelScope.launch {
            _state.update { it.copy(isHistoryLoading = true, historyError = null) }
            financeRepository.getAnalysisHistory()
                .onSuccess { items ->
                    _state.update { it.copy(isHistoryLoading = false, histories = items) }
                }
                .onFailure { ex ->
                    _state.update { it.copy(isHistoryLoading = false, historyError = ex.message) }
                }
        }
    }

    fun openHistory(item: AnalysisHistory?) {
        _state.update { it.copy(selectedHistory = item) }
    }

    fun deleteHistory(id: String) {
        viewModelScope.launch {
            financeRepository.deleteAnalysisHistory(id)
                .onSuccess {
                    _state.update { cur ->
                        cur.copy(
                            histories = cur.histories.filterNot { it.id == id },
                            selectedHistory = if (cur.selectedHistory?.id == id) null else cur.selectedHistory
                        )
                    }
                }
                .onFailure { ex ->
                    _state.update { it.copy(historyError = ex.message) }
                }
        }
    }

    fun exportCsv(context: Context, result: AnalysisResult, periodLabel: String) {
        runCatching {
            val file = CsvExporter.exportAnalysis(context, result, periodLabel)
            CsvExporter.shareFile(context, file, "text/csv")
        }.onFailure { ex ->
            _state.update { it.copy(analyzeError = ex.message) }
        }
    }

    fun exportPdf(context: Context, result: AnalysisResult, periodLabel: String) {
        runCatching {
            val file = PdfReportGenerator.generateAnalysisPdf(context, result, periodLabel)
            CsvExporter.shareFile(context, file, "application/pdf")
        }.onFailure { ex ->
            _state.update { it.copy(analyzeError = ex.message) }
        }
    }
}
