package com.spendlytic.mobile.domain.model

enum class IncomeCategory(val apiValue: String) {
    SALARY("salary"),
    FREELANCE("freelance"),
    INVESTMENT("investment"),
    GIFT("gift"),
    OTHER("other");

    companion object {
        fun fromApi(value: String?): IncomeCategory =
            entries.find { it.apiValue.equals(value?.trim(), ignoreCase = true) } ?: OTHER
    }
}

enum class ExpenseCategory(val apiValue: String, val aiKey: String) {
    HOUSING("housing", "Housing"),
    TRANSPORTATION("transportation", "Transportation"),
    FOOD("food", "Food"),
    UTILITIES("utilities", "Utilities"),
    ENTERTAINMENT("entertainment", "Entertainment");

    companion object {
        private val aliases = mapOf(
            "housing" to HOUSING, "house" to HOUSING, "rent" to HOUSING, "sewa" to HOUSING,
            "transportation" to TRANSPORTATION, "transport" to TRANSPORTATION, "fuel" to TRANSPORTATION, "parking" to TRANSPORTATION,
            "food" to FOOD, "food & beverage" to FOOD, "food and beverage" to FOOD,
            "makanan & minuman" to FOOD, "makanan dan minuman" to FOOD, "groceries" to FOOD,
            "grocery" to FOOD, "restaurant" to FOOD, "cafe" to FOOD,
            "utilities" to UTILITIES, "utility" to UTILITIES, "bills" to UTILITIES,
            "bill" to UTILITIES, "electricity" to UTILITIES, "internet" to UTILITIES,
            "entertainment" to ENTERTAINMENT, "movie" to ENTERTAINMENT, "game" to ENTERTAINMENT,
        )

        fun fromApi(value: String?): ExpenseCategory =
            aliases[value?.trim()?.lowercase().orEmpty()] ?: FOOD
    }
}

enum class BudgetStatus {
    SAFE,
    NEAR_LIMIT,
    OVER_BUDGET,
    NOT_SET
}

enum class PeriodMode(val apiValue: String) {
    ALL_YEARS("allYears"),
    YEAR("year"),
    YEAR_RANGE("yearRange"),
    MONTH("month"),
    MONTH_RANGE("monthRange"),
    DATE_RANGE("dateRange")
}

enum class TimeFilter(val key: String) {
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    YEARLY("yearly")
}

enum class TransactionSortOption {
    LATEST,
    OLDEST,
    HIGHEST,
    LOWEST
}

data class User(
    val id: String,
    val name: String,
    val email: String,
    val createdAt: String? = null
)

data class Income(
    val id: String,
    val title: String,
    val amount: Long,
    val date: String,
    val category: IncomeCategory,
    val note: String = ""
)

data class Expense(
    val id: String,
    val title: String,
    val amount: Long,
    val date: String,
    val category: ExpenseCategory,
    val note: String = "",
    val scanStatus: String? = null
)

data class Budget(
    val id: String,
    val category: ExpenseCategory,
    val month: String,
    val year: String,
    val budgetDate: String? = null,
    val plannedAmount: Long,
    val usedAmount: Long,
    val aiAmount: Long = 0L,
    val aiPercentage: Double = 0.0,
    val note: String = ""
) {
    fun usagePercentage(): Double =
        if (plannedAmount > 0L) (usedAmount.toDouble() / plannedAmount.toDouble()) * 100.0 else 0.0

    fun status(): BudgetStatus = when {
        plannedAmount <= 0L -> BudgetStatus.NOT_SET
        usedAmount > plannedAmount -> BudgetStatus.OVER_BUDGET
        usedAmount >= plannedAmount * 0.8 -> BudgetStatus.NEAR_LIMIT
        else -> BudgetStatus.SAFE
    }
}

data class SavingGoal(
    val id: String,
    val title: String,
    val category: String = "catatan",
    val targetAmount: Long,
    val currentAmount: Long,
    val deadline: String? = null,
    val note: String = "",
    val createdAt: String? = null
) {
    fun remaining(): Long = maxOf(targetAmount - currentAmount, 0L)

    fun progressPercentage(): Double =
        if (targetAmount > 0L) (currentAmount.toDouble() / targetAmount.toDouble()) * 100.0 else 0.0
}

data class PeriodFilter(
    val mode: PeriodMode = PeriodMode.ALL_YEARS,
    val year: String = "",
    val month: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val startMonth: String = "01",
    val endMonth: String = "12",
    val endDay: String = "",
    val startYear: String = "",
    val endYear: String = ""
) {
    fun toQueryMap(): Map<String, String> = buildMap {
        put("mode", mode.apiValue)
        if (year.isNotBlank()) put("year", year)
        if (month.isNotBlank()) put("month", month)
        if (startDate.isNotBlank()) put("startDate", startDate)
        if (endDate.isNotBlank()) put("endDate", endDate)
        if (mode == PeriodMode.MONTH_RANGE) {
            if (startMonth.isNotBlank()) put("startMonth", startMonth)
            if (endMonth.isNotBlank()) put("endMonth", endMonth)
            if (endDay.isNotBlank()) put("endDay", endDay)
        }
        if (mode == PeriodMode.YEAR_RANGE) {
            if (startYear.isNotBlank()) put("startYear", startYear)
            if (endYear.isNotBlank()) put("endYear", endYear)
        }
    }
}

