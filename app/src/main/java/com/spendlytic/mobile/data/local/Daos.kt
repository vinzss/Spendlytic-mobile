package com.spendlytic.mobile.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM local_users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): LocalUserEntity?

    @Query("SELECT * FROM local_users WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): LocalUserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: LocalUserEntity)

    @Query("UPDATE local_users SET passwordHash = :passwordHash WHERE email = :email")
    suspend fun updatePasswordByEmail(email: String, passwordHash: String)

    @Query("UPDATE local_users SET passwordHash = :passwordHash WHERE id = :id")
    suspend fun updatePasswordById(id: String, passwordHash: String)
}

@Dao
interface IncomeDao {
    @Query("SELECT * FROM incomes WHERE ownerId = :ownerId ORDER BY date DESC")
    fun observeByOwner(ownerId: String): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM incomes WHERE ownerId = :ownerId ORDER BY date DESC")
    suspend fun getByOwner(ownerId: String): List<IncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: IncomeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<IncomeEntity>)

    @Query("DELETE FROM incomes WHERE id = :id AND ownerId = :ownerId")
    suspend fun deleteById(id: String, ownerId: String)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE ownerId = :ownerId ORDER BY date DESC")
    fun observeByOwner(ownerId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE ownerId = :ownerId ORDER BY date DESC")
    suspend fun getByOwner(ownerId: String): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :id AND ownerId = :ownerId")
    suspend fun deleteById(id: String, ownerId: String)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE ownerId = :ownerId ORDER BY year DESC, month DESC")
    fun observeByOwner(ownerId: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE ownerId = :ownerId ORDER BY year DESC, month DESC")
    suspend fun getByOwner(ownerId: String): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE ownerId = :ownerId AND category = :category AND month = :month AND year = :year LIMIT 1")
    suspend fun findExact(ownerId: String, category: String, month: String, year: String): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<BudgetEntity>)

    @Query("DELETE FROM budgets WHERE id = :id AND ownerId = :ownerId")
    suspend fun deleteById(id: String, ownerId: String)
}

@Dao
interface SavingDao {
    @Query("SELECT * FROM savings WHERE ownerId = :ownerId ORDER BY deadline DESC")
    fun observeByOwner(ownerId: String): Flow<List<SavingEntity>>

    @Query("SELECT * FROM savings WHERE ownerId = :ownerId ORDER BY deadline DESC")
    suspend fun getByOwner(ownerId: String): List<SavingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SavingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SavingEntity>)

    @Query("DELETE FROM savings WHERE id = :id AND ownerId = :ownerId")
    suspend fun deleteById(id: String, ownerId: String)
}

@Dao
interface AnalysisHistoryDao {
    @Query("SELECT * FROM analysis_histories WHERE ownerId = :ownerId ORDER BY createdAt DESC")
    suspend fun getByOwner(ownerId: String): List<AnalysisHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AnalysisHistoryEntity)

    @Query("DELETE FROM analysis_histories WHERE id = :id AND ownerId = :ownerId")
    suspend fun deleteById(id: String, ownerId: String)
}
