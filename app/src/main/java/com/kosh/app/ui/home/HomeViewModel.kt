package com.kosh.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import java.time.LocalDate

data class HomeUiState(
    val greeting: String = TimeUtil.greeting(),
    val userName: String = "",
    val netWorthPaise: Long = 0,
    val prevMonthPaise: Long = 0,
    val trend: List<Float> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val linkedByBudget: Map<Long, Long> = emptyMap(),
    val recent: List<Transaction> = emptyList(),
    val recurring: List<RecurringCharge> = emptyList(),
    val plan: MonthlyPlan? = null,
    val monthIncome: Long = 0,
    val monthExpense: Long = 0,
    val currency: String = "INR"
)

class HomeViewModel(private val repo: KoshRepository) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val monthStart = today.withDayOfMonth(1).toEpochDay()
    private val monthEnd = today.plusMonths(1).withDayOfMonth(1).minusDays(1).toEpochDay()

    val uiState: StateFlow<HomeUiState> = combine(
        combine(repo.observeNetWorth(), repo.observeSnapshots()) { nw, snaps -> nw to snaps },
        combine(repo.observeBudgets(), repo.observeTransactions()) { b, t -> b to t },
        combine(repo.observeRecurring(), repo.observePlan()) { r, p -> r to p },
        repo.currency,
        repo.userName
    ) { nwSnaps, bt, rp, currency, name ->
        val netWorth = nwSnaps.first
        val snaps = nwSnaps.second
        val currentKey = TimeUtil.currentMonthKey()
        val prev = snaps.lastOrNull { it.monthKey < currentKey }?.valuePaise ?: 0L

        val trendValues = if (snaps.isEmpty()) {
            listOf(netWorth.toFloat())
        } else {
            snaps.filter { it.monthKey <= currentKey }.takeLast(6).map { it.valuePaise.toFloat() }
        }

        val (budgets, txs) = bt
        val monthTxs = txs.filter { it.epochDay in monthStart..monthEnd }
        val income = monthTxs.filter { it.amountPaise > 0 }.sumOf { it.amountPaise }
        val expense = monthTxs.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise }
        val (recurringList, plan) = rp

        HomeUiState(
            greeting = TimeUtil.greeting(),
            userName = name,
            netWorthPaise = netWorth,
            prevMonthPaise = prev,
            trend = trendValues,
            budgets = budgets,
            linkedByBudget = budgets.associate { b ->
                b.id to txs.filter { it.budgetId == b.id }.sumOf { kotlin.math.abs(it.amountPaise) }
            },
            recent = txs.take(6),
            recurring = recurringList.filter { it.active }.take(3),
            plan = plan,
            monthIncome = income,
            monthExpense = expense,
            currency = currency
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
}
