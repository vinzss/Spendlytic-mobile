package com.spendlytic.mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

// === AUTH ===
data class LoginRequest(val email: String, val password: String)
data class RegisterRequest(val name: String, val email: String, val password: String)
data class SendOtpRequest(val email: String, val locale: String = "id")
data class VerifyOtpRequest(val email: String, val otp: String)
data class ResetPasswordRequest(val email: String, val otp: String, val newPassword: String)
data class ChangePasswordRequest(val oldPassword: String, val newPassword: String)
data class ContactRequest(val name: String, val email: String, val description: String)

data class UserDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class LoginDataDto(
    @SerializedName("accessToken") val accessToken: String? = null,
    @SerializedName("user") val user: UserDto? = null
)

// === TRANSACTIONS (INCOME / EXPENSE) ===
data class TransactionRequest(
    val title: String,
    val amount: Long,
    val date: String,
    val category: String,
    val note: String = ""
)

data class TransactionDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("amount") val amount: Double? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("note") val note: String? = null
)

data class ScannedItemDto(
    @SerializedName("title") val title: String? = null,
    @SerializedName("amount") val amount: Any? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("note") val note: String? = null,
    @SerializedName("scanStatus") val scanStatus: String? = null
)

data class ReceiptScanDataDto(
    @SerializedName("items") val items: List<ScannedItemDto>? = null
)

// === BUDGETS ===
data class BudgetRequest(
    val category: String,
    val month: String,
    val year: String,
    val budgetDate: String,
    val plannedAmount: Long,
    val usedAmount: Long,
    val note: String = ""
)

data class ApplyAiBudgetRequest(
    val month: String,
    val year: String,
    val recommendations: Map<String, Long>
)

data class BudgetDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("month") val month: String? = null,
    @SerializedName("year") val year: String? = null,
    @SerializedName("budget_date") val budgetDate: String? = null,
    @SerializedName("planned_amount") val plannedAmount: Double? = null,
    @SerializedName("used_amount") val usedAmount: Double? = null,
    @SerializedName("ai_amount") val aiAmount: Double? = null,
    @SerializedName("ai_percentage") val aiPercentage: Double? = null,
    @SerializedName("note") val note: String? = null
)

// === SAVINGS ===
data class SavingRequest(
    val title: String,
    val category: String = "catatan",
    val targetAmount: Long,
    val currentAmount: Long,
    val deadline: String? = null,
    val note: String = ""
)

data class SavingDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("target_amount") val targetAmount: Double? = null,
    @SerializedName("current_amount") val currentAmount: Double? = null,
    @SerializedName("deadline") val deadline: String? = null,
    @SerializedName("note") val note: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class SavingsListDataDto(
    @SerializedName("items") val items: List<SavingDto>? = null
)

// === AI ANALYSIS & HISTORY ===
data class AnalyzeRequest(
    val month: String,
    val year: String,
    val language: String = "id"
)

data class AnalysisDatasetDto(
    @SerializedName("Income") val income: Double? = null,
    @SerializedName("HousingExpense") val housingExpense: Double? = null,
    @SerializedName("TransportationExpense") val transportationExpense: Double? = null,
    @SerializedName("FoodExpense") val foodExpense: Double? = null,
    @SerializedName("UtilitiesExpense") val utilitiesExpense: Double? = null,
    @SerializedName("EntertainmentExpense") val entertainmentExpense: Double? = null,
    @SerializedName("Savings") val savings: Double? = null,
    @SerializedName("HousingBudget") val housingBudget: Double? = null,
    @SerializedName("TransportationBudget") val transportationBudget: Double? = null,
    @SerializedName("FoodBudget") val foodBudget: Double? = null,
    @SerializedName("UtilitiesBudget") val utilitiesBudget: Double? = null,
    @SerializedName("EntertainmentBudget") val entertainmentBudget: Double? = null
)

data class AnalysisBudgetCategoryDto(
    @SerializedName("category") val category: String? = null,
    @SerializedName("plannedAmount") val plannedAmount: Double? = null,
    @SerializedName("actualAmount") val actualAmount: Double? = null,
    @SerializedName("remaining") val remaining: Double? = null,
    @SerializedName("usagePercentage") val usagePercentage: Double? = null,
    @SerializedName("status") val status: String? = null
)

