package com.spendlytic.mobile.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.spendlytic.mobile.domain.model.*

@Entity(
    tableName = "local_users",
    indices = [Index(value = ["email"], unique = true)]
)
data class LocalUserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val passwordHash: String,
    val createdAt: String
) {
    fun toDomain(): User = User(
        id = id,
        name = name,
        email = email,
        createdAt = createdAt
    )
}

@Entity(
    tableName = "incomes",
    indices = [Index(value = ["ownerId"])]
)
data class IncomeEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val amount: Long,
    val date: String,
    val category: String,
    val note: String
) {
    fun toDomain(): Income = Income(
        id = id,
        title = title,
        amount = amount,
        date = date,
        category = IncomeCategory.fromApi(category),
        note = note
    )

    companion object {
        fun fromDomain(item: Income, ownerId: String) = IncomeEntity(
            id = item.id,
            ownerId = ownerId,
            title = item.title,
            amount = item.amount,
            date = item.date,
            category = item.category.apiValue,
            note = item.note
        )
    }
}

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["ownerId"])]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val amount: Long,
    val date: String,
    val category: String,
    val note: String
) {
    fun toDomain(): Expense = Expense(
        id = id,
        title = title,
        amount = amount,
        date = date,
        category = ExpenseCategory.fromApi(category),
        note = note
    )

    companion object {
        fun fromDomain(item: Expense, ownerId: String) = ExpenseEntity(
            id = item.id,
            ownerId = ownerId,
            title = item.title,
            amount = item.amount,
            date = item.date,
            category = item.category.apiValue,
            note = item.note
        )
    }
}

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["ownerId", "category", "month", "year"], unique = true)]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val category: String,
    val month: String,
    val year: String,
    val budgetDate: String?,
    val plannedAmount: Long,
    val usedAmount: Long,
    val aiAmount: Long,
    val aiPercentage: Double,
    val note: String
) {
    fun toDomain(): Budget = Budget(
        id = id,
        category = ExpenseCategory.fromApi(category),
        month = month,
        year = year,
        budgetDate = budgetDate,
        plannedAmount = plannedAmount,
        usedAmount = usedAmount,
        aiAmount = aiAmount,
        aiPercentage = aiPercentage,
        note = note
    )

    companion object {
        fun fromDomain(item: Budget, ownerId: String) = BudgetEntity(
            id = item.id,
            ownerId = ownerId,
            category = item.category.apiValue,
            month = item.month,
            year = item.year,
            budgetDate = item.budgetDate,
            plannedAmount = item.plannedAmount,
            usedAmount = item.usedAmount,
            aiAmount = item.aiAmount,
            aiPercentage = item.aiPercentage,
            note = item.note
        )
    }
}

@Entity(
    tableName = "savings",
    indices = [Index(value = ["ownerId"])]
)
data class SavingEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val category: String,
    val targetAmount: Long,
    val currentAmount: Long,
    val deadline: String?,
    val note: String,
    val createdAt: String?
) {
    fun toDomain(): SavingGoal = SavingGoal(
        id = id,
        title = title,
        category = category,
        targetAmount = targetAmount,
        currentAmount = currentAmount,
        deadline = deadline,
        note = note,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(item: SavingGoal, ownerId: String) = SavingEntity(
            id = item.id,
            ownerId = ownerId,
            title = item.title,
            category = item.category,
            targetAmount = item.targetAmount,
            currentAmount = item.currentAmount,
            deadline = item.deadline,
            note = item.note,
            createdAt = item.createdAt
        )
    }
}

@Entity(
    tableName = "analysis_histories",
    indices = [Index(value = ["ownerId"])]
)
data class AnalysisHistoryEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val month: String,
    val year: String,
    val periodLabel: String,
    val summary: String,
    val datasetJson: String,
    val resultJson: String,
    val createdAt: String
)
