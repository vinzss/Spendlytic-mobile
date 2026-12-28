package com.spendlytic.mobile.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        IncomeEntity::class,
        ExpenseEntity::class,
        BudgetEntity::class,
        SavingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SpendlyticDatabase : RoomDatabase() {
    abstract fun incomeDao(): IncomeDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingDao(): SavingDao

    suspend fun clearAllUserData() {
        incomeDao().clear()
        expenseDao().clear()
        budgetDao().clear()
        savingDao().clear()
    }

    companion object {
        fun build(context: Context): SpendlyticDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SpendlyticDatabase::class.java,
                "spendlytic_cache.db"
            ).fallbackToDestructiveMigration().build()
    }
}
