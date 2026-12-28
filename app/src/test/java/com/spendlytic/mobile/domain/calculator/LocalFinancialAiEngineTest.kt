package com.spendlytic.mobile.domain.calculator

import com.spendlytic.mobile.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFinancialAiEngineTest {

    @Test
    fun `analyze classifies healthy surplus month with Indonesian insight`() {
        val incomes = listOf(
            Income("1", "Uang Saku", 4_000_000L, "2026-04-01", IncomeCategory.SALARY)
        )
        val expenses = listOf(
            Expense("e1", "Kos", 800_000L, "2026-04-02", ExpenseCategory.HOUSING),
            Expense("e2", "Makan", 900_000L, "2026-04-05", ExpenseCategory.FOOD),
            Expense("e3", "Transport", 200_000L, "2026-04-07", ExpenseCategory.TRANSPORTATION)
        )
        val budgets = listOf(
            Budget("b1", ExpenseCategory.HOUSING, "04", "2026", plannedAmount = 1_000_000L, usedAmount = 800_000L),
            Budget("b2", ExpenseCategory.FOOD, "04", "2026", plannedAmount = 1_200_000L, usedAmount = 900_000L)
        )
        val savings = listOf(
            SavingGoal("s1", "Dana Darurat", targetAmount = 3_000_000L, currentAmount = 1_000_000L, deadline = "2026-04-28")
        )

        val result = LocalFinancialAiEngine.analyze("04", "2026", incomes, expenses, budgets, savings, "id")

        assertEquals("Surplus", result.financialStatus)
        assertEquals("Healthy", result.financialLevel)
        assertEquals("Good Saving", result.savingsStatus)
        assertEquals(20.0, result.actualPercentage["Housing"] ?: 0.0, 0.01)
        assertTrue(result.genAiEnabled)
        assertTrue(result.genAiInsight.contains("Kondisi:"))
    }

    @Test
    fun `analyze classifies deficit month as Risk with English insight`() {
        val incomes = listOf(
            Income("1", "Part Time", 1_000_000L, "2026-04-01", IncomeCategory.FREELANCE)
        )
        val expenses = listOf(
            Expense("e1", "Rent", 900_000L, "2026-04-02", ExpenseCategory.HOUSING),
            Expense("e2", "Dining", 600_000L, "2026-04-06", ExpenseCategory.FOOD)
        )

        val result = LocalFinancialAiEngine.analyze("04", "2026", incomes, expenses, emptyList(), emptyList(), "en")

        assertEquals("Deficit", result.financialStatus)
        assertEquals("Risk", result.financialLevel)
        assertEquals("No Saving", result.savingsStatus)
        assertTrue(result.genAiInsight.contains("Condition:"))
        assertTrue(result.genAiInsight.contains("Priority:"))
    }
}
