package com.spendlytic.mobile.domain.calculator

import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.domain.model.AnalysisDataset
import com.spendlytic.mobile.domain.model.Budget
import com.spendlytic.mobile.domain.model.BudgetAnalysis
import com.spendlytic.mobile.domain.model.BudgetStatus
import com.spendlytic.mobile.domain.model.CategoryBudgetSummary
import com.spendlytic.mobile.domain.model.CategorySpending
import com.spendlytic.mobile.domain.model.ChartPoint
import com.spendlytic.mobile.domain.model.DashboardSummary
import com.spendlytic.mobile.domain.model.Expense
import com.spendlytic.mobile.domain.model.ExpenseCategory
import com.spendlytic.mobile.domain.model.Income
import com.spendlytic.mobile.domain.model.PeriodFilter
import com.spendlytic.mobile.domain.model.PeriodMode
import com.spendlytic.mobile.domain.model.SavingGoal
import com.spendlytic.mobile.domain.model.SavingSummary
import com.spendlytic.mobile.domain.model.TransactionSortOption
import com.spendlytic.mobile.domain.model.UnifiedTransaction
import java.time.LocalDate

object DashboardCalculator {

    fun buildDashboardSummary(
        incomes: List<Income>,
        expenses: List<Expense>,
        budgets: List<Budget>,
        savings: List<SavingGoal>,
        filter: PeriodFilter,
        sortOption: TransactionSortOption = TransactionSortOption.LATEST,
        localeCode: String = "id"
    ): DashboardSummary {
        val filteredIncomes = incomes.filter { matchesPeriod(it.date, filter) }
        val filteredExpenses = expenses.filter { matchesPeriod(it.date, filter) }
        val filteredBudgets = budgets.filter { matchesPeriod("${it.year}-${it.month.padStart(2, '0')}-01", filter) }
        val filteredSavings = savings.filter { matchesPeriod(it.deadline ?: it.createdAt, filter) }

        val totalIncome = filteredIncomes.sumOf { it.amount }
        val totalExpense = filteredExpenses.sumOf { it.amount }
        val totalBalance = totalIncome - totalExpense
        val expenseRatio = if (totalIncome > 0L) (totalExpense.toDouble() / totalIncome) * 100.0 else 0.0
        val savingRate = if (totalIncome > 0L) (totalBalance.toDouble() / totalIncome) * 100.0 else 0.0

        val savingSummary = buildSavingSummary(filteredSavings)
        val budgetAnalysis = buildBudgetAnalysis(filteredBudgets, filteredExpenses)

        val categorySpending = ExpenseCategory.entries.map { cat ->
            val sum = filteredExpenses.filter { it.category == cat }.sumOf { it.amount }
            val pct = if (totalExpense > 0L) (sum.toDouble() / totalExpense) * 100.0 else 0.0
            CategorySpending(category = cat, amount = sum, percentage = pct)
        }.filter { it.amount > 0L }.sortedByDescending { it.amount }

        val recentSavings = filteredSavings.sortedByDescending {
            DateUtils.parseLocalDate(it.deadline ?: it.createdAt) ?: LocalDate.MIN
        }

        val recentBudgets = budgetAnalysis.categories
            .filter { it.plannedAmount > 0L || it.actualAmount > 0L }
            .sortedByDescending { it.plannedAmount }

        val unified = buildList {
            filteredIncomes.forEach {
                add(UnifiedTransaction(it.id, it.title, it.amount, it.date, it.category.apiValue, it.note, true))
            }
            filteredExpenses.forEach {
                add(UnifiedTransaction(it.id, it.title, it.amount, it.date, it.category.apiValue, it.note, false))
            }
        }
        val recentTransactions = sortTransactions(unified, sortOption).take(8)

        val cashFlow = buildCashFlowChart(incomes, expenses, filter, localeCode)
        val years = collectAvailableYears(incomes, expenses, budgets, savings)

        return DashboardSummary(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            totalBalance = totalBalance,
            expenseRatio = expenseRatio,
            savingProgress = savingSummary.progressPercentage,
            budgetUsage = budgetAnalysis.usagePercentage,
            savingSummary = savingSummary,
            budgetAnalysis = budgetAnalysis,
            categorySpending = categorySpending,
            recentSavings = recentSavings,
            recentBudgets = recentBudgets,
            recentTransactions = recentTransactions,
            cashFlowChart = cashFlow,
            earningOverviewAmount = totalBalance,
            earningOverviewSavingRate = savingRate,
            earningOverviewChart = cashFlow.map { it.copy(value = it.balance) },
            availableYears = years
        )
    }

