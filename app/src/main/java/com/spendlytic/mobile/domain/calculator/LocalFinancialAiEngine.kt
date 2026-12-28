package com.spendlytic.mobile.domain.calculator

import com.spendlytic.mobile.core.util.CurrencyFormatter
import com.spendlytic.mobile.domain.model.*

/**
 * On-device student financial analysis engine mirroring Spendlytic's TensorFlow & GenAI
 * output contract so Analyze Dashboard works 100% standalone offline.
 */
object LocalFinancialAiEngine {

    // Recommended student allocation benchmark (% of monthly income)
    private val recommendedPct = mapOf(
        "Housing" to 25.0,
        "Food" to 30.0,
        "Transportation" to 12.0,
        "Utilities" to 8.0,
        "Entertainment" to 10.0,
        "Savings" to 15.0
    )

    fun analyze(
        month: String,
        year: String,
        incomes: List<Income>,
        expenses: List<Expense>,
        budgets: List<Budget>,
        savings: List<SavingGoal>,
        language: String = "id"
    ): AnalysisResult {
        val isEn = language.lowercase().startsWith("en")
        val dataset = DashboardCalculator.buildAnalysisDataset(incomes, expenses, budgets, savings, month, year)
        val filter = PeriodFilter(mode = PeriodMode.MONTH, month = month, year = year)
        val scopedExpenses = expenses.filter { DashboardCalculator.matchesPeriod(it.date, filter) }
        val scopedBudgets = budgets.filter { it.month.padStart(2, '0') == month.padStart(2, '0') && it.year == year }
        val scopedSavings = savings.filter { DashboardCalculator.matchesPeriod(it.deadline ?: it.createdAt, filter) }

        val budgetAnalysis = DashboardCalculator.buildBudgetAnalysis(scopedBudgets, scopedExpenses)
        val savingSummary = DashboardCalculator.buildSavingSummary(scopedSavings)

        val income = dataset.income.toDouble()
        fun pct(amount: Long): Double = if (income > 0.0) (amount.toDouble() / income) * 100.0 else 0.0

        val actualPercentage = mapOf(
            "Housing" to pct(dataset.housingExpense),
            "Transportation" to pct(dataset.transportationExpense),
            "Food" to pct(dataset.foodExpense),
            "Utilities" to pct(dataset.utilitiesExpense),
            "Entertainment" to pct(dataset.entertainmentExpense),
            "Savings" to pct(dataset.savings)
        )

        val netBalance = dataset.income - dataset.totalExpense
        val savingsRate = if (income > 0.0) maxOf(dataset.savings, 0L).toDouble() / income else 0.0
        val overBudgetCount = budgetAnalysis.categories.count { it.status == BudgetStatus.OVER_BUDGET }
        val budgetRatio = if (budgetAnalysis.totalPlanned > 0L) {
            budgetAnalysis.totalActual.toDouble() / budgetAnalysis.totalPlanned.toDouble()
        } else 0.0

        val financialStatus = when {
            netBalance > 0L -> "Surplus"
            netBalance < 0L -> "Deficit"
            else -> "Balanced"
        }
        val financialLevel = when {
            dataset.income <= 0L || netBalance < 0L || overBudgetCount >= 2 || budgetRatio > 1.0 -> "Risk"
            savingsRate >= 0.2 && budgetRatio <= 0.9 -> "Healthy"
            else -> "Watch"
        }
        val savingsStatus = when {
            savingsRate >= 0.2 -> "Good Saving"
            savingsRate > 0.0 -> "Low Saving"
            else -> "No Saving"
        }

        val overCategories = ExpenseCategory.entries.mapNotNull { cat ->
            val act = actualPercentage[cat.aiKey] ?: 0.0
            val rec = recommendedPct[cat.aiKey] ?: 0.0
            if (act > rec + 0.5) cat.aiKey to (act - rec) else null
        }.sortedByDescending { it.second }

        val summary = if (isEn) {
            "On-device financial analysis for $month/$year ($financialStatus • $financialLevel)."
        } else {
            "Analisis keuangan on-device untuk periode $month/$year ($financialStatus • $financialLevel)."
        }

        val insight = buildNarrativeInsight(
            isEn = isEn,
            dataset = dataset,
            netBalance = netBalance,
            financialLevel = financialLevel,
            overCategories = overCategories,
            savingSummary = savingSummary,
            budgetAnalysis = budgetAnalysis
        )

        val recTotalExpense = ExpenseCategory.entries.sumOf { cat ->
            val p = recommendedPct[cat.aiKey] ?: 0.0
            ((income * p) / 100.0).toLong()
        }

        return AnalysisResult(
            summary = summary,
            actualPercentage = actualPercentage,
            aiRecommendation = recommendedPct,
            budgetAnalysis = budgetAnalysis,
            savingSummary = savingSummary,
            predictionTotal = recTotalExpense,
            financialStatus = financialStatus,
            financialLevel = financialLevel,
            savingsStatus = savingsStatus,
            genAiEnabled = true,
            genAiStatus = "available",
            genAiInsight = insight,
            genAiError = "",
            dataset = dataset
        )
    }

    private fun buildNarrativeInsight(
        isEn: Boolean,
        dataset: AnalysisDataset,
        netBalance: Long,
        financialLevel: String,
        overCategories: List<Pair<String, Double>>,
        savingSummary: SavingSummary,
        budgetAnalysis: BudgetAnalysis
    ): String {
        val topRisk = overCategories.firstOrNull()
        return if (isEn) {
            buildString {
                appendLine("Condition: Your income is ${CurrencyFormatter.formatRupiah(dataset.income)} with total spending of ${CurrencyFormatter.formatRupiah(dataset.totalExpense)} (net balance ${CurrencyFormatter.formatRupiah(netBalance)}, level: $financialLevel).")
                if (topRisk != null) {
                    appendLine("Priority: Reduce ${topRisk.first} spending by around ${String.format("%.1f", topRisk.second)}% to align with optimal student benchmarks.")
                } else {
                    appendLine("Priority: All expense categories are currently within recommended allocation limits.")
                }
                appendLine("Recommendation: Keep monthly savings above 15% of income. Current budget usage is ${String.format("%.1f", budgetAnalysis.usagePercentage)}% and saving progress is ${String.format("%.1f", savingSummary.progressPercentage)}%.")
                append("Closing: Review large categories weekly to maintain a healthy student cash flow.")
            }
        } else {
            buildString {
                appendLine("Kondisi: Pemasukan periode ini sebesar ${CurrencyFormatter.formatRupiah(dataset.income)} dengan total pengeluaran ${CurrencyFormatter.formatRupiah(dataset.totalExpense)} (saldo bersih ${CurrencyFormatter.formatRupiah(netBalance)}, level: $financialLevel).")
                if (topRisk != null) {
                    appendLine("Prioritas: Fokus tekan pengeluaran kategori ${topRisk.first} sekitar ${String.format("%.1f", topRisk.second)}% agar kembali selaras dengan rekomendasi optimal mahasiswa.")
                } else {
                    appendLine("Prioritas: Seluruh kategori pengeluaran masih berada di bawah atau sesuai batas rekomendasi optimal.")
                }
                appendLine("Rekomendasi: Pertahankan alokasi tabungan minimal 15% dari pemasukan. Pemakaian budget saat ini ${String.format("%.1f", budgetAnalysis.usagePercentage)}% dan progress saving ${String.format("%.1f", savingSummary.progressPercentage)}%.")
                append("Penutup: Pantau transaksi harian secara konsisten agar arus kas bulanan tetap aman hingga akhir bulan.")
            }
        }
    }
}
