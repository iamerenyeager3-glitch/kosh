package com.kosh.app.ui.more

import com.kosh.app.data.Account
import com.kosh.app.data.AccountType
import com.kosh.app.data.Budget
import com.kosh.app.data.Categories
import com.kosh.app.data.Frequency
import com.kosh.app.data.MonthlyPlan
import com.kosh.app.data.RecurringCharge
import com.kosh.app.data.Transaction
import com.kosh.app.util.Money
import com.kosh.app.util.TimeUtil

data class Insight(
    val emoji: String,
    val title: String,
    val body: String
)

/** Rule-based, fully local insights. Kosh never sends data anywhere. */
object Insights {

    fun generate(
        txs: List<Transaction>,
        recurring: List<RecurringCharge>,
        accounts: List<Account>,
        budgets: List<Budget>,
        plan: MonthlyPlan?,
        netWorth: Long,
        monthIncome: Long,
        monthExpense: Long,
        monthStart: Long,
        monthEnd: Long,
        currency: String
    ): List<Insight> {
        val out = mutableListOf<Insight>()
        val monthTxs = txs.filter { it.epochDay in monthStart..monthEnd }
        val expenses = monthTxs.filter { it.amountPaise < 0 }
        val incomes = monthTxs.filter { it.amountPaise > 0 }

        // Top spending category
        if (expenses.isNotEmpty()) {
            val byCat = expenses.groupBy { it.categoryId }
                .mapValues { (_, list) -> -list.sumOf { it.amountPaise } }
            byCat.maxByOrNull { it.value }?.let { (cat, amt) ->
                val share = if (monthExpense > 0) amt.toDouble() / monthExpense * 100.0 else 0.0
                out += Insight(
                    emoji = "🔎",
                    title = "Most money went to ${Categories.label(cat)}",
                    body = "You spent ${Money.format(amt, currency)} on ${Categories.label(cat).lowercase()} this month — " +
                        "${"%.0f".format(share)}% of everything you spent."
                )
            }
        }

        // Possible double charges
        val dups = expenses
            .groupBy { Triple(it.title.lowercase(), it.amountPaise, it.epochDay) }
            .filter { it.value.size > 1 }
        if (dups.isNotEmpty()) {
            val items = dups.entries.first().value
            out += Insight(
                emoji = "⚠️",
                title = "Possible double charge",
                body = "\"${items.first().title}\" for ${Money.format(-items.first().amountPaise, currency)} appears " +
                    "${items.size} times on ${TimeUtil.fullDate(items.first().epochDay)}. Worth checking with the merchant."
            )
        }

        // Recurring monthly total
        val activeRecurring = recurring.filter { it.active }
        if (activeRecurring.isNotEmpty()) {
            val total = activeRecurring.sumOf {
                (it.amountPaise * Frequency.monthlyMultiplier(it.frequency)).toLong()
            }
            out += Insight(
                emoji = "🔁",
                title = "${activeRecurring.size} subscriptions running",
                body = "They add up to ${Money.format(total, currency)}/month — ${Money.format(total * 12, currency)}/year. " +
                    "Every one you cut goes straight back to your savings."
            )
        }

        // Biggest single expense
        expenses.minByOrNull { it.amountPaise }?.let { biggest ->
            out += Insight(
                emoji = "🏔️",
                title = "Biggest single expense",
                body = "${Money.format(-biggest.amountPaise, currency)} on \"${biggest.title}\" " +
                    "(${Categories.label(biggest.categoryId)}) on ${TimeUtil.dayHeader(biggest.epochDay)}."
            )
        }

        // Savings rate
        if (incomes.isNotEmpty() && monthIncome > 0) {
            val rate = (monthIncome - monthExpense).toDouble() / monthIncome * 100.0
            val emoji = if (rate >= 20) "🎉" else if (rate >= 0) "🙂" else "🚨"
            out += Insight(
                emoji = emoji,
                title = "Savings rate ${"%.0f".format(rate.coerceIn(-999.0, 100.0))}%",
                body = if (rate >= 0) {
                    "You kept ${Money.format(monthIncome - monthExpense, currency)} of the ${Money.format(monthIncome, currency)} you earned this month."
                } else {
                    "You spent ${Money.format(monthExpense - monthIncome, currency)} more than you earned this month."
                }
            )
        }

        // Expense target crossed
        if (plan != null && plan.expenseTargetPaise > 0 && monthExpense > plan.expenseTargetPaise) {
            val over = (monthExpense.toDouble() / plan.expenseTargetPaise - 1) * 100
            out += Insight(
                emoji = "📈",
                title = "Past your expense target",
                body = "You've spent ${Money.format(monthExpense, currency)} against a " +
                    "${Money.format(plan.expenseTargetPaise, currency)} target — ${"%.0f".format(over)}% over."
            )
        }

        // Cash sitting idle
        if (netWorth > 0 && accounts.none { it.type == AccountType.INVESTMENT }) {
            out += Insight(
                emoji = "🌱",
                title = "Some money is resting",
                body = "You don't track any investment account. Even a small step — an index fund, a fixed deposit — " +
                    "can put this balance to work. (Kosh is not financial advice.)"
            )
        }

        // Pot nudge
        if (budgets.isEmpty() && monthExpense > 0) {
            out += Insight(
                emoji = "🏺",
                title = "No pots yet",
                body = "A savings pot turns \"I'll save later\" into progress. Try one for an emergency fund or your next trip."
            )
        }

        return out.take(6)
    }
}
