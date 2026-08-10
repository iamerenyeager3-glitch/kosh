package com.kosh.app.ui.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosh.app.data.Budget
import com.kosh.app.data.KoshRepository
import com.kosh.app.data.MonthlyPlan
import com.kosh.app.util.TimeUtil
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs

data class BudgetsUiState(
    val budgets: List<Budget> = emptyList(),
    val plan: MonthlyPlan? = null,
    val currency: String = "INR",
    val monthIncome: Long = 0,
    val monthExpense: Long = 0,
    val linkedByBudget: Map<Long, Long> = emptyMap()
)

class BudgetsViewModel(private val repo: KoshRepository) : ViewModel() {

    val currencyNow: String
        get() = repo.currency.value

    private val monthStart = TimeUtil.today().withDayOfMonth(1).toEpochDay()
    private val monthEnd = TimeUtil.today().plusMonths(1).withDayOfMonth(1).minusDays(1).toEpochDay()

    val uiState: StateFlow<BudgetsUiState> = combine(
        repo.observeBudgets(),
        repo.observePlan(),
        repo.observeTransactions(),
        repo.currency
    ) { budgets, plan, txs, currency ->
        val monthTxs = txs.filter { it.epochDay in monthStart..monthEnd }
        val linked = budgets.associate { b ->
            b.id to txs.filter { it.budgetId == b.id }.sumOf { abs(it.amountPaise) }
        }
        BudgetsUiState(
            budgets = budgets,
            plan = plan,
            currency = currency,
            monthIncome = monthTxs.filter { it.amountPaise > 0 }.sumOf { it.amountPaise },
            monthExpense = monthTxs.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise },
            linkedByBudget = linked
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BudgetsUiState())

    fun saveBudget(id: Long, name: String, emoji: String, targetPaise: Long, savedPaise: Long) {
        viewModelScope.launch {
            repo.saveBudget(
                Budget(
                    id = id,
                    name = name.trim(),
                    iconEmoji = emoji,
                    targetPaise = targetPaise,
                    savedPaise = savedPaise
                )
            )
        }
    }

    fun deleteBudget(budget: Budget) {
        viewModelScope.launch { repo.deleteBudget(budget) }
    }

    fun savePlan(income: Long, expense: Long, savings: Long) {
        viewModelScope.launch {
            repo.savePlan(MonthlyPlan(incomeTargetPaise = income, expenseTargetPaise = expense, savingsTargetPaise = savings))
        }
    }
}
