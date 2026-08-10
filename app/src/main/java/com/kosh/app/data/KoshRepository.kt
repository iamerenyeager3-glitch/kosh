package com.kosh.app.data

import androidx.room.withTransaction
import com.kosh.app.util.TimeUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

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
    val themeMode = MutableStateFlow("system")
    val accent = MutableStateFlow("emerald")
    val onboarded = MutableStateFlow(false)

    suspend fun loadSettings() {
        val all = settings.getAll().associate { it.settingKey to it.value }
        currency.value = all[SettingKeys.CURRENCY] ?: "INR"
        userName.value = all[SettingKeys.USER_NAME] ?: ""
        themeMode.value = all[SettingKeys.THEME_MODE] ?: "system"
        accent.value = all[SettingKeys.ACCENT] ?: "emerald"
        onboarded.value = all[SettingKeys.ONBOARDED] == "1"
    }

    suspend fun setCurrency(code: String) {
        settings.upsert(Setting(SettingKeys.CURRENCY, code))
        currency.value = code
    }

    suspend fun setUserName(name: String) {
        settings.upsert(Setting(SettingKeys.USER_NAME, name))
        userName.value = name
    }

    suspend fun setThemeMode(mode: String) {
        settings.upsert(Setting(SettingKeys.THEME_MODE, mode))
        themeMode.value = mode
    }

    suspend fun setAccent(key: String) {
        settings.upsert(Setting(SettingKeys.ACCENT, key))
        accent.value = key
    }

    suspend fun markOnboarded() {
        settings.upsert(Setting(SettingKeys.ONBOARDED, "1"))
        onboarded.value = true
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

    /**
     * Auto-adds transactions for every due recurring charge and advances its
     * next-due date. Idempotent: a charge is only processed up to today.
     */
    suspend fun processDueRecurring() {
        val today = TimeUtil.today()
        val dueCharges = recurring.getAll().filter {
            it.active && it.autoAdd && it.nextDueEpochDay != null
        }
        for (charge in dueCharges) {
            var due = TimeUtil.fromEpochDay(charge.nextDueEpochDay!!)
            if (due.isAfter(today)) continue
            var guard = 0
            while (!due.isAfter(today) && guard < 62) {
                saveTransaction(
                    Transaction(
                        accountId = charge.accountId,
                        title = charge.title,
                        amountPaise = -charge.amountPaise,
                        categoryId = charge.categoryId,
                        epochDay = TimeUtil.epochDay(due)
                    )
                )
                due = advanceDue(due, charge.frequency)
                guard++
            }
            recurring.upsert(charge.copy(nextDueEpochDay = TimeUtil.epochDay(due)))
        }
    }

    private fun advanceDue(due: LocalDate, frequency: String): LocalDate = when (frequency) {
        Frequency.WEEKLY -> due.plusWeeks(1)
        Frequency.YEARLY -> due.plusYears(1)
        else -> due.plusMonths(1)
    }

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

    // ---- backups --------------------------------------------------------------
    /** Serializes the whole database to a JSON string. */
    suspend fun exportBackup(): String {
        val root = JSONObject()
        root.put("app", "Kosh")
        root.put("schemaVersion", 2)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("accounts", JSONArray().apply { accounts.getAll().forEach { put(it.toJson()) } })
        root.put("transactions", JSONArray().apply { transactions.getAll().forEach { put(it.toJson()) } })
        root.put("recurring", JSONArray().apply { recurring.getAll().forEach { put(it.toJson()) } })
        root.put("budgets", JSONArray().apply { budgets.getAll().forEach { put(it.toJson()) } })
        root.put("rules", JSONArray().apply { rules.getAll().forEach { put(it.toJson()) } })
        root.put("snapshots", JSONArray().apply { snapshots.getAll().forEach { put(it.toJson()) } })
        root.put("settings", JSONArray().apply { settings.getAll().forEach { put(it.toJson()) } })
        plans.get()?.let { root.put("plan", it.toJson()) }
        return root.toString(2)
    }

    /** Restores the whole database from a backup JSON string (replaces current data). */
    suspend fun importBackup(json: String) {
        val root = JSONObject(json)
        db.withTransaction {
            db.clearAllTables()
            root.optJSONArray("accounts")?.forEachItem { accounts.upsert(it.toAccount()) }
            root.optJSONArray("transactions")?.forEachItem { transactions.upsert(it.toTransaction()) }
            root.optJSONArray("recurring")?.forEachItem { recurring.upsert(it.toRecurringCharge()) }
            root.optJSONArray("budgets")?.forEachItem { budgets.upsert(it.toBudget()) }
            root.optJSONArray("rules")?.forEachItem { rules.upsert(it.toCategoryRule()) }
            root.optJSONArray("snapshots")?.forEachItem { snapshots.upsert(it.toSnapshot()) }
            root.optJSONArray("settings")?.forEachItem { settings.upsert(it.toSetting()) }
            root.optJSONObject("plan")?.let { plans.upsert(it.toPlan()) }
        }
        loadSettings()
        ensureMonthlySnapshot()
    }

    // ---- danger zone ----------------------------------------------------------
    suspend fun eraseAll() {
        db.clearAllTables()
        loadSettings()
        ensureMonthlySnapshot()
    }
}
