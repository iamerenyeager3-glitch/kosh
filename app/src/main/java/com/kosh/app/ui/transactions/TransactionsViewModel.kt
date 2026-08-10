package com.kosh.app.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosh.app.data.Account
import com.kosh.app.data.Budget
import com.kosh.app.data.KoshRepository
import com.kosh.app.data.Transaction
import com.kosh.app.util.TimeUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TxUiState(
    val transactions: List<Transaction> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val currency: String = "INR",
    val query: String = "",
    val categoryFilter: String? = null,
    val monthOut: Long = 0,
    val monthIn: Long = 0
)

class TransactionsViewModel(private val repo: KoshRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<String?>(null)
    private val filters = combine(query, categoryFilter) { q, c -> q to c }

    private val monthStart = TimeUtil.today().withDayOfMonth(1).toEpochDay()
    private val monthEnd = TimeUtil.today().plusMonths(1).withDayOfMonth(1).minusDays(1).toEpochDay()

    val uiState: StateFlow<TxUiState> = combine(
        repo.observeTransactions(),
        repo.observeAccounts(),
        repo.observeBudgets(),
        repo.currency,
        filters
    ) { txs, accounts, budgets, currency, (q, cat) ->
        val filtered = txs.filter { tx ->
            val matchesQuery = q.isBlank() ||
                tx.title.contains(q, ignoreCase = true) ||
                (tx.note?.contains(q, ignoreCase = true) ?: false)
            val matchesCat = cat == null || tx.categoryId == cat
            matchesQuery && matchesCat
        }
        val monthTxs = txs.filter { it.epochDay in monthStart..monthEnd }
        TxUiState(
            transactions = filtered,
            accounts = accounts,
            budgets = budgets,
            currency = currency,
            query = q,
            categoryFilter = cat,
            monthOut = monthTxs.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise },
            monthIn = monthTxs.filter { it.amountPaise > 0 }.sumOf { it.amountPaise }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TxUiState())

    fun setQuery(q: String) {
        query.value = q
    }

    fun setFilter(cat: String?) {
        categoryFilter.value = cat
    }

    fun saveTransaction(
        id: Long,
        accountId: Long?,
        title: String,
        amountPaise: Long,
        categoryId: String,
        epochDay: Long,
        note: String?,
        budgetId: Long? = null
    ) {
        viewModelScope.launch {
            val existing = if (id != 0L) repo.getTransaction(id) else null
            repo.saveTransaction(
                Transaction(
                    id = id,
                    accountId = accountId,
                    title = title.trim(),
                    amountPaise = amountPaise,
                    categoryId = categoryId,
                    epochDay = epochDay,
                    note = note?.takeIf { it.isNotBlank() },
                    budgetId = budgetId
                )
            )
            // Learn only when the category is new or changed.
            if (existing == null || existing.categoryId != categoryId) {
                repo.learnCategory(title, categoryId)
            }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            val tx = repo.getTransaction(id) ?: return@launch
            repo.deleteTransaction(tx)
        }
    }

    suspend fun suggestFor(title: String): String? = repo.suggestCategory(title)
}
