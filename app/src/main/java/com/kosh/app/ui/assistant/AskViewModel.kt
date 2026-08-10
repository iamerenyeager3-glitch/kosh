package com.kosh.app.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosh.app.data.KoshRepository
import com.kosh.app.util.TimeUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ChatMessage(
    val fromUser: Boolean,
    val text: String,
    val time: Long = System.currentTimeMillis()
)

class AskViewModel(private val repo: KoshRepository) : ViewModel() {

    private val monthStart = TimeUtil.today().withDayOfMonth(1).toEpochDay()
    private val monthEnd = TimeUtil.today().plusMonths(1).withDayOfMonth(1).minusDays(1).toEpochDay()

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(ChatMessage(fromUser = false, text = WELCOME))
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val brainData = MutableStateFlow(BrainData())

    init {
        viewModelScope.launch {
            combine(
                repo.observeTransactions(),
                repo.observeAccounts(),
                repo.observeRecurring(),
                repo.observeBudgets(),
                repo.currency
            ) { txs, accounts, recurring, budgets, currency ->
                val netWorth = accounts.filter { it.includeInNetWorth }.sumOf { it.balancePaise }
                val monthTxs = txs.filter { it.epochDay in monthStart..monthEnd }
                BrainData(
                    txs = txs,
                    accounts = accounts,
                    recurring = recurring,
                    budgets = budgets,
                    netWorth = netWorth,
                    monthIncome = monthTxs.filter { it.amountPaise > 0 }.sumOf { it.amountPaise },
                    monthExpense = monthTxs.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise },
                    monthStart = monthStart,
                    monthEnd = monthEnd,
                    currency = currency,
                    userName = repo.userName.value
                )
            }.collect { brainData.value = it }
        }
    }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        _messages.value = _messages.value + ChatMessage(fromUser = true, text = trimmed)
        viewModelScope.launch {
            val reply = KoshBrain.answer(trimmed, brainData.value)
            _messages.value = _messages.value + ChatMessage(fromUser = false, text = reply)
        }
    }

    companion object {
        const val WELCOME =
            "Hey! I'm Kosh — your money buddy. 👋\n\nI read only what's on this device, so ask me anything about your own numbers:\n\n• \"What's my net worth?\"\n• \"How much did I spend on food this month?\"\n• \"Show my subscriptions\"\n• \"Where did my money go?\"\n• \"Any double charges?\""
    }
}
