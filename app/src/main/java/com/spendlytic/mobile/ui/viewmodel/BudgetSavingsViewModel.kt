package com.spendlytic.mobile.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.data.repository.FinanceRepository
import com.spendlytic.mobile.domain.calculator.DashboardCalculator
import com.spendlytic.mobile.domain.model.Budget
import com.spendlytic.mobile.domain.model.ExpenseCategory
import com.spendlytic.mobile.domain.model.SavingGoal
import com.spendlytic.mobile.domain.model.SavingSummary
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class BudgetUiState(
    val allBudgets: List<Budget> = emptyList(),
    val filteredBudgets: List<Budget> = emptyList(),
    val filterMonth: String = "",
    val filterYear: String = "",
    val availableYears: List<Int> = emptyList(),
    val totalPlanned: Long = 0L,
    val totalUsed: Long = 0L,
    val usagePercentage: Double = 0.0,
    val isSaving: Boolean = false,
    val statusMessage: String? = null
)

data class SavingsUiState(
    val allGoals: List<SavingGoal> = emptyList(),
    val filteredGoals: List<SavingGoal> = emptyList(),
    val filterMonth: String = "",
    val filterYear: String = "",
    val availableYears: List<Int> = emptyList(),
    val summary: SavingSummary = SavingSummary(),
    val isSaving: Boolean = false,
    val statusMessage: String? = null
)

class BudgetSavingsViewModel(
    private val financeRepository: FinanceRepository
) : ViewModel() {

    private val budgetMonth = MutableStateFlow("")
    private val budgetYear = MutableStateFlow("")
    private val budgetSaving = MutableStateFlow(false)
    private val budgetStatus = MutableStateFlow<String?>(null)

    private val savingMonth = MutableStateFlow("")
    private val savingYear = MutableStateFlow("")
    private val savingBusy = MutableStateFlow(false)
    private val savingStatus = MutableStateFlow<String?>(null)

    val budgetState: StateFlow<BudgetUiState> = combine(
        financeRepository.observeBudgets(),
        budgetMonth,
        budgetYear,
        budgetSaving,
        budgetStatus
    ) { all, m, y, busy, msg ->
        val filtered = all.filter { b ->
            (m.isBlank() || b.month.padStart(2, '0') == m) &&
                (y.isBlank() || b.year == y)
        }
        val planned = filtered.sumOf { it.plannedAmount }
        val used = filtered.sumOf { it.usedAmount }
        val usage = if (planned > 0L) (used.toDouble() / planned) * 100.0 else 0.0
        val years = all.mapNotNull { it.year.toIntOrNull() }.distinct().sorted()
        BudgetUiState(
            allBudgets = all,
            filteredBudgets = filtered,
            filterMonth = m,
            filterYear = y,
            availableYears = years.ifEmpty { listOf(DateUtils.currentYearString().toInt()) },
            totalPlanned = planned,
            totalUsed = used,
            usagePercentage = usage,
            isSaving = busy,
            statusMessage = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BudgetUiState())

    val savingsState: StateFlow<SavingsUiState> = combine(
        financeRepository.observeSavings(),
        savingMonth,
        savingYear,
        savingBusy,
        savingStatus
    ) { all, m, y, busy, msg ->
        val filtered = all.filter { goal ->
            val date = DateUtils.parseLocalDate(goal.deadline ?: goal.createdAt)
            if (date == null) m.isBlank() && y.isBlank()
            else (m.isBlank() || date.monthValue.toString().padStart(2, '0') == m) &&
                (y.isBlank() || date.year.toString() == y)
        }
        val years = all.mapNotNull { DateUtils.parseLocalDate(it.deadline ?: it.createdAt)?.year }.distinct().sorted()
        SavingsUiState(
            allGoals = all,
            filteredGoals = filtered,
            filterMonth = m,
            filterYear = y,
            availableYears = years.ifEmpty { listOf(DateUtils.currentYearString().toInt()) },
            summary = DashboardCalculator.buildSavingSummary(filtered),
            isSaving = busy,
            statusMessage = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SavingsUiState())

    fun setBudgetFilter(month: String, year: String) {
        budgetMonth.value = month
        budgetYear.value = year
    }

    fun saveBudget(
        category: ExpenseCategory,
        month: String,
        year: String,
        plannedAmount: Long,
        usedAmount: Long,
        note: String
    ) {
        viewModelScope.launch {
            budgetSaving.value = true
            budgetStatus.value = null
            financeRepository.saveBudget(category, month, year, plannedAmount, usedAmount, note)
                .onSuccess { budgetStatus.value = "Budget berhasil disimpan." }
                .onFailure { ex -> budgetStatus.value = ex.message }
            budgetSaving.value = false
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            financeRepository.deleteBudget(id)
                .onSuccess { budgetStatus.value = "Budget berhasil dihapus." }
                .onFailure { ex -> budgetStatus.value = ex.message }
        }
    }

    fun setSavingFilter(month: String, year: String) {
        savingMonth.value = month
        savingYear.value = year
    }

    fun addSavingGoal(
        title: String,
        targetAmount: Long,
        currentAmount: Long,
        deadline: String?,
        note: String,
        onSuccess: () -> Unit
    ) {
        if (title.isBlank() || targetAmount < 0L || currentAmount < 0L) {
            savingStatus.value = "Nama saving goal wajib diisi dan nominal tidak boleh negatif."
            return
        }
        if (!deadline.isNullOrBlank() && DateUtils.parseLocalDate(deadline) == null) {
            savingStatus.value = "Format tanggal target harus YYYY-MM-DD."
            return
        }
        viewModelScope.launch {
            savingBusy.value = true
            savingStatus.value = null
            financeRepository.addSaving(
                SavingGoal(
                    id = "",
                    title = title.trim(),
                    targetAmount = targetAmount,
                    currentAmount = currentAmount,
                    deadline = deadline?.takeIf { it.isNotBlank() },
                    note = note.trim()
                )
            ).onSuccess {
                savingStatus.value = "Saving goal berhasil ditambahkan."
                onSuccess()
            }.onFailure { ex -> savingStatus.value = ex.message }
            savingBusy.value = false
        }
    }

    fun updateSavingGoal(goal: SavingGoal, onSuccess: () -> Unit) {
        if (goal.title.isBlank() || goal.targetAmount < 0L || goal.currentAmount < 0L) {
            savingStatus.value = "Nama saving goal wajib diisi dan nominal tidak boleh negatif."
            return
        }
        if (!goal.deadline.isNullOrBlank() && DateUtils.parseLocalDate(goal.deadline) == null) {
            savingStatus.value = "Format tanggal target harus YYYY-MM-DD."
            return
        }
        viewModelScope.launch {
            savingBusy.value = true
            savingStatus.value = null
            financeRepository.updateSaving(goal)
                .onSuccess {
                    savingStatus.value = "Saving goal berhasil diperbarui."
                    onSuccess()
                }
                .onFailure { ex -> savingStatus.value = ex.message }
            savingBusy.value = false
        }
    }

    fun deleteSavingGoal(id: String) {
        viewModelScope.launch {
            financeRepository.deleteSaving(id)
                .onSuccess { savingStatus.value = "Saving goal berhasil dihapus." }
                .onFailure { ex -> savingStatus.value = ex.message }
        }
    }
}
