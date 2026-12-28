package com.spendlytic.mobile.domain.calculator

import com.spendlytic.mobile.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardCalculatorTest {
    @Test
    fun computesBalanceBurnRateAndBudgetStatus() {
        val incomes = listOf(Income("i1", "Uang Saku", 2_000_000, "2026-04-01", IncomeCategory.SALARY))
        val expenses = listOf(
            Expense("e1", "Makan", 600_000, "2026-04-05", ExpenseCategory.FOOD),
            Expense("e2", "Kos", 900_000, "2026-04-02", ExpenseCategory.HOUSING)
        )
        val budgets = listOf(
            Budget("b1", ExpenseCategory.FOOD, "04", "2026", "2026-04-01", 500_000, 600_000)
        )
        val savings = listOf(
            SavingGoal("s1", "Dana Darurat", "catatan", 1_000_000, 400_000, "2026-04-20")
        )

        val summary = DashboardCalculator.buildDashboardSummary(
            incomes = incomes,
            expenses = expenses,
            budgets = budgets,
            savings = savings,
            filter = PeriodFilter(mode = PeriodMode.MONTH, month = "04", year = "2026")
        )

        assertEquals(2_000_000L, summary.totalIncome)
        assertEquals(1_500_000L, summary.totalExpense)
        assertEquals(500_000L, summary.totalBalance)
        assertEquals(75.0, summary.expenseRatio, 0.01)
        assertEquals(40.0, summary.savingProgress, 0.01)
        val foodBudget = summary.budgetAnalysis.categories.first { it.category == ExpenseCategory.FOOD }
        assertEquals(BudgetStatus.OVER_BUDGET, foodBudget.status)
    }
}