data class AnalysisBudgetDto(
    @SerializedName("categories") val categories: List<AnalysisBudgetCategoryDto>? = null,
    @SerializedName("totalPlanned") val totalPlanned: Double? = null,
    @SerializedName("totalActual") val totalActual: Double? = null,
    @SerializedName("remaining") val remaining: Double? = null,
    @SerializedName("usagePercentage") val usagePercentage: Double? = null
)

data class AnalysisSavingDto(
    @SerializedName("totalTarget") val totalTarget: Double? = null,
    @SerializedName("totalSaved") val totalSaved: Double? = null,
    @SerializedName("remaining") val remaining: Double? = null,
    @SerializedName("progressPercentage") val progressPercentage: Double? = null
)

data class AnalysisResultDto(
    @SerializedName("summary") val summary: String? = null,
    @SerializedName("actualPercentage") val actualPercentage: Map<String, Double>? = null,
    @SerializedName("aiRecommendation") val aiRecommendation: Map<String, Double>? = null,
    @SerializedName("budgetAnalysis") val budgetAnalysis: AnalysisBudgetDto? = null,
    @SerializedName("savingAnalysis") val savingAnalysis: AnalysisSavingDto? = null,
    @SerializedName("predictionTotal") val predictionTotal: Double? = null,
    @SerializedName("financialStatus") val financialStatus: String? = null,
    @SerializedName("financialLevel") val financialLevel: String? = null,
    @SerializedName("savingsStatus") val savingsStatus: String? = null,
    @SerializedName("genAiEnabled") val genAiEnabled: Boolean? = null,
    @SerializedName("genAiStatus") val genAiStatus: String? = null,
    @SerializedName("genAiInsight") val genAiInsight: String? = null,
    @SerializedName("genAiError") val genAiError: String? = null,
    @SerializedName("dataset") val dataset: AnalysisDatasetDto? = null
)

data class SaveAnalysisHistoryRequest(
    val month: String,
    val year: String,
    val periodLabel: String,
    val summary: String,
    val dataset: AnalysisDatasetDto,
    val result: AnalysisResultDto
)

data class AnalysisHistoryDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("month") val month: String? = null,
    @SerializedName("year") val year: String? = null,
    @SerializedName("period_label") val periodLabel: String? = null,
    @SerializedName("summary") val summary: String? = null,
    @SerializedName("dataset") val dataset: AnalysisDatasetDto? = null,
    @SerializedName("result") val result: AnalysisResultDto? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

// === MONTHLY REPORT ===
data class ReportTotalsDto(
    @SerializedName("totalIncome") val totalIncome: Double? = null,
    @SerializedName("totalExpense") val totalExpense: Double? = null,
    @SerializedName("netBalance") val netBalance: Double? = null,
    @SerializedName("budgetUsed") val budgetUsed: Double? = null,
    @SerializedName("budgetUsagePercentage") val budgetUsagePercentage: Double? = null
)

data class ReportTopCategoryDto(
    @SerializedName("category") val category: String? = null,
    @SerializedName("amount") val amount: Double? = null,
    @SerializedName("actualAmount") val actualAmount: Double? = null
)

data class ReportCashFlowRowDto(
    @SerializedName("label") val label: String? = null,
    @SerializedName("income") val income: Double? = null,
    @SerializedName("expense") val expense: Double? = null
)

data class ReportChartDataDto(
    @SerializedName("cashFlow") val cashFlow: List<ReportCashFlowRowDto>? = null
)

data class MonthlyReportDto(
    @SerializedName("periodLabel") val periodLabel: String? = null,
    @SerializedName("totals") val totals: ReportTotalsDto? = null,
    @SerializedName("savingSummary") val savingSummary: AnalysisSavingDto? = null,
    @SerializedName("budgetAnalysis") val budgetAnalysis: AnalysisBudgetDto? = null,
    @SerializedName("topCategories") val topCategories: List<ReportTopCategoryDto>? = null,
    @SerializedName("chartData") val chartData: ReportChartDataDto? = null
)
