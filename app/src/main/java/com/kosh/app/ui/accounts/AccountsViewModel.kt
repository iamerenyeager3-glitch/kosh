package com.kosh.app.ui.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosh.app.data.Account
import com.kosh.app.data.KoshRepository
import com.kosh.app.data.NetWorthSnapshot
import com.kosh.app.util.TimeUtil
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AccountsUiState(
    val accounts: List<Account> = emptyList(),
    val snapshots: List<NetWorthSnapshot> = emptyList(),
    val currency: String = "INR",
    val netWorth: Long = 0,
    val prevMonthPaise: Long = 0
)

class AccountsViewModel(private val repo: KoshRepository) : ViewModel() {

    val currencyNow: String
        get() = repo.currency.value

    val uiState: StateFlow<AccountsUiState> = combine(
        repo.observeAccounts(),
        repo.observeSnapshots(),
        repo.currency
    ) { accs, snaps, currency ->
        val nw = accs.filter { it.includeInNetWorth }.sumOf { it.balancePaise }
        val currentKey = TimeUtil.currentMonthKey()
        val prev = snaps.lastOrNull { it.monthKey < currentKey }?.valuePaise ?: 0L
        AccountsUiState(accounts = accs, snapshots = snaps, currency = currency, netWorth = nw, prevMonthPaise = prev)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AccountsUiState())

    fun saveAccount(id: Long, name: String, type: String, balancePaise: Long, include: Boolean, emoji: String) {
        viewModelScope.launch {
            repo.saveAccount(
                Account(
                    id = id,
                    name = name.trim(),
                    type = type,
                    balancePaise = balancePaise,
                    includeInNetWorth = include,
                    iconEmoji = emoji
                )
            )
        }
    }

    fun deleteAccount(account: Account) {
        viewModelScope.launch { repo.deleteAccount(account) }
    }

    fun toggleInclude(account: Account) {
        viewModelScope.launch {
            repo.saveAccount(account.copy(includeInNetWorth = !account.includeInNetWorth))
        }
    }
}
