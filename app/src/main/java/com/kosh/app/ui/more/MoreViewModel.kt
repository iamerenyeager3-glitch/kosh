package com.kosh.app.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosh.app.data.Account
import com.kosh.app.data.Budget
import com.kosh.app.data.KoshRepository
import com.kosh.app.data.MonthlyPlan
import com.kosh.app.data.RecurringCharge
import com.kosh.app.data.Transaction
import com.kosh.app.util.TimeUtil
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MoreUiState(
    val recurring: List<RecurringCharge> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val plan: MonthlyPlan? = null,
    val currency: String = "INR",
    val userName: String = "",
    val netWorth: Long = 0,
    val monthIncome: Long = 0,
    val monthExpense: Long = 0
)

class MoreViewModel(private val repo: KoshRepository) : ViewModel() {

    val currencyNow: String
        get() = repo.currency.value

    private val monthStart = TimeUtil.today().withDayOfMonth(1).toEpochDay()
    private val monthEnd = TimeUtil.today().plusMonths(1).withDayOfMonth(1).minusDays(1).toEpochDay()

    val uiState: StateFlow<MoreUiState> = combine(
        repo.observeRecurring(),
        combine(repo.observeTransactions(), repo.observeAccounts()) { t, a -> t to a },
        combine(repo.observeBudgets(), repo.observePlan()) { b, p -> b to p },
        repo.currency,
        repo.userName
    ) { rec, ta, bp, currency, name ->
        val monthTxs = ta.first.filter { it.epochDay in monthStart..monthEnd }
        MoreUiState(
            recurring = rec,
            transactions = ta.first,
            accounts = ta.second,
            budgets = bp.first,
            plan = bp.second,
            currency = currency,
            userName = name,
            netWorth = ta.second.filter { it.includeInNetWorth }.sumOf { it.balancePaise },
            monthIncome = monthTxs.filter { it.amountPaise > 0 }.sumOf { it.amountPaise },
            monthExpense = monthTxs.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MoreUiState())

    // ---- recurring -----------------------------------------------------------
    fun saveRecurring(
        id: Long,
        title: String,
        amountPaise: Long,
        frequency: String,
        categoryId: String,
        emoji: String,
        active: Boolean,
        autoAdd: Boolean,
        accountId: Long?,
        nextDueEpochDay: Long?
    ) {
        viewModelScope.launch {
            val due = if (autoAdd) (nextDueEpochDay ?: TimeUtil.epochDay(TimeUtil.today())) else null
            repo.saveRecurring(
                RecurringCharge(
                    id = id,
                    title = title.trim(),
                    amountPaise = amountPaise,
                    frequency = frequency,
                    categoryId = categoryId,
                    iconEmoji = emoji,
                    active = active,
                    nextDueEpochDay = due,
                    autoAdd = autoAdd,
                    accountId = if (autoAdd) accountId else null
                )
            )
        }
    }

    fun deleteRecurring(charge: RecurringCharge) {
        viewModelScope.launch { repo.deleteRecurring(charge) }
    }

    fun toggleRecurring(charge: RecurringCharge) {
        viewModelScope.launch {
            repo.saveRecurring(charge.copy(active = !charge.active))
        }
    }

    // ---- plan / prefs --------------------------------------------------------
    fun savePlan(income: Long, expense: Long, savings: Long) {
        viewModelScope.launch {
            repo.savePlan(
                MonthlyPlan(
                    incomeTargetPaise = income,
                    expenseTargetPaise = expense,
                    savingsTargetPaise = savings
                )
            )
        }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch { repo.setCurrency(code) }
    }

    fun setName(name: String) {
        viewModelScope.launch { repo.setUserName(name) }
    }

    fun eraseAll() {
        viewModelScope.launch { repo.eraseAll() }
    }

    // ---- backups -------------------------------------------------------------
    suspend fun exportBackup(): String = repo.exportBackup()
    suspend fun importBackup(json: String) = repo.importBackup(json)
}