data class UnifiedTransaction(
    val id: String,
    val title: String,
    val amount: Long,
    val date: String,
    val category: String,
    val note: String,
    val isIncome: Boolean
)

data class ChartPoint(
    val label: String,
    val income: Long = 0L,
    val expense: Long = 0L,
    val value: Long = 0L
) {
    val balance: Long get() = income - expense
}

data class CategorySpending(
    val category: ExpenseCategory,
    val amount: Long,
    val percentage: Double
)

data class CategoryBudgetSummary(
    val category: ExpenseCategory,
    val plannedAmount: Long,
    val actualAmount: Long,
    val remaining: Long,
    val usagePercentage: Double,
    val status: BudgetStatus
)

data class SavingSummary(
    val totalTarget: Long = 0L,
    val totalSaved: Long = 0L,
    val remaining: Long = 0L,
    val progressPercentage: Double = 0.0
)

data class BudgetAnalysis(
    val categories: List<CategoryBudgetSummary> = emptyList(),
    val totalPlanned: Long = 0L,
    val totalActual: Long = 0L,
    val remaining: Long = 0L,
    val usagePercentage: Double = 0.0
)

data class AnalysisDataset(
    val income: Long = 0L,
    val housingExpense: Long = 0L,
    val transportationExpense: Long = 0L,
    val foodExpense: Long = 0L,
    val utilitiesExpense: Long = 0L,
    val entertainmentExpense: Long = 0L,
    val savings: Long = 0L,
    val housingBudget: Long = 0L,
    val transportationBudget: Long = 0L,
    val foodBudget: Long = 0L,
    val utilitiesBudget: Long = 0L,
    val entertainmentBudget: Long = 0L
) {
    val totalExpense: Long
        get() = housingExpense + transportationExpense + foodExpense + utilitiesExpense + entertainmentExpense

    fun expenseFor(category: ExpenseCategory): Long = when (category) {
        ExpenseCategory.HOUSING -> housingExpense
        ExpenseCategory.TRANSPORTATION -> transportationExpense
        ExpenseCategory.FOOD -> foodExpense
        ExpenseCategory.UTILITIES -> utilitiesExpense
        ExpenseCategory.ENTERTAINMENT -> entertainmentExpense
    }
}

data class AnalysisResult(
    val summary: String = "",
    val actualPercentage: Map<String, Double> = emptyMap(),
    val aiRecommendation: Map<String, Double> = emptyMap(),
    val budgetAnalysis: BudgetAnalysis = BudgetAnalysis(),
    val savingSummary: SavingSummary = SavingSummary(),
    val predictionTotal: Long = 0L,
    val financialStatus: String = "Balanced",
    val financialLevel: String = "Watch",
    val savingsStatus: String = "No Saving",
    val genAiEnabled: Boolean = false,
    val genAiStatus: String = "disabled",
    val genAiInsight: String = "",
    val genAiError: String = "",
    val dataset: AnalysisDataset = AnalysisDataset()
)

data class AnalysisHistory(
    val id: String,
    val month: String,
    val year: String,
    val periodLabel: String,
    val summary: String,
    val createdAt: String,
    val dataset: AnalysisDataset,
    val result: AnalysisResult
)

data class MonthlyReport(
    val periodLabel: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val netBalance: Long,
    val budgetUsed: Long,
    val budgetUsagePercentage: Double,
    val savingSummary: SavingSummary,
    val budgetAnalysis: BudgetAnalysis,
    val topCategories: List<CategorySpending>,
    val cashFlow: List<ChartPoint>
)

data class DashboardSummary(
    val totalIncome: Long,
    val totalExpense: Long,
    val totalBalance: Long,
    val expenseRatio: Double,
    val savingProgress: Double,
    val budgetUsage: Double,
    val savingSummary: SavingSummary,
    val budgetAnalysis: BudgetAnalysis,
    val categorySpending: List<CategorySpending>,
    val recentSavings: List<SavingGoal>,
    val recentBudgets: List<CategoryBudgetSummary>,
    val recentTransactions: List<UnifiedTransaction>,
    val cashFlowChart: List<ChartPoint>,
    val earningOverviewAmount: Long,
    val earningOverviewSavingRate: Double,
    val earningOverviewChart: List<ChartPoint>,
    val availableYears: List<Int>
)
