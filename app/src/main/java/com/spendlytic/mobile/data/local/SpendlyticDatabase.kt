package com.spendlytic.mobile.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalUserEntity::class,
        IncomeEntity::class,
        ExpenseEntity::class,
        BudgetEntity::class,
        SavingEntity::class,
        AnalysisHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SpendlyticDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun incomeDao(): IncomeDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingDao(): SavingDao
    abstract fun analysisHistoryDao(): AnalysisHistoryDao

    companion object {
        fun build(context: Context): SpendlyticDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SpendlyticDatabase::class.java,
                "spendlytic_standalone.db"
            ).fallbackToDestructiveMigration().build()
    }
}
