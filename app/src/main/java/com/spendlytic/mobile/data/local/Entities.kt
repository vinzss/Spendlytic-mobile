package com.spendlytic.mobile.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.spendlytic.mobile.domain.model.*

@Entity(tableName = "incomes")
data class IncomeEntity(
    @PrimaryKey val id: String,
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
        fun fromDomain(item: Income) = IncomeEntity(
            id = item.id,
            title = item.title,
            amount = item.amount,
            date = item.date,
            category = item.category.apiValue,
            note = item.note
        )
    }
}

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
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
        fun fromDomain(item: Expense) = ExpenseEntity(
            id = item.id,
            title = item.title,
            amount = item.amount,
            date = item.date,
            category = item.category.apiValue,
            note = item.note
        )
    }
}

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val id: String,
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
        fun fromDomain(item: Budget) = BudgetEntity(
            id = item.id,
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

@Entity(tableName = "savings")
data class SavingEntity(
    @PrimaryKey val id: String,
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
        fun fromDomain(item: SavingGoal) = SavingEntity(
            id = item.id,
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
