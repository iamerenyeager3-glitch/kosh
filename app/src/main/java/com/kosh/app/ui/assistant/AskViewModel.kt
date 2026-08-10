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
    val suggestions: List<String> = emptyList(),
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
                combine(repo.observeTransactions(), repo.observeAccounts()) { t, a -> t to a },
                combine(repo.observeRecurring(), repo.observeBudgets()) { r, b -> r to b },
                combine(repo.observePlan(), repo.currency) { p, c -> p to c }
            ) { ta, rb, pc ->
                val (txs, accounts) = ta
                val (recurring, budgets) = rb
                val (plan, currency) = pc
                val netWorth = accounts.filter { it.includeInNetWorth }.sumOf { it.balancePaise }
                val monthTxs = txs.filter { it.epochDay in monthStart..monthEnd }
                BrainData(
                    txs = txs,
                    accounts = accounts,
                    recurring = recurring,
                    budgets = budgets,
                    plan = plan,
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
            val answer = KoshBrain.answer(trimmed, brainData.value)
            _messages.value = _messages.value + ChatMessage(
                fromUser = false,
                text = answer.text,
                suggestions = answer.suggestions
            )
        }
    }

    companion object {
        const val WELCOME =
            "Hey! I'm Kosh — your money buddy. 👋\n\nI read only what's on this device. Pick an option below or type your own question."
    }
}
