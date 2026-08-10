package com.kosh.app.data

import com.kosh.app.util.TimeUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Single access point for all persisted data.
 * Every action is local to the device — Kosh never phones home.
 */
class KoshRepository(private val db: KoshDatabase) {

    private val accounts = db.accountDao()
    private val transactions = db.transactionDao()
    private val recurring = db.recurringDao()
    private val budgets = db.budgetDao()
    private val rules = db.ruleDao()
    private val snapshots = db.snapshotDao()
    private val settings = db.settingDao()
    private val plans = db.planDao()

    // ---- reactive preferences -------------------------------------------------
    val currency = MutableStateFlow("INR")
    val userName = MutableStateFlow("")

    suspend fun loadSettings() {
        val all = settings.getAll().associate { it.settingKey to it.value }
        currency.value = all[SettingKeys.CURRENCY] ?: "INR"
        userName.value = all[SettingKeys.USER_NAME] ?: ""
    }

    suspend fun setCurrency(code: String) {
        settings.upsert(Setting(SettingKeys.CURRENCY, code))
        currency.value = code
    }

    suspend fun setUserName(name: String) {
        settings.upsert(Setting(SettingKeys.USER_NAME, name))
        userName.value = name
    }

    // ---- flows ----------------------------------------------------------------
    fun observeAccounts(): Flow<List<Account>> = accounts.observeAll()
    fun observeTransactions(): Flow<List<Transaction>> = transactions.observeAll()
    fun observeRecurring(): Flow<List<RecurringCharge>> = recurring.observeAll()
    fun observeBudgets(): Flow<List<Budget>> = budgets.observeAll()
    fun observeSnapshots(): Flow<List<NetWorthSnapshot>> = snapshots.observeAll()
    fun observePlan(): Flow<MonthlyPlan?> = plans.observe()

    fun observeNetWorth(): Flow<Long> = accounts.observeAll()
        .map { list -> list.filter { it.includeInNetWorth }.sumOf { it.balancePaise } }

    // ---- net worth snapshots --------------------------------------------------
    private suspend fun currentTotal(): Long =
        accounts.getAll().filter { it.includeInNetWorth }.sumOf { it.balancePaise }

    /** Creates a snapshot for the current month the first time the app runs in it. */
    suspend fun ensureMonthlySnapshot() {
        val key = TimeUtil.currentMonthKey()
        val exists = snapshots.getAll().any { it.monthKey == key }
        if (!exists) snapshots.upsert(NetWorthSnapshot(key, currentTotal()))
    }

    /** Keeps the current month's snapshot in sync as balances change. */
    private suspend fun refreshSnapshotForCurrentMonth() {
        snapshots.upsert(NetWorthSnapshot(TimeUtil.currentMonthKey(), currentTotal()))
    }

    // ---- transactions ---------------------------------------------------------
    suspend fun saveTransaction(t: Transaction) {
        transactions.upsert(t)
        if (TimeUtil.monthKey(TimeUtil.fromEpochDay(t.epochDay)) == TimeUtil.currentMonthKey()) {
            refreshSnapshotForCurrentMonth()
        }
    }

    suspend fun deleteTransaction(t: Transaction) {
        transactions.delete(t)
        refreshSnapshotForCurrentMonth()
    }

    suspend fun getTransaction(id: Long): Transaction? = transactions.getById(id)
    suspend fun allTransactionsNow(): List<Transaction> = transactions.getAll()

    // ---- accounts -------------------------------------------------------------
    suspend fun saveAccount(a: Account): Long {
        val id = accounts.upsert(a)
        refreshSnapshotForCurrentMonth()
        return id
    }

    suspend fun deleteAccount(a: Account) {
        accounts.delete(a)
        refreshSnapshotForCurrentMonth()
    }

    suspend fun getAccount(id: Long): Account? = accounts.getById(id)
    suspend fun accountsNow(): List<Account> = accounts.getAll()

    // ---- recurring charges ----------------------------------------------------
    suspend fun saveRecurring(r: RecurringCharge): Long = recurring.upsert(r)
    suspend fun deleteRecurring(r: RecurringCharge) = recurring.delete(r)
    suspend fun getRecurring(id: Long): RecurringCharge? = recurring.getById(id)

    // ---- budgets --------------------------------------------------------------
    suspend fun saveBudget(b: Budget): Long = budgets.upsert(b)
    suspend fun deleteBudget(b: Budget) = budgets.delete(b)

    // ---- monthly plan ---------------------------------------------------------
    suspend fun getPlan(): MonthlyPlan? = plans.get()
    suspend fun savePlan(p: MonthlyPlan) {
        plans.upsert(p)
    }

    // ---- category learning ----------------------------------------------------
    /**
     * Returns a suggested category for a transaction title based on what the
     * user has taught Kosh before. Correction once, and it learns.
     */
    suspend fun suggestCategory(title: String): String? {
        val tokens = titleTokens(title) ?: return null
        val known = rules.getAll()
        for (token in tokens) {
            known.firstOrNull { it.keyword == token }?.let { return it.categoryId }
        }
        return null
    }

    /** Records a keyword -> category mapping when the user sets a category. */
    suspend fun learnCategory(title: String, categoryId: String) {
        val token = titleTokens(title)?.maxByOrNull { it.length } ?: return
        val existing = rules.byKeyword(token)
        if (existing == null) {
            rules.upsert(CategoryRule(keyword = token, categoryId = categoryId, uses = 1))
        } else {
            rules.upsert(existing.copy(categoryId = categoryId, uses = existing.uses + 1))
        }
    }

    private fun titleTokens(title: String): List<String>? {
        val tokens = title.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
        return if (tokens.isEmpty()) null else tokens
    }

    // ---- danger zone ----------------------------------------------------------
    suspend fun eraseAll() {
        db.clearAllTables()
        loadSettings()
        ensureMonthlySnapshot()
    }
}
