package com.spendlytic.mobile.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface IncomeDao {
    @Query("SELECT * FROM incomes ORDER BY date DESC")
    fun observeAll(): Flow<List<IncomeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<IncomeEntity>)

    @Query("DELETE FROM incomes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM incomes")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(items: List<IncomeEntity>) {
        clear()
        insertAll(items)
    }
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM expenses")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(items: List<ExpenseEntity>) {
        clear()
        insertAll(items)
    }
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY year DESC, month DESC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<BudgetEntity>)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM budgets")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(items: List<BudgetEntity>) {
        clear()
        insertAll(items)
    }
}

@Dao
interface SavingDao {
    @Query("SELECT * FROM savings ORDER BY deadline DESC")
    fun observeAll(): Flow<List<SavingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SavingEntity>)

    @Query("DELETE FROM savings WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM savings")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(items: List<SavingEntity>) {
        clear()
        insertAll(items)
    }
}
