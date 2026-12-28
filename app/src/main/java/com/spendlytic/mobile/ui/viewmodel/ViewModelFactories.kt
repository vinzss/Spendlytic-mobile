package com.spendlytic.mobile.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.spendlytic.mobile.core.di.AppContainer

class SpendlyticViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        AuthViewModel::class.java -> AuthViewModel(container.authRepository, container.financeRepository) as T
        DashboardViewModel::class.java -> DashboardViewModel(container.financeRepository) as T
        AnalysisViewModel::class.java -> AnalysisViewModel(container.financeRepository) as T
        TransactionViewModel::class.java -> TransactionViewModel(container.financeRepository) as T
        BudgetSavingsViewModel::class.java -> BudgetSavingsViewModel(container.financeRepository) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
