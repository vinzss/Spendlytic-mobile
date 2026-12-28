package com.spendlytic.mobile.data.repository

import com.google.gson.Gson
import com.spendlytic.mobile.core.network.ApiResponse
import com.spendlytic.mobile.core.network.SpendlyticApiService
import com.spendlytic.mobile.core.util.AmountParser
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.data.local.*
import com.spendlytic.mobile.data.remote.dto.*
import com.spendlytic.mobile.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Response
import java.io.File
import java.util.UUID

class FinanceRepository(
    private val api: SpendlyticApiService,
    private val db: SpendlyticDatabase
) {
    private val gson = Gson()

    // === OBSERVE ROOM CACHE ===
    fun observeIncomes(): Flow<List<Income>> =
        db.incomeDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeExpenses(): Flow<List<Expense>> =
        db.expenseDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeBudgets(): Flow<List<Budget>> =
        db.budgetDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeSavings(): Flow<List<SavingGoal>> =
        db.savingDao().observeAll().map { list -> list.map { it.toDomain() } }

    // === SYNC FROM BACKEND ===
    suspend fun refreshAll(): Result<Unit> = runCatching {
        refreshIncomes().getOrThrow()
        refreshExpenses().getOrThrow()
        refreshBudgets().getOrThrow()
        refreshSavings().getOrThrow()
    }

    suspend fun refreshIncomes(): Result<List<Income>> = runCatching {
        val resp = api.getIncomes()
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memuat pemasukan.") ?: "Gagal memuat pemasukan.")
        }
        val items = (body.data ?: emptyList()).map { it.toIncome() }
        db.incomeDao().replaceAll(items.map(IncomeEntity::fromDomain))
        items
    }

    suspend fun refreshExpenses(): Result<List<Expense>> = runCatching {
        val resp = api.getExpenses()
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memuat pengeluaran.") ?: "Gagal memuat pengeluaran.")
        }
        val items = (body.data ?: emptyList()).map { it.toExpense() }
        db.expenseDao().replaceAll(items.map(ExpenseEntity::fromDomain))
        items
    }

    suspend fun refreshBudgets(month: String? = null, year: String? = null): Result<List<Budget>> = runCatching {
        val resp = api.getBudgets(month, year)
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memuat budget.") ?: "Gagal memuat budget.")
        }
        val items = (body.data ?: emptyList()).map { it.toDomain() }
        if (month == null && year == null) {
            db.budgetDao().replaceAll(items.map(BudgetEntity::fromDomain))
        } else {
            db.budgetDao().insertAll(items.map(BudgetEntity::fromDomain))
        }
        items
    }

    suspend fun refreshSavings(): Result<List<SavingGoal>> = runCatching {
        val resp = api.getSavings()
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memuat simpanan.") ?: "Gagal memuat simpanan.")
        }
        val items = (body.data?.items ?: emptyList()).map { it.toDomain() }
        db.savingDao().replaceAll(items.map(SavingEntity::fromDomain))
        items
    }

    // === INCOMES CRUD ===
    suspend fun addIncomes(items: List<Income>): Result<Unit> = runCatching {
        for (item in items) {
            val resp = api.addIncome(
                TransactionRequest(item.title, item.amount, item.date, item.category.apiValue, item.note)
            )
            val body = parseBody(resp)
            if (!resp.isSuccessful || body?.isSuccess != true) {
                error(body?.errorMessage("Gagal menambahkan pemasukan.") ?: "Gagal menambahkan pemasukan.")
            }
        }
        refreshIncomes().getOrThrow()
    }

    suspend fun updateIncome(item: Income): Result<Unit> = runCatching {
        val resp = api.updateIncome(
            item.id,
            TransactionRequest(item.title, item.amount, item.date, item.category.apiValue, item.note)
        )
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memperbarui pemasukan.") ?: "Gagal memperbarui pemasukan.")
        }
        refreshIncomes().getOrThrow()
    }

    suspend fun deleteIncome(id: String): Result<Unit> = runCatching {
        val resp = api.deleteIncome(id)
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal menghapus pemasukan.") ?: "Gagal menghapus pemasukan.")
        }
        db.incomeDao().deleteById(id)
    }

    // === EXPENSES CRUD + OCR ===
    suspend fun addExpenses(items: List<Expense>): Result<Unit> = runCatching {
        for (item in items) {
            val resp = api.addExpense(
                TransactionRequest(item.title, item.amount, item.date, item.category.apiValue, item.note)
            )
            val body = parseBody(resp)
            if (!resp.isSuccessful || body?.isSuccess != true) {
                error(body?.errorMessage("Gagal menambahkan pengeluaran.") ?: "Gagal menambahkan pengeluaran.")
            }
        }
        refreshExpenses().getOrThrow()
    }

    suspend fun updateExpense(item: Expense): Result<Unit> = runCatching {
        val resp = api.updateExpense(
            item.id,
            TransactionRequest(item.title, item.amount, item.date, item.category.apiValue, item.note)
        )
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memperbarui pengeluaran.") ?: "Gagal memperbarui pengeluaran.")
        }
        refreshExpenses().getOrThrow()
    }

    suspend fun deleteExpense(id: String): Result<Unit> = runCatching {
        val resp = api.deleteExpense(id)
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal menghapus pengeluaran.") ?: "Gagal menghapus pengeluaran.")
        }
        db.expenseDao().deleteById(id)
    }

    suspend fun scanReceipt(sanitizedFile: File): Result<List<Expense>> = runCatching {
        val requestBody = sanitizedFile.asRequestBody("image/jpeg".toMediaType())
        val part = MultipartBody.Part.createFormData("receipt", sanitizedFile.name, requestBody)
        val resp = api.scanExpenseReceipt(part)
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memindai struk pengeluaran.") ?: "Gagal memindai struk.")
        }
        val rawItems = body.data?.items.orEmpty()
        if (rawItems.isEmpty()) {
            listOf(
                Expense(
                    id = UUID.randomUUID().toString(),
                    title = "Pengeluaran dari Struk",
                    amount = 0L,
                    date = DateUtils.todayIso(),
                    category = ExpenseCategory.FOOD,
                    scanStatus = "needs_review"
                )
            )
        } else {
            rawItems.map { dto ->
                Expense(
                    id = UUID.randomUUID().toString(),
                    title = dto.title?.takeIf { it.isNotBlank() } ?: "Pengeluaran dari Struk",
                    amount = AmountParser.normalizeScannedAmount(dto.amount),
                    date = dto.date?.take(10)?.takeIf { it.isNotBlank() } ?: DateUtils.todayIso(),
                    category = ExpenseCategory.fromApi(dto.category),
                    note = dto.note.orEmpty(),
                    scanStatus = dto.scanStatus ?: "needs_review"
                )
            }
        }
    }

    // === BUDGETS CRUD ===
    suspend fun saveBudget(
        category: ExpenseCategory,
        month: String,
        year: String,
        plannedAmount: Long,
        usedAmount: Long,
        note: String
    ): Result<Unit> = runCatching {
        val paddedMonth = month.padStart(2, '0')
        val resp = api.saveBudget(
            BudgetRequest(
                category = category.apiValue,
                month = paddedMonth,
                year = year,
                budgetDate = "$year-$paddedMonth-01",
                plannedAmount = plannedAmount,
                usedAmount = usedAmount,
                note = note
            )
        )
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal menyimpan budget.") ?: "Gagal menyimpan budget.")
        }
        refreshBudgets().getOrThrow()
    }

    suspend fun deleteBudget(id: String): Result<Unit> = runCatching {
        val resp = api.deleteBudget(id)
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal menghapus budget.") ?: "Gagal menghapus budget.")
        }
        db.budgetDao().deleteById(id)
    }

    // === SAVINGS CRUD ===
    suspend fun addSaving(goal: SavingGoal): Result<Unit> = runCatching {
        val resp = api.addSaving(
            SavingRequest(
                title = goal.title,
                category = goal.category,
                targetAmount = goal.targetAmount,
                currentAmount = goal.currentAmount,
                deadline = goal.deadline,
                note = goal.note
            )
        )
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal menyimpan saving goal.") ?: "Gagal menyimpan saving goal.")
        }
        refreshSavings().getOrThrow()
    }

    suspend fun updateSaving(goal: SavingGoal): Result<Unit> = runCatching {
        val resp = api.updateSaving(
            goal.id,
            SavingRequest(
                title = goal.title,
                category = goal.category,
                targetAmount = goal.targetAmount,
                currentAmount = goal.currentAmount,
                deadline = goal.deadline,
                note = goal.note
            )
        )
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memperbarui saving goal.") ?: "Gagal memperbarui saving goal.")
        }
        refreshSavings().getOrThrow()
    }

    suspend fun deleteSaving(id: String): Result<Unit> = runCatching {
        val resp = api.deleteSaving(id)
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal menghapus saving goal.") ?: "Gagal menghapus saving goal.")
        }
        db.savingDao().deleteById(id)
    }

    // === AI ANALYSIS & HISTORY ===
    suspend fun analyzeMonthlyFinance(month: String, year: String, language: String): Result<AnalysisResult> = runCatching {
        val resp = api.analyzeFinance(AnalyzeRequest(month.padStart(2, '0'), year, language))
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true || body.data == null) {
            error(body?.errorMessage("Layanan analisis AI (TensorFlow) belum tersedia.") ?: "Layanan AI belum tersedia.")
        }
        body.data.toDomain()
    }

    suspend fun getAnalysisHistory(): Result<List<AnalysisHistory>> = runCatching {
        val resp = api.getAnalysisHistory()
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal memuat riwayat analisis.") ?: "Gagal memuat riwayat analisis.")
        }
        (body.data ?: emptyList()).map { dto ->
            AnalysisHistory(
                id = dto.id.orEmpty(),
                month = dto.month.orEmpty(),
                year = dto.year.orEmpty(),
                periodLabel = dto.periodLabel.orEmpty(),
                summary = dto.summary.orEmpty(),
                createdAt = dto.createdAt.orEmpty(),
                dataset = dto.dataset?.toDomain() ?: AnalysisDataset(),
                result = dto.result?.toDomain() ?: AnalysisResult()
            )
        }
    }

    suspend fun saveAnalysisHistory(
        month: String,
        year: String,
        periodLabel: String,
        dataset: AnalysisDataset,
        result: AnalysisResult
    ): Result<Unit> = runCatching {
        val resp = api.saveAnalysisHistory(
            SaveAnalysisHistoryRequest(
                month = month.padStart(2, '0'),
                year = year,
                periodLabel = periodLabel,
                summary = result.summary,
                dataset = dataset.toDto(),
                result = result.toDto()
            )
        )
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal menyimpan riwayat analisis.") ?: "Gagal menyimpan analisis.")
        }
    }

    suspend fun deleteAnalysisHistory(id: String): Result<Unit> = runCatching {
        val resp = api.deleteAnalysisHistory(id)
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal menghapus riwayat analisis.") ?: "Gagal menghapus riwayat.")
        }
    }

    // === MONTHLY REPORT & CONTACT ===
    suspend fun getMonthlyReport(filter: PeriodFilter): Result<MonthlyReport> = runCatching {
        val resp = api.getMonthlyReport(filter.toQueryMap())
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true || body.data == null) {
            error(body?.errorMessage("Gagal memuat laporan bulanan.") ?: "Gagal memuat laporan.")
        }
        body.data.toDomain()
    }

    suspend fun sendContactMessage(name: String, email: String, description: String): Result<String> = runCatching {
        val resp = api.sendContactMessage(ContactRequest(name.trim(), email.trim(), description.trim()))
        val body = parseBody(resp)
        if (!resp.isSuccessful || body?.isSuccess != true) {
            error(body?.errorMessage("Gagal mengirim pesan.") ?: "Gagal mengirim pesan.")
        }
        body.message ?: "Pesan berhasil dikirim."
    }

    // === MAPPERS ===
    private fun <T> parseBody(response: Response<ApiResponse<T>>): ApiResponse<T>? {
        response.body()?.let { return it }
        val errStr = response.errorBody()?.string() ?: return null
        return runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson(errStr, ApiResponse::class.java) as ApiResponse<T>
        }.getOrNull()
    }

    private fun TransactionDto.toIncome() = Income(
        id = id.orEmpty(),
        title = title.orEmpty(),
        amount = amount?.toLong() ?: 0L,
        date = date?.take(10).orEmpty(),
        category = IncomeCategory.fromApi(category),
        note = note.orEmpty()
    )

    private fun TransactionDto.toExpense() = Expense(
        id = id.orEmpty(),
        title = title.orEmpty(),
        amount = amount?.toLong() ?: 0L,
        date = date?.take(10).orEmpty(),
        category = ExpenseCategory.fromApi(category),
        note = note.orEmpty()
    )

    private fun BudgetDto.toDomain() = Budget(
        id = id.orEmpty(),
        category = ExpenseCategory.fromApi(category),
        month = month.orEmpty().padStart(2, '0'),
        year = year.orEmpty(),
        budgetDate = budgetDate?.take(10),
        plannedAmount = plannedAmount?.toLong() ?: 0L,
        usedAmount = usedAmount?.toLong() ?: 0L,
        aiAmount = aiAmount?.toLong() ?: 0L,
        aiPercentage = aiPercentage ?: 0.0,
        note = note.orEmpty()
    )

    private fun SavingDto.toDomain() = SavingGoal(
        id = id.orEmpty(),
        title = title.orEmpty(),
        category = category ?: "catatan",
        targetAmount = targetAmount?.toLong() ?: 0L,
        currentAmount = currentAmount?.toLong() ?: 0L,
        deadline = deadline?.take(10),
        note = note.orEmpty(),
        createdAt = createdAt
    )

    private fun AnalysisDatasetDto.toDomain() = AnalysisDataset(
        income = income?.toLong() ?: 0L,
        housingExpense = housingExpense?.toLong() ?: 0L,
        transportationExpense = transportationExpense?.toLong() ?: 0L,
        foodExpense = foodExpense?.toLong() ?: 0L,
        utilitiesExpense = utilitiesExpense?.toLong() ?: 0L,
        entertainmentExpense = entertainmentExpense?.toLong() ?: 0L,
        savings = savings?.toLong() ?: 0L,
        housingBudget = housingBudget?.toLong() ?: 0L,
        transportationBudget = transportationBudget?.toLong() ?: 0L,
        foodBudget = foodBudget?.toLong() ?: 0L,
        utilitiesBudget = utilitiesBudget?.toLong() ?: 0L,
        entertainmentBudget = entertainmentBudget?.toLong() ?: 0L
    )

    private fun AnalysisDataset.toDto() = AnalysisDatasetDto(
        income = income.toDouble(),
        housingExpense = housingExpense.toDouble(),
        transportationExpense = transportationExpense.toDouble(),
        foodExpense = foodExpense.toDouble(),
        utilitiesExpense = utilitiesExpense.toDouble(),
        entertainmentExpense = entertainmentExpense.toDouble(),
        savings = savings.toDouble(),
        housingBudget = housingBudget.toDouble(),
        transportationBudget = transportationBudget.toDouble(),
        foodBudget = foodBudget.toDouble(),
        utilitiesBudget = utilitiesBudget.toDouble(),
        entertainmentBudget = entertainmentBudget.toDouble()
    )

    private fun AnalysisBudgetDto.toDomain() = BudgetAnalysis(
        categories = (categories ?: emptyList()).map { item ->
            val st = when (item.status) {
                "over_budget" -> BudgetStatus.OVER_BUDGET
                "near_limit" -> BudgetStatus.NEAR_LIMIT
                "safe" -> BudgetStatus.SAFE
                else -> BudgetStatus.NOT_SET
            }
            CategoryBudgetSummary(
                category = ExpenseCategory.fromApi(item.category),
                plannedAmount = item.plannedAmount?.toLong() ?: 0L,
                actualAmount = item.actualAmount?.toLong() ?: 0L,
                remaining = item.remaining?.toLong() ?: 0L,
                usagePercentage = item.usagePercentage ?: 0.0,
                status = st
            )
        },
        totalPlanned = totalPlanned?.toLong() ?: 0L,
        totalActual = totalActual?.toLong() ?: 0L,
        remaining = remaining?.toLong() ?: 0L,
        usagePercentage = usagePercentage ?: 0.0
    )

    private fun AnalysisSavingDto.toDomain() = SavingSummary(
        totalTarget = totalTarget?.toLong() ?: 0L,
        totalSaved = totalSaved?.toLong() ?: 0L,
        remaining = remaining?.toLong() ?: 0L,
        progressPercentage = progressPercentage ?: 0.0
    )

    private fun AnalysisResultDto.toDomain() = AnalysisResult(
        summary = summary.orEmpty(),
        actualPercentage = actualPercentage ?: emptyMap(),
        aiRecommendation = aiRecommendation ?: emptyMap(),
        budgetAnalysis = budgetAnalysis?.toDomain() ?: BudgetAnalysis(),
        savingSummary = savingAnalysis?.toDomain() ?: SavingSummary(),
        predictionTotal = predictionTotal?.toLong() ?: 0L,
        financialStatus = financialStatus ?: "Balanced",
        financialLevel = financialLevel ?: "Watch",
        savingsStatus = savingsStatus ?: "No Saving",
        genAiEnabled = genAiEnabled ?: false,
        genAiStatus = genAiStatus ?: "disabled",
        genAiInsight = genAiInsight.orEmpty(),
        genAiError = genAiError.orEmpty(),
        dataset = dataset?.toDomain() ?: AnalysisDataset()
    )

    private fun AnalysisResult.toDto() = AnalysisResultDto(
        summary = summary,
        actualPercentage = actualPercentage,
        aiRecommendation = aiRecommendation,
        predictionTotal = predictionTotal.toDouble(),
        financialStatus = financialStatus,
        financialLevel = financialLevel,
        savingsStatus = savingsStatus,
        genAiEnabled = genAiEnabled,
        genAiStatus = genAiStatus,
        genAiInsight = genAiInsight,
        genAiError = genAiError,
        dataset = dataset.toDto()
    )

    private fun MonthlyReportDto.toDomain(): MonthlyReport {
        val totalExp = totals?.totalExpense?.toLong() ?: 0L
        return MonthlyReport(
            periodLabel = periodLabel ?: "All Year",
            totalIncome = totals?.totalIncome?.toLong() ?: 0L,
            totalExpense = totalExp,
            netBalance = totals?.netBalance?.toLong() ?: 0L,
            budgetUsed = budgetAnalysis?.totalActual?.toLong() ?: totals?.budgetUsed?.toLong() ?: 0L,
            budgetUsagePercentage = budgetAnalysis?.usagePercentage ?: totals?.budgetUsagePercentage ?: 0.0,
            savingSummary = savingSummary?.toDomain() ?: SavingSummary(),
            budgetAnalysis = budgetAnalysis?.toDomain() ?: BudgetAnalysis(),
            topCategories = (topCategories ?: emptyList()).map { item ->
                val amt = (item.actualAmount ?: item.amount)?.toLong() ?: 0L
                val pct = if (totalExp > 0L) (amt.toDouble() / totalExp) * 100.0 else 0.0
                CategorySpending(ExpenseCategory.fromApi(item.category), amt, pct)
            },
            cashFlow = (chartData?.cashFlow ?: emptyList()).map { row ->
                ChartPoint(
                    label = row.label.orEmpty(),
                    income = row.income?.toLong() ?: 0L,
                    expense = row.expense?.toLong() ?: 0L
                )
            }
        )
    }
}
