package com.spendlytic.mobile.core.network

import com.spendlytic.mobile.data.remote.dto.*
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface SpendlyticApiService {

    // === AUTH ===
    @POST("login")
    suspend fun login(@Body body: LoginRequest): Response<ApiResponse<LoginDataDto>>

    @POST("register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiResponse<Unit>>

    @GET("users/me")
    suspend fun getMe(): Response<ApiResponse<UserDto>>

    @POST("send-otp")
    suspend fun sendOtp(@Body body: SendOtpRequest): Response<ApiResponse<Unit>>

    @POST("verify-otp")
    suspend fun verifyOtp(@Body body: VerifyOtpRequest): Response<ApiResponse<Unit>>

    @POST("forgot-password")
    suspend fun forgotPassword(@Body body: SendOtpRequest): Response<ApiResponse<Unit>>

    @POST("reset-password")
    suspend fun resetPassword(@Body body: ResetPasswordRequest): Response<ApiResponse<Unit>>

    @POST("change-password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): Response<ApiResponse<Unit>>

    // === INCOMES ===
    @GET("incomes")
    suspend fun getIncomes(): Response<ApiResponse<List<TransactionDto>>>

    @POST("incomes")
    suspend fun addIncome(@Body body: TransactionRequest): Response<ApiResponse<TransactionDto>>

    @PUT("incomes/{id}")
    suspend fun updateIncome(@Path("id") id: String, @Body body: TransactionRequest): Response<ApiResponse<TransactionDto>>

    @DELETE("incomes/{id}")
    suspend fun deleteIncome(@Path("id") id: String): Response<ApiResponse<Unit>>

    // === EXPENSES + OCR ===
    @GET("expenses")
    suspend fun getExpenses(): Response<ApiResponse<List<TransactionDto>>>

    @POST("expenses")
    suspend fun addExpense(@Body body: TransactionRequest): Response<ApiResponse<TransactionDto>>

    @PUT("expenses/{id}")
    suspend fun updateExpense(@Path("id") id: String, @Body body: TransactionRequest): Response<ApiResponse<TransactionDto>>

    @DELETE("expenses/{id}")
    suspend fun deleteExpense(@Path("id") id: String): Response<ApiResponse<Unit>>

    @Multipart
    @POST("expenses/scan-receipt")
    suspend fun scanExpenseReceipt(@Part receipt: MultipartBody.Part): Response<ApiResponse<ReceiptScanDataDto>>

    // === BUDGETS ===
    @GET("budgets")
    suspend fun getBudgets(
        @Query("month") month: String? = null,
        @Query("year") year: String? = null
    ): Response<ApiResponse<List<BudgetDto>>>

    @POST("budgets")
    suspend fun saveBudget(@Body body: BudgetRequest): Response<ApiResponse<BudgetDto>>

    @PUT("budgets/{id}")
    suspend fun updateBudget(@Path("id") id: String, @Body body: BudgetRequest): Response<ApiResponse<BudgetDto>>

    @DELETE("budgets/{id}")
    suspend fun deleteBudget(@Path("id") id: String): Response<ApiResponse<Unit>>

    @POST("budgets/apply-ai")
    suspend fun applyAiBudgets(@Body body: ApplyAiBudgetRequest): Response<ApiResponse<List<BudgetDto>>>

    // === SAVINGS ===
    @GET("savings")
    suspend fun getSavings(): Response<ApiResponse<SavingsListDataDto>>

    @POST("savings")
    suspend fun addSaving(@Body body: SavingRequest): Response<ApiResponse<SavingDto>>

    @PUT("savings/{id}")
    suspend fun updateSaving(@Path("id") id: String, @Body body: SavingRequest): Response<ApiResponse<SavingDto>>

    @DELETE("savings/{id}")
    suspend fun deleteSaving(@Path("id") id: String): Response<ApiResponse<Unit>>

    // === AI ANALYSIS & HISTORY ===
    @POST("analysis/analyze")
    suspend fun analyzeFinance(@Body body: AnalyzeRequest): Response<ApiResponse<AnalysisResultDto>>

    @GET("analysis/history")
    suspend fun getAnalysisHistory(): Response<ApiResponse<List<AnalysisHistoryDto>>>

    @POST("analysis/history")
    suspend fun saveAnalysisHistory(@Body body: SaveAnalysisHistoryRequest): Response<ApiResponse<AnalysisHistoryDto>>

    @DELETE("analysis/history/{id}")
    suspend fun deleteAnalysisHistory(@Path("id") id: String): Response<ApiResponse<Unit>>

    // === REPORTS & CONTACT ===
    @GET("reports/monthly")
    suspend fun getMonthlyReport(@QueryMap params: Map<String, String>): Response<ApiResponse<MonthlyReportDto>>

    @GET("reports/export.csv")
    suspend fun exportMonthlyReportCsv(@QueryMap params: Map<String, String>): Response<ResponseBody>

    @POST("contact")
    suspend fun sendContactMessage(@Body body: ContactRequest): Response<ApiResponse<Unit>>
}