    fun buildSavingSummary(savings: List<SavingGoal>): SavingSummary {
        val totalTarget = savings.sumOf { it.targetAmount }
        val totalSaved = savings.sumOf { it.currentAmount }
        val remaining = maxOf(totalTarget - totalSaved, 0L)
        val progress = if (totalTarget > 0L) (totalSaved.toDouble() / totalTarget) * 100.0 else 0.0
        return SavingSummary(totalTarget, totalSaved, remaining, progress)
    }

    fun buildBudgetAnalysis(budgets: List<Budget>, expenses: List<Expense>): BudgetAnalysis {
        val plannedByCategory = budgets.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.plannedAmount } }

        val categories = ExpenseCategory.entries.map { category ->
            val planned = plannedByCategory[category] ?: 0L
            val actual = expenses.filter { it.category == category }.sumOf { it.amount }
            val usage = if (planned > 0L) (actual.toDouble() / planned) * 100.0 else 0.0
            val status = when {
                planned <= 0L -> BudgetStatus.NOT_SET
                actual > planned -> BudgetStatus.OVER_BUDGET
                actual >= planned * 0.8 -> BudgetStatus.NEAR_LIMIT
                else -> BudgetStatus.SAFE
            }
            CategoryBudgetSummary(
                category = category,
                plannedAmount = planned,
                actualAmount = actual,
                remaining = maxOf(planned - actual, 0L),
                usagePercentage = usage,
                status = status
            )
        }
        val totalPlanned = categories.sumOf { it.plannedAmount }
        val totalActual = categories.sumOf { it.actualAmount }
        val usage = if (totalPlanned > 0L) (totalActual.toDouble() / totalPlanned) * 100.0 else 0.0
        return BudgetAnalysis(
            categories = categories,
            totalPlanned = totalPlanned,
            totalActual = totalActual,
            remaining = maxOf(totalPlanned - totalActual, 0L),
            usagePercentage = usage
        )
    }

    fun buildAnalysisDataset(
        incomes: List<Income>,
        expenses: List<Expense>,
        budgets: List<Budget>,
        savings: List<SavingGoal>,
        month: String,
        year: String
    ): AnalysisDataset {
        val filter = PeriodFilter(mode = PeriodMode.MONTH, month = month, year = year)
        val scopedIncomes = incomes.filter { matchesPeriod(it.date, filter) }
        val scopedExpenses = expenses.filter { matchesPeriod(it.date, filter) }
        val scopedSavings = savings.filter { matchesPeriod(it.deadline ?: it.createdAt, filter) }
        val scopedBudgets = budgets.filter {
            it.month.padStart(2, '0') == month.padStart(2, '0') && it.year == year
        }

        val incomeTotal = scopedIncomes.sumOf { it.amount }
        fun sumExp(cat: ExpenseCategory) = scopedExpenses.filter { it.category == cat }.sumOf { it.amount }
        fun sumBud(cat: ExpenseCategory) = scopedBudgets.filter { it.category == cat }.sumOf { it.plannedAmount }

        val housingExp = sumExp(ExpenseCategory.HOUSING)
        val transportExp = sumExp(ExpenseCategory.TRANSPORTATION)
        val foodExp = sumExp(ExpenseCategory.FOOD)
        val utilExp = sumExp(ExpenseCategory.UTILITIES)
        val entExp = sumExp(ExpenseCategory.ENTERTAINMENT)
        val totalExp = housingExp + transportExp + foodExp + utilExp + entExp

        val savingSummary = buildSavingSummary(scopedSavings)
        val savingsVal = if (savingSummary.totalSaved > 0L) savingSummary.totalSaved else incomeTotal - totalExp

        return AnalysisDataset(
            income = incomeTotal,
            housingExpense = housingExp,
            transportationExpense = transportExp,
            foodExpense = foodExp,
            utilitiesExpense = utilExp,
            entertainmentExpense = entExp,
            savings = savingsVal,
            housingBudget = sumBud(ExpenseCategory.HOUSING),
            transportationBudget = sumBud(ExpenseCategory.TRANSPORTATION),
            foodBudget = sumBud(ExpenseCategory.FOOD),
            utilitiesBudget = sumBud(ExpenseCategory.UTILITIES),
            entertainmentBudget = sumBud(ExpenseCategory.ENTERTAINMENT)
        )
    }

    fun matchesPeriod(rawDate: String?, filter: PeriodFilter): Boolean {
        if (filter.mode == PeriodMode.ALL_YEARS) return true
        val date = DateUtils.parseLocalDate(rawDate) ?: return false
        return when (filter.mode) {
            PeriodMode.ALL_YEARS -> true
            PeriodMode.YEAR -> filter.year.toIntOrNull()?.let { date.year == it } ?: true
            PeriodMode.MONTH -> {
                val y = filter.year.toIntOrNull()
                val m = filter.month.toIntOrNull()
                (y == null || date.year == y) && (m == null || date.monthValue == m)
            }
            PeriodMode.YEAR_RANGE -> {
                val startY = filter.startYear.toIntOrNull() ?: date.year
                val endY = filter.endYear.toIntOrNull() ?: date.year
                date.year in minOf(startY, endY)..maxOf(startY, endY)
            }
            PeriodMode.MONTH_RANGE -> {
                val y = filter.year.toIntOrNull() ?: date.year
                val sm = filter.startMonth.toIntOrNull() ?: 1
                val em = filter.endMonth.toIntOrNull() ?: 12
                if (date.year != y) false
                else if (sm == em) {
                    val endDay = filter.endDay.toIntOrNull() ?: 31
                    date.monthValue == sm && date.dayOfMonth <= endDay
                } else {
                    date.monthValue in minOf(sm, em)..maxOf(sm, em)
                }
            }
            PeriodMode.DATE_RANGE -> {
                val start = DateUtils.parseLocalDate(filter.startDate) ?: return true
                val end = DateUtils.parseLocalDate(filter.endDate) ?: start
                !date.isBefore(start) && !date.isAfter(end)
            }
        }
    }

    fun sortTransactions(
        list: List<UnifiedTransaction>,
        sort: TransactionSortOption
    ): List<UnifiedTransaction> = when (sort) {
        TransactionSortOption.LATEST -> list.sortedByDescending { DateUtils.parseLocalDate(it.date) ?: LocalDate.MIN }
        TransactionSortOption.OLDEST -> list.sortedBy { DateUtils.parseLocalDate(it.date) ?: LocalDate.MAX }
        TransactionSortOption.HIGHEST -> list.sortedByDescending { it.amount }
        TransactionSortOption.LOWEST -> list.sortedBy { it.amount }
    }

    private fun buildCashFlowChart(
        incomes: List<Income>,
        expenses: List<Expense>,
        filter: PeriodFilter,
        localeCode: String
    ): List<ChartPoint> {
        return when (filter.mode) {
            PeriodMode.ALL_YEARS -> {
                val years = collectAvailableYears(incomes, expenses, emptyList(), emptyList())
                years.map { y ->
                    val inc = incomes.filter { DateUtils.parseLocalDate(it.date)?.year == y }.sumOf { it.amount }
                    val exp = expenses.filter { DateUtils.parseLocalDate(it.date)?.year == y }.sumOf { it.amount }
                    ChartPoint(label = y.toString(), income = inc, expense = exp)
                }
            }
            PeriodMode.YEAR, PeriodMode.MONTH_RANGE -> {
                val y = filter.year.toIntOrNull() ?: LocalDate.now().year
                val startM = if (filter.mode == PeriodMode.MONTH_RANGE) filter.startMonth.toIntOrNull() ?: 1 else 1
                val endM = if (filter.mode == PeriodMode.MONTH_RANGE) filter.endMonth.toIntOrNull() ?: 12 else 12
                (minOf(startM, endM)..maxOf(startM, endM)).map { m ->
                    val inc = incomes.filter {
                        val d = DateUtils.parseLocalDate(it.date); d?.year == y && d.monthValue == m
                    }.sumOf { it.amount }
                    val exp = expenses.filter {
                        val d = DateUtils.parseLocalDate(it.date); d?.year == y && d.monthValue == m
                    }.sumOf { it.amount }
                    ChartPoint(label = DateUtils.monthShortLabel(m, localeCode), income = inc, expense = exp)
                }
            }
            PeriodMode.MONTH -> {
                val y = filter.year.toIntOrNull() ?: LocalDate.now().year
                val m = filter.month.toIntOrNull() ?: LocalDate.now().monthValue
                val days = DateUtils.daysInMonth(y, m)
                (1..days).map { day ->
                    val inc = incomes.filter {
                        val d = DateUtils.parseLocalDate(it.date)
                        d?.year == y && d.monthValue == m && d.dayOfMonth == day
                    }.sumOf { it.amount }
                    val exp = expenses.filter {
                        val d = DateUtils.parseLocalDate(it.date)
                        d?.year == y && d.monthValue == m && d.dayOfMonth == day
                    }.sumOf { it.amount }
                    ChartPoint(label = day.toString(), income = inc, expense = exp)
                }
            }
            PeriodMode.YEAR_RANGE -> {
                val sy = filter.startYear.toIntOrNull() ?: LocalDate.now().year
                val ey = filter.endYear.toIntOrNull() ?: sy
                (minOf(sy, ey)..maxOf(sy, ey)).map { y ->
                    val inc = incomes.filter { DateUtils.parseLocalDate(it.date)?.year == y }.sumOf { it.amount }
                    val exp = expenses.filter { DateUtils.parseLocalDate(it.date)?.year == y }.sumOf { it.amount }
                    ChartPoint(label = y.toString(), income = inc, expense = exp)
                }
            }
            PeriodMode.DATE_RANGE -> {
                val start = DateUtils.parseLocalDate(filter.startDate) ?: LocalDate.now().withDayOfMonth(1)
                val end = DateUtils.parseLocalDate(filter.endDate) ?: LocalDate.now()
                val points = mutableListOf<ChartPoint>()
                var cursor = start
                var guard = 0
                while (!cursor.isAfter(end) && guard < 62) {
                    val cur = cursor
                    val inc = incomes.filter { DateUtils.parseLocalDate(it.date) == cur }.sumOf { it.amount }
                    val exp = expenses.filter { DateUtils.parseLocalDate(it.date) == cur }.sumOf { it.amount }
                    points += ChartPoint(label = "${cur.dayOfMonth}/${cur.monthValue}", income = inc, expense = exp)
                    cursor = cursor.plusDays(1)
                    guard++
                }
                points
            }
        }
    }

    private fun collectAvailableYears(
        incomes: List<Income>,
        expenses: List<Expense>,
        budgets: List<Budget>,
        savings: List<SavingGoal>
    ): List<Int> {
        val set = mutableSetOf<Int>()
        incomes.forEach { DateUtils.parseLocalDate(it.date)?.year?.let(set::add) }
        expenses.forEach { DateUtils.parseLocalDate(it.date)?.year?.let(set::add) }
        budgets.forEach { it.year.toIntOrNull()?.let(set::add) }
        savings.forEach { DateUtils.parseLocalDate(it.deadline ?: it.createdAt)?.year?.let(set::add) }
        if (set.isEmpty()) set.add(LocalDate.now().year)
        return set.sorted()
    }
}
