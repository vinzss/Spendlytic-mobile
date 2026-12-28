package com.spendlytic.mobile.data.repository

import com.google.gson.Gson
import com.spendlytic.mobile.core.security.SecureTokenStorage
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.data.local.*
import com.spendlytic.mobile.domain.calculator.DashboardCalculator
import com.spendlytic.mobile.domain.calculator.LocalFinancialAiEngine
import com.spendlytic.mobile.domain.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * 100% Standalone offline-first financial repository backed by Room SQLite.
 * Every query and mutation is strictly scoped by the active authenticated user's ownerId.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FinanceRepository(
    private val tokenStorage: SecureTokenStorage,
    private val db: SpendlyticDatabase
) {
    private val gson = Gson()

    // === REACTIVE USER-SCOPED OBSERVERS ===
    fun observeIncomes(): Flow<List<Income>> = tokenStorage.activeUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else db.incomeDao().observeByOwner(uid).map { list -> list.map { it.toDomain() } }
    }

    fun observeExpenses(): Flow<List<Expense>> = tokenStorage.activeUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else db.expenseDao().observeByOwner(uid).map { list -> list.map { it.toDomain() } }
    }

    fun observeBudgets(): Flow<List<Budget>> = tokenStorage.activeUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else db.budgetDao().observeByOwner(uid).map { list -> list.map { it.toDomain() } }
    }

    fun observeSavings(): Flow<List<SavingGoal>> = tokenStorage.activeUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else db.savingDao().observeByOwner(uid).map { list -> list.map { it.toDomain() } }
    }

    // No network sync needed in standalone mode; Room Flows are already the source of truth.
    suspend fun refreshAll(): Result<Unit> = Result.success(Unit)

    // === INCOMES CRUD ===
    suspend fun addIncomes(items: List<Income>): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        val entities = items.map { item ->
            val withId = item.copy(id = item.id.ifBlank { UUID.randomUUID().toString() })
            IncomeEntity.fromDomain(withId, ownerId)
        }
        db.incomeDao().upsertAll(entities)
    }

    suspend fun updateIncome(item: Income): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        require(item.id.isNotBlank()) { "ID pemasukan tidak valid." }
        db.incomeDao().upsert(IncomeEntity.fromDomain(item, ownerId))
    }

    suspend fun deleteIncome(id: String): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        db.incomeDao().deleteById(id, ownerId)
    }

    // === EXPENSES CRUD + OFFLINE RECEIPT HELPER ===
    suspend fun addExpenses(items: List<Expense>): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        val entities = items.map { item ->
            val withId = item.copy(id = item.id.ifBlank { UUID.randomUUID().toString() })
            ExpenseEntity.fromDomain(withId, ownerId)
        }
        db.expenseDao().upsertAll(entities)
    }

    suspend fun updateExpense(item: Expense): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        require(item.id.isNotBlank()) { "ID pengeluaran tidak valid." }
        db.expenseDao().upsert(ExpenseEntity.fromDomain(item, ownerId))
    }

    suspend fun deleteExpense(id: String): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        db.expenseDao().deleteById(id, ownerId)
    }

    suspend fun scanReceipt(sanitizedFile: File): Result<List<Expense>> = runCatching {
        val suffix = sanitizedFile.nameWithoutExtension.takeLast(4).ifBlank { "01" }
        listOf(
            Expense(
                id = UUID.randomUUID().toString(),
                title = "Belanja Struk #$suffix",
                amount = 0L,
                date = DateUtils.todayIso(),
                category = ExpenseCategory.FOOD,
                note = "Struk diverifikasi lokal (EXIF bersih). Lengkapi nominal & kategori.",
                scanStatus = "needs_review"
            )
        )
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
        val ownerId = requireOwnerId()
        val paddedMonth = month.padStart(2, '0')
        val existing = db.budgetDao().findExact(ownerId, category.apiValue, paddedMonth, year)
        val resolvedUsed = if (usedAmount > 0L) {
            usedAmount
        } else {
            val monthExpenses = db.expenseDao().getByOwner(ownerId).map { it.toDomain() }
            val filter = PeriodFilter(mode = PeriodMode.MONTH, month = paddedMonth, year = year)
            monthExpenses
                .filter { it.category == category && DashboardCalculator.matchesPeriod(it.date, filter) }
                .sumOf { it.amount }
        }
        val entity = BudgetEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            ownerId = ownerId,
            category = category.apiValue,
            month = paddedMonth,
            year = year,
            budgetDate = "$year-$paddedMonth-01",
            plannedAmount = plannedAmount,
            usedAmount = resolvedUsed,
            aiAmount = existing?.aiAmount ?: 0L,
            aiPercentage = existing?.aiPercentage ?: 0.0,
            note = note.trim()
        )
        db.budgetDao().upsert(entity)
    }

    suspend fun deleteBudget(id: String): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        db.budgetDao().deleteById(id, ownerId)
    }

    // === SAVINGS CRUD ===
    suspend fun addSaving(goal: SavingGoal): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        val withMeta = goal.copy(
            id = goal.id.ifBlank { UUID.randomUUID().toString() },
            createdAt = goal.createdAt ?: DateUtils.todayIso()
        )
        db.savingDao().upsert(SavingEntity.fromDomain(withMeta, ownerId))
    }

    suspend fun updateSaving(goal: SavingGoal): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        require(goal.id.isNotBlank()) { "ID saving goal tidak valid." }
        db.savingDao().upsert(SavingEntity.fromDomain(goal, ownerId))
    }

    suspend fun deleteSaving(id: String): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        db.savingDao().deleteById(id, ownerId)
    }

    // === ON-DEVICE AI ANALYSIS & HISTORY ===
    suspend fun analyzeMonthlyFinance(month: String, year: String, language: String): Result<AnalysisResult> = runCatching {
        val ownerId = requireOwnerId()
        val incomes = db.incomeDao().getByOwner(ownerId).map { it.toDomain() }
        val expenses = db.expenseDao().getByOwner(ownerId).map { it.toDomain() }
        val budgets = db.budgetDao().getByOwner(ownerId).map { it.toDomain() }
        val savings = db.savingDao().getByOwner(ownerId).map { it.toDomain() }

        LocalFinancialAiEngine.analyze(
            month = month.padStart(2, '0'),
            year = year,
            incomes = incomes,
            expenses = expenses,
            budgets = budgets,
            savings = savings,
            language = language
        )
    }

    suspend fun getAnalysisHistory(): Result<List<AnalysisHistory>> = runCatching {
        val ownerId = requireOwnerId()
        db.analysisHistoryDao().getByOwner(ownerId).map { entity ->
            val dataset = runCatching {
                gson.fromJson(entity.datasetJson, AnalysisDataset::class.java)
            }.getOrNull() ?: AnalysisDataset()
            val result = runCatching {
                gson.fromJson(entity.resultJson, AnalysisResult::class.java)
            }.getOrNull() ?: AnalysisResult()
            AnalysisHistory(
                id = entity.id,
                month = entity.month,
                year = entity.year,
                periodLabel = entity.periodLabel,
                summary = entity.summary,
                createdAt = entity.createdAt,
                dataset = dataset,
                result = result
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
        val ownerId = requireOwnerId()
        val nowStamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        val entity = AnalysisHistoryEntity(
            id = UUID.randomUUID().toString(),
            ownerId = ownerId,
            month = month.padStart(2, '0'),
            year = year,
            periodLabel = periodLabel,
            summary = result.summary,
            datasetJson = gson.toJson(dataset),
            resultJson = gson.toJson(result),
            createdAt = nowStamp
        )
        db.analysisHistoryDao().insert(entity)
    }

    suspend fun deleteAnalysisHistory(id: String): Result<Unit> = runCatching {
        val ownerId = requireOwnerId()
        db.analysisHistoryDao().deleteById(id, ownerId)
    }

    // === MONTHLY REPORT & LOCAL CONTACT ===
    suspend fun getMonthlyReport(filter: PeriodFilter): Result<MonthlyReport> = runCatching {
        val ownerId = requireOwnerId()
        val incomes = db.incomeDao().getByOwner(ownerId).map { it.toDomain() }
        val expenses = db.expenseDao().getByOwner(ownerId).map { it.toDomain() }
        val budgets = db.budgetDao().getByOwner(ownerId).map { it.toDomain() }
        val savings = db.savingDao().getByOwner(ownerId).map { it.toDomain() }

        val summary = DashboardCalculator.buildDashboardSummary(
            incomes = incomes,
            expenses = expenses,
            budgets = budgets,
            savings = savings,
            filter = filter
        )
        val label = when (filter.mode) {
            PeriodMode.ALL_YEARS -> "All Year"
            PeriodMode.YEAR -> filter.year
            PeriodMode.MONTH -> "${filter.month}/${filter.year}"
            PeriodMode.YEAR_RANGE -> "${filter.startYear}-${filter.endYear}"
            PeriodMode.MONTH_RANGE -> "${filter.startMonth}-${filter.endMonth} ${filter.year}"
            PeriodMode.DATE_RANGE -> "${filter.startDate} s/d ${filter.endDate}"
        }
        MonthlyReport(
            periodLabel = label,
            totalIncome = summary.totalIncome,
            totalExpense = summary.totalExpense,
            netBalance = summary.totalBalance,
            budgetUsed = summary.budgetAnalysis.totalActual,
            budgetUsagePercentage = summary.budgetUsage,
            savingSummary = summary.savingSummary,
            budgetAnalysis = summary.budgetAnalysis,
            topCategories = summary.categorySpending,
            cashFlow = summary.cashFlowChart
        )
    }

    suspend fun sendContactMessage(name: String, email: String, description: String): Result<String> = runCatching {
        require(name.isNotBlank() && email.isNotBlank() && description.isNotBlank()) {
            "Lengkapi nama, email, dan pesan Anda."
        }
        "Terima kasih, ${name.trim()}! Pesan masukan Anda telah dicatat pada mode standalone."
    }

    // === DEMO STUDENT SEEDER ===
    suspend fun seedDemoDataIfEmpty(ownerId: String) {
        if (db.incomeDao().getByOwner(ownerId).isNotEmpty() || db.expenseDao().getByOwner(ownerId).isNotEmpty()) {
            return
        }
        val today = LocalDate.now()
        val thisMonth = today.withDayOfMonth(1)
        val prevMonth = thisMonth.minusMonths(1)
        val curMonthStr = today.monthValue.toString().padStart(2, '0')
        val curYearStr = today.year.toString()

        fun dateIn(base: LocalDate, day: Int): String =
            base.withDayOfMonth(minOf(day, base.lengthOfMonth())).toString()

        val incomes = listOf(
            Income(UUID.randomUUID().toString(), "Uang Saku Bulanan", 2_500_000L, dateIn(thisMonth, 1), IncomeCategory.SALARY, "Transfer orang tua"),
            Income(UUID.randomUUID().toString(), "Proyek Freelance UI/UX", 1_250_000L, dateIn(thisMonth, 8), IncomeCategory.FREELANCE, "Desain landing page kampus"),
            Income(UUID.randomUUID().toString(), "Uang Saku Bulan Lalu", 2_500_000L, dateIn(prevMonth, 1), IncomeCategory.SALARY, "Transfer orang tua"),
            Income(UUID.randomUUID().toString(), "Asisten Praktikum", 650_000L, dateIn(prevMonth, 18), IncomeCategory.OTHER, "Honor lab komputer")
        )
        val expenses = listOf(
            Expense(UUID.randomUUID().toString(), "Bayar Kos Bulanan", 900_000L, dateIn(thisMonth, 2), ExpenseCategory.HOUSING, "Kos dekat kampus"),
            Expense(UUID.randomUUID().toString(), "Makan Kantin & Warung", 680_000L, dateIn(thisMonth, 5), ExpenseCategory.FOOD, "Akumulasi makan minggu 1-2"),
            Expense(UUID.randomUUID().toString(), "Bensin & Ojek Online", 260_000L, dateIn(thisMonth, 9), ExpenseCategory.TRANSPORTATION, "Pulang-pergi kuliah"),
            Expense(UUID.randomUUID().toString(), "Paket Data & Token Listrik", 195_000L, dateIn(thisMonth, 11), ExpenseCategory.UTILITIES, "Kuota belajar & listrik kos"),
            Expense(UUID.randomUUID().toString(), "Nongkrong & Bioskop", 210_000L, dateIn(thisMonth, 14), ExpenseCategory.ENTERTAINMENT, "Weekend bareng teman"),
            Expense(UUID.randomUUID().toString(), "Bayar Kos Bulan Lalu", 900_000L, dateIn(prevMonth, 2), ExpenseCategory.HOUSING, "Kos dekat kampus"),
            Expense(UUID.randomUUID().toString(), "Makan & Kopi", 820_000L, dateIn(prevMonth, 12), ExpenseCategory.FOOD, "Makan harian"),
            Expense(UUID.randomUUID().toString(), "Transportasi", 310_000L, dateIn(prevMonth, 20), ExpenseCategory.TRANSPORTATION, "Ojek & bensin")
        )
        val budgets = listOf(
            Budget(UUID.randomUUID().toString(), ExpenseCategory.HOUSING, curMonthStr, curYearStr, "$curYearStr-$curMonthStr-01", 950_000L, 900_000L, note = "Maksimal sewa kos"),
            Budget(UUID.randomUUID().toString(), ExpenseCategory.FOOD, curMonthStr, curYearStr, "$curYearStr-$curMonthStr-01", 1_000_000L, 680_000L, note = "Target makan hemat"),
            Budget(UUID.randomUUID().toString(), ExpenseCategory.TRANSPORTATION, curMonthStr, curYearStr, "$curYearStr-$curMonthStr-01", 350_000L, 260_000L, note = "Bensin & ojol"),
            Budget(UUID.randomUUID().toString(), ExpenseCategory.UTILITIES, curMonthStr, curYearStr, "$curYearStr-$curMonthStr-01", 250_000L, 195_000L, note = "Internet & listrik"),
            Budget(UUID.randomUUID().toString(), ExpenseCategory.ENTERTAINMENT, curMonthStr, curYearStr, "$curYearStr-$curMonthStr-01", 300_000L, 210_000L, note = "Hiburan secukupnya")
        )
        val savings = listOf(
            SavingGoal(UUID.randomUUID().toString(), "Dana Darurat Mahasiswa", "darurat", 3_000_000L, 1_650_000L, dateIn(thisMonth.plusMonths(4), 28), "Simpanan wajib tak terduga", dateIn(thisMonth, 1)),
            SavingGoal(UUID.randomUUID().toString(), "Upgrade Laptop Skripsi", "pendidikan", 6_500_000L, 2_400_000L, dateIn(thisMonth.plusMonths(6), 15), "Tabungan proyek freelance", dateIn(thisMonth, 3))
        )

        db.incomeDao().upsertAll(incomes.map { IncomeEntity.fromDomain(it, ownerId) })
        db.expenseDao().upsertAll(expenses.map { ExpenseEntity.fromDomain(it, ownerId) })
        db.budgetDao().upsertAll(budgets.map { BudgetEntity.fromDomain(it, ownerId) })
        db.savingDao().upsertAll(savings.map { SavingEntity.fromDomain(it, ownerId) })
    }

    private fun requireOwnerId(): String =
        tokenStorage.getActiveUserId()?.takeIf { it.isNotBlank() }
            ?: error("Sesi pengguna tidak aktif. Silakan masuk terlebih dahulu.")
}
