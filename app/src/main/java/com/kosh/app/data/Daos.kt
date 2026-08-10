package com.kosh.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sortOrder, name")
    fun observeAll(): Flow<List<Account>>

    @Query("SELECT * FROM accounts ORDER BY sortOrder, name")
    suspend fun getAll(): List<Account>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Long): Account?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: Account): Long

    @Delete
    suspend fun delete(account: Account)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions ORDER BY epochDay DESC, id DESC")
    suspend fun getAll(): List<Transaction>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): Transaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: Transaction): Long

    @Delete
    suspend fun delete(transaction: Transaction)
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_charges ORDER BY active DESC, amountPaise DESC")
    fun observeAll(): Flow<List<RecurringCharge>>

    @Query("SELECT * FROM recurring_charges ORDER BY active DESC, amountPaise DESC")
    suspend fun getAll(): List<RecurringCharge>

    @Query("SELECT * FROM recurring_charges WHERE id = :id")
    suspend fun getById(id: Long): RecurringCharge?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(charge: RecurringCharge): Long

    @Delete
    suspend fun delete(charge: RecurringCharge)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<Budget>>

    @Query("SELECT * FROM budgets ORDER BY sortOrder, id")
    suspend fun getAll(): List<Budget>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: Budget): Long

    @Delete
    suspend fun delete(budget: Budget)
}

@Dao
interface CategoryRuleDao {
    @Query("SELECT * FROM category_rules ORDER BY uses DESC")
    suspend fun getAll(): List<CategoryRule>

    @Query("SELECT * FROM category_rules WHERE keyword = :keyword LIMIT 1")
    suspend fun byKeyword(keyword: String): CategoryRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: CategoryRule)
}

@Dao
interface SnapshotDao {
    @Query("SELECT * FROM net_worth_snapshots ORDER BY monthKey")
    fun observeAll(): Flow<List<NetWorthSnapshot>>

    @Query("SELECT * FROM net_worth_snapshots ORDER BY monthKey")
    suspend fun getAll(): List<NetWorthSnapshot>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: NetWorthSnapshot)
}

@Dao
interface SettingDao {
    @Query("SELECT * FROM settings")
    suspend fun getAll(): List<Setting>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(setting: Setting)
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM monthly_plan WHERE id = 1")
    fun observe(): Flow<MonthlyPlan?>

    @Query("SELECT * FROM monthly_plan WHERE id = 1")
    suspend fun get(): MonthlyPlan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: MonthlyPlan)
}
